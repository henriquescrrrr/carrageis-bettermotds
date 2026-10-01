package pt.henrique.bettermotds.ping;

import pt.henrique.bettermotds.BetterMOTDS;
import org.bukkit.Bukkit;
import org.bukkit.util.CachedServerIcon;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages server icon loading and caching. Icons are loaded into memory
 * on startup/reload so that pings are O(1) lookups with no disk I/O.
 *
 * <p>Icons are optional and none ship with the plugin, so a fresh install has
 * none of the paths the default config names. A missing file is therefore
 * reported once per load cycle by {@link #logSummary()}, not per file, and only
 * as a warning when the server already has at least one working icon — at that
 * point the operator is using the feature and a gap is a real misconfiguration.
 * A file that exists but is not a valid 64x64 PNG is always a warning.</p>
 */
public final class IconCache {


    private final BetterMOTDS plugin;

    // Thread-safe map: icon path -> cached icon (null if failed to load)
    private final Map<String, CachedServerIcon> cache = new ConcurrentHashMap<>();

    // Statistics for reload logging
    private int loadedCount = 0;
    private int failedCount = 0;
    /** Configured paths with no file on disk, collected for one summary line. */
    private final List<String> missingPaths = new ArrayList<>();

    public IconCache(BetterMOTDS plugin) {
        this.plugin = plugin;
    }

    /**
     * Clears all cached icons and resets counters.
     */
    public void clearCache() {
        cache.clear();
        loadedCount = 0;
        failedCount = 0;
        missingPaths.clear();
    }

    /**
     * Pre-loads an icon into the cache. Call this during config load.
     *
     * @param iconPath the icon path (relative to plugin data folder)
     */
    public void preloadIcon(String iconPath) {
        if (iconPath == null || iconPath.isBlank()) return;
        if (cache.containsKey(iconPath)) return; // Already loaded

        CachedServerIcon icon = loadIconFromDisk(iconPath);

        // ConcurrentHashMap doesn't allow null values, so only cache successful loads.
        // The failure counters are kept by loadIconFromDisk, which is the only place
        // that can tell a missing file apart from an unreadable one.
        if (icon != null) {
            cache.put(iconPath, icon);
            loadedCount++;
        }
    }

    /**
     * Gets a cached icon. Returns null if the icon wasn't loaded or failed.
     * This method is O(1) and safe for frequent ping calls.
     *
     * @param iconPath the icon path
     * @return the cached icon, or null if not available
     */
    public CachedServerIcon getIcon(String iconPath) {
        if (iconPath == null || iconPath.isBlank()) return null;
        return cache.get(iconPath);
    }

    /**
     * Gets the best icon for a MOTD entry, with fallback to default.
     *
     * @param entryIcon the per-MOTD icon path (may be null)
     * @param defaultIcon the default icon path for the profile
     * @return the best available icon, or null if none
     */
    public CachedServerIcon getIconWithFallback(String entryIcon, String defaultIcon) {
        // Try per-MOTD icon first
        if (entryIcon != null && !entryIcon.isBlank()) {
            CachedServerIcon icon = getIcon(entryIcon);
            if (icon != null) return icon;
            // Per-MOTD icon failed; fall through to default
        }

        // Fall back to default icon
        if (defaultIcon != null && !defaultIcon.isBlank()) {
            return getIcon(defaultIcon);
        }

        return null;
    }

    /**
     * Loads an icon from disk. Checks multiple locations.
     *
     * @param iconPath the icon path
     * @return the loaded icon, or null if failed
     */
    private CachedServerIcon loadIconFromDisk(String iconPath) {
        File dataFolder = plugin.getDataFolder();

        // Try direct path first (e.g., "icons/pvp.png" -> plugins/BetterMOTDS/icons/pvp.png)
        File iconFile = new File(dataFolder, iconPath);

        // Also check icons subfolder if path doesn't start with icons/
        if (!iconFile.exists() && !iconPath.startsWith("icons/") && !iconPath.startsWith("icons\\")) {
            iconFile = new File(new File(dataFolder, "icons"), iconPath);
        }

        if (!iconFile.exists()) {
            // Held back for logSummary(): on a fresh install every configured path
            // is missing, and four warnings about optional files are just noise.
            missingPaths.add(iconPath);
            return null;
        }

        try {
            CachedServerIcon icon = Bukkit.loadServerIcon(iconFile);
            logInfo("Loaded icon: " + iconPath);
            return icon;
        } catch (Exception e) {
            // The file is there and unreadable, which is always an operator problem.
            failedCount++;
            logWarning("Failed to load icon '" + iconPath + "': " + e.getMessage() +
                    " (must be a 64x64 PNG)");
            return null;
        }
    }

    /**
     * Ensures the icons directory exists.
     */
    public void ensureIconsDirectory() {
        File iconsDir = new File(plugin.getDataFolder(), "icons");
        if (!iconsDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            iconsDir.mkdirs();
        }
    }

    /**
     * @return number of icons successfully loaded in this load cycle
     */
    public int getLoadedCount() {
        return loadedCount;
    }

    /**
     * @return number of configured icons that exist on disk but could not be read
     *         in this load cycle. Paths with no file at all are counted by
     *         {@link #getMissingCount()} instead.
     */
    public int getFailedCount() {
        return failedCount;
    }

    /**
     * @return number of configured icon paths with no file on disk in this load
     *         cycle. Expected to equal the number of configured paths on a fresh
     *         install, since no icons ship with the plugin.
     */
    public int getMissingCount() {
        return missingPaths.size();
    }

    /**
     * Logs one line for the whole load cycle.
     *
     * <p>A server with no icons at all is a supported configuration, so it gets
     * a single info line naming where the files would go. A server that has
     * working icons but is missing some gets a warning naming the missing
     * paths, because that is an operator mistake rather than an empty install.</p>
     */
    public void logSummary() {
        if (loadedCount == 0 && failedCount == 0 && missingPaths.isEmpty()) {
            return;
        }
        if (loadedCount == 0 && failedCount == 0) {
            logInfo("No server icons configured on disk - the default MOTD icon will be used. "
                    + "Drop 64x64 PNGs in " + new File(plugin.getDataFolder(), "icons").getPath()
                    + " to use custom ones (" + missingPaths.size() + " path(s) named in config.yml).");
            return;
        }
        logInfo("Icon loading complete: " + loadedCount + " loaded, "
                + (failedCount + missingPaths.size()) + " failed.");
        if (!missingPaths.isEmpty()) {
            logWarning("Icon file(s) not found: " + String.join(", ", missingPaths)
                    + " - expected under " + new File(plugin.getDataFolder(), "icons").getPath() + ".");
        }
    }

    private void logInfo(String message) {
        plugin.logInfo(message);
    }

    private void logWarning(String message) {
        plugin.logWarning(message);
    }
}

