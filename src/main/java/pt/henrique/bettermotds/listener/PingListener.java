package pt.henrique.bettermotds.listener;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.destroystokyo.paper.profile.PlayerProfile;
import pt.henrique.bettermotds.BetterMOTDS;
import pt.henrique.bettermotds.ping.CountRule;
import pt.henrique.bettermotds.ping.VersionAdvice;
import pt.henrique.bettermotds.ping.ClientProtocolResolver;
import pt.henrique.bettermotds.ping.IconCache;
import pt.henrique.bettermotds.ping.MotdEntry;
import pt.henrique.bettermotds.ping.MotdLoader;
import pt.henrique.bettermotds.ping.MotdRotation;
import pt.henrique.bettermotds.ping.PlaceholderService;
import pt.henrique.bettermotds.util.Formatting;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.util.CachedServerIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class PingListener implements Listener {

    private final BetterMOTDS plugin;
    private final ClientProtocolResolver clientProtocols;

    private final MotdRotation motdRotation = new MotdRotation();
    private final MotdLoader motdLoader = new MotdLoader();
    private final PlaceholderService placeholderService = new PlaceholderService();

    // Pre-compiled so the hot ping path doesn't recompile these on every hover line of
    // every (unauthenticated, high-frequency) ping. String.replaceAll() compiles the
    // regex on each call; on a ping flood that is a needless CPU amplifier.
    private static final Pattern MINI_TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern AMP_HEX_PATTERN = Pattern.compile("&#[0-9a-fA-F]{6}");
    private static final Pattern LEGACY_CODE_PATTERN = Pattern.compile("&[0-9a-fk-orA-FK-OR]");
    private static final Pattern INVALID_NAME_CHARS = Pattern.compile("[^A-Za-z0-9_]");

    // Immutable snapshot of the config sections the ping path reads. The server-list-ping
    // event is UNAUTHENTICATED and can be flooded by any remote host; parsing the MOTD list
    // (allocating a fresh ArrayList + one MotdEntry per entry) and pulling hover lines out of
    // the YAML on every single ping is avoidable DoS-amplifying churn. We parse once and reuse
    // an immutable snapshot, rebuilding it only when the config reference changes (i.e. after a
    // /motd reload, which reassigns it). Publishing an immutable object through a volatile field
    // is the double-buffer swap: a ping either sees the old or the new snapshot, never a torn one.
    private volatile Snapshot snapshot;

    private record Section(List<MotdEntry> motds, List<String> hoverLines) { }

    private record Snapshot(FileConfiguration source, Section normal, Section maintenance, VersionAdvice versionAdvice) {
        Section forName(String name) {
            return "maintenance".equals(name) ? maintenance : normal;
        }
    }

    public PingListener(BetterMOTDS plugin) {
        this.plugin = plugin;
        this.clientProtocols = new ClientProtocolResolver(plugin.getLogger(),
                Bukkit.getPluginManager().isPluginEnabled("ViaVersion"));
    }

    /**
     * Returns the parsed snapshot for the current config, rebuilding it if the config was
     * reloaded (reference changed). Safe under concurrent ping threads: worst case two
     * threads build identical immutable snapshots and one publish wins.
     */
    private Snapshot snapshot(FileConfiguration config) {
        Snapshot current = this.snapshot;
        if (current != null && current.source() == config) {
            return current;
        }
        Snapshot rebuilt = new Snapshot(config, buildSection(config, "normal"), buildSection(config, "maintenance"),
                new VersionAdvice(config.getBoolean("version-advice.enabled", false),
                        config.getInt("version-advice.min-protocol", 767),
                        config.getInt("version-advice.max-protocol", 777),
                        config.getString("version-advice.message", "Versão não recomendada. Joga na 26.4")));
        this.snapshot = rebuilt;
        return rebuilt;
    }

    private Section buildSection(FileConfiguration config, String name) {
        ConfigurationSection root = config.getConfigurationSection(name);
        // Copy the hover lines into an immutable list so the ping path never re-reads the YAML.
        List<String> hover = List.copyOf(config.getStringList(name + ".hover.lines"));
        return new Section(motdLoader.load(root, "motds"), hover);
    }

    @EventHandler
    @SuppressWarnings({"deprecation", "removal"})
    public void onServerListPing(PaperServerListPingEvent event) {
        plugin.getMaintenanceManager().checkMaintenanceState();
        boolean maintenance = plugin.getMaintenanceManager().isMaintenanceEnabled();

        FileConfiguration config = plugin.getConfigManager().getConfig();
        String section = maintenance ? "maintenance" : "normal";
        Snapshot current = snapshot(config);
        Section parsed = current.forName(section);
        boolean showAdvice = !maintenance
                && current.versionAdvice().appliesTo(clientProtocols.resolve(event.getClient()));

        // Player counts (resolve first so placeholders are consistent)
        int fakeOnline = resolveCountRule(config.getConfigurationSection(section + ".player-count.online"), true);
        int fakeMax = resolveCountRule(config.getConfigurationSection(section + ".player-count.max"), false);

        // Sane & consistent
        if (fakeMax < 0) fakeMax = 0;
        if (fakeOnline < 0) fakeOnline = 0;
        if (fakeOnline > fakeMax && fakeMax > 0) fakeOnline = fakeMax;

        event.setNumPlayers(fakeOnline);
        event.setMaxPlayers(fakeMax);

        Map<String, String> placeholders = placeholderService.buildBasePlaceholders(fakeOnline, fakeMax, plugin.getMaintenanceManager().getMaintenanceReason());

        // Track selected MOTD entry for icon resolution
        MotdEntry pickedMotd = null;

        // MOTD: explicit two-line entries (parsed once into the immutable snapshot).
        List<MotdEntry> motds = parsed.motds();
        if (!motds.isEmpty()) {
            String modeRaw = config.getString(section + ".motd.rotation-mode", "random");
            MotdRotation.Mode mode = switch (modeRaw.toLowerCase()) {
                case "sequential" -> MotdRotation.Mode.SEQUENTIAL;
                case "per-day", "perday", "day" -> MotdRotation.Mode.PER_DAY;
                default -> MotdRotation.Mode.RANDOM;
            };

            pickedMotd = motdRotation.pick(motds, mode);
            String line1 = applyPlaceholders(pickedMotd.line1(), placeholders);
            String line2 = applyPlaceholders(pickedMotd.line2(), placeholders);
            if (line2 == null || line2.isEmpty()) line2 = "";
            if (showAdvice) line2 = "&f" + current.versionAdvice().message();

            // Always two lines
            event.motd(Formatting.format(line1 + "\n" + line2));
        } else {
            // Backward compatibility: old config at normal.motd.lines (two strings)
            List<String> legacy = config.getStringList(section + ".motd.lines");
            if (!legacy.isEmpty()) {
                String l1 = applyPlaceholders(legacy.get(0), placeholders);
                String l2 = legacy.size() > 1 ? applyPlaceholders(legacy.get(1), placeholders) : "";
                if (showAdvice) l2 = "&f" + current.versionAdvice().message();
                event.motd(Formatting.format(l1 + "\n" + l2));
            }
        }

        // Hover Text (still player sample)
        if (config.getBoolean(section + ".hover.enabled", true)) {
            List<String> hoverLines = parsed.hoverLines();

            int limit = Math.min(hoverLines.size(), 12);
            List<PlayerProfile> sample = new ArrayList<>(limit);
            for (int i = 0; i < limit; i++) {
                String line = applyPlaceholders(hoverLines.get(i), placeholders);

                // Player sample requires *valid* profile names. Sanitize aggressively to avoid crashing ping.
                String safeName = toValidProfileName(stripFormatting(line), i);

                try {
                    sample.add(Bukkit.createProfile(UUID.randomUUID(), safeName));
                } catch (IllegalArgumentException ex) {
                    // Last-resort fallback
                    sample.add(Bukkit.createProfile(UUID.randomUUID(), "Line" + i));
                }
            }

            // getPlayerSample() returns the event's own mutable sample list, so mutate it
            // directly. (Previously this used reflection for a non-existent
            // setPlayerSample(List) method, which threw + filled a stack trace on every
            // single unauthenticated ping — a needless DoS amplifier on this hot path.)
            List<PlayerProfile> currentSample = event.getPlayerSample();
            currentSample.clear();
            currentSample.addAll(sample);
        }

        // Icon: use per-MOTD icon if available, otherwise fall back to default
        handleIcon(event, config, section, pickedMotd);
    }

    private int resolveCountRule(ConfigurationSection sec, boolean online) {
        if (sec == null) {
            return online ? Bukkit.getOnlinePlayers().size() : Bukkit.getMaxPlayers();
        }

        String modeRaw = sec.getString("mode", "real");
        CountRule.Mode mode = switch (modeRaw.toLowerCase()) {
            case "static" -> CountRule.Mode.STATIC;
            case "random" -> CountRule.Mode.RANDOM;
            case "offset" -> CountRule.Mode.OFFSET;
            default -> CountRule.Mode.REAL;
        };

        int value = sec.getInt("value", 0);
        int min = sec.getInt("min", 0);
        int max = sec.getInt("max", 0);

        CountRule rule = new CountRule(mode, value, min, max);
        return online ? rule.resolveOnline() : rule.resolveMax();
    }

    private void handleIcon(PaperServerListPingEvent event, FileConfiguration config, String configSection, MotdEntry pickedMotd) {
        IconCache iconCache = plugin.getIconCache();

        // Determine the icon to use:
        // 1. Per-MOTD icon (if picked MOTD has one and it's cached)
        // 2. Default icon for the profile
        // 3. Legacy icon.files list (first entry)

        String perMotdIcon = (pickedMotd != null) ? pickedMotd.icon() : null;
        String defaultIcon = config.getString(configSection + ".default-icon");

        // Try per-MOTD icon with fallback to default
        CachedServerIcon icon = iconCache.getIconWithFallback(perMotdIcon, defaultIcon);

        // Legacy fallback: if no new-style default-icon, check icon.files
        if (icon == null) {
            List<String> legacyIcons = config.getStringList(configSection + ".icon.files");
            if (!legacyIcons.isEmpty()) {
                // Use first legacy icon as fallback
                icon = iconCache.getIcon(legacyIcons.get(0));
            }
        }

        if (icon != null) {
            event.setServerIcon(icon);
        }
    }

    private static String applyPlaceholders(String text, Map<String, String> placeholders) {
        if (text == null) return "";
        String out = text;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }

    private static String stripFormatting(String input) {
        // Remove MiniMessage-like tags and legacy codes so the string can be used as a profile name.
        String s = input == null ? "" : input;
        s = MINI_TAG_PATTERN.matcher(s).replaceAll("");
        s = AMP_HEX_PATTERN.matcher(s).replaceAll("");
        s = LEGACY_CODE_PATTERN.matcher(s).replaceAll("");
        s = s.replace('§', ' ');
        return s.trim();
    }

    private static String toValidProfileName(String input, int index) {
        if (input == null) input = "";

        // Mojang name rules: 1-16 chars, [A-Za-z0-9_]
        String cleaned = INVALID_NAME_CHARS.matcher(input).replaceAll("");
        if (cleaned.isBlank()) cleaned = "Line" + index;
        if (cleaned.length() > 16) cleaned = cleaned.substring(0, 16);
        return cleaned;
    }
}

