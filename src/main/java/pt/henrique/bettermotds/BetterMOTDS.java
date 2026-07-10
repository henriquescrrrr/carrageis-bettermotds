package pt.henrique.bettermotds;

import pt.henrique.bettermotds.command.MOTDCommand;
import pt.henrique.bettermotds.config.ConfigManager;
import pt.henrique.bettermotds.lang.LangManager;
import pt.henrique.bettermotds.listener.MaintenanceJoinListener;
import pt.henrique.bettermotds.listener.PingListener;
import pt.henrique.bettermotds.maintenance.MaintenanceManager;
import pt.henrique.bettermotds.ping.IconCache;
import pt.henrique.bettermotds.ping.MotdEntry;
import pt.henrique.bettermotds.ping.MotdLoader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class BetterMOTDS extends JavaPlugin {

    private ConfigManager configManager;
    private LangManager langManager;
    private MaintenanceManager maintenanceManager;
    private IconCache iconCache;

    @Override
    public void onEnable() {
        try {
            // Ensure plugin folder exists before trying to save resources
            if (!getDataFolder().exists()) {
                //noinspection ResultOfMethodCallIgnored
                getDataFolder().mkdirs();
            }

            configManager = new ConfigManager(this);
            langManager = new LangManager(this);
            maintenanceManager = new MaintenanceManager(this);
            iconCache = new IconCache(this);

            // Ensure icons directory exists and load all icons
            iconCache.ensureIconsDirectory();
            loadAllIcons();

            getServer().getPluginManager().registerEvents(new PingListener(this), this);
            getServer().getPluginManager().registerEvents(new MaintenanceJoinListener(this), this);

            if (getCommand("motd") != null) {
                getCommand("motd").setExecutor(new MOTDCommand(this));
            }

            getLogger().info("BetterMOTDS has been enabled!");
        } catch (Exception e) {
            getLogger().severe("Failed to enable BetterMOTDS: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("BetterMOTDS has been disabled!");
    }

    public void reload() {
        configManager.reloadConfig();
        langManager.loadLanguages();
        maintenanceManager.refreshState();

        // Reload all icons
        iconCache.clearCache();
        loadAllIcons();
    }

    /**
     * Loads all icons from config (default icons + per-MOTD icons).
     */
    private void loadAllIcons() {
        FileConfiguration config = configManager.getConfig();
        MotdLoader loader = new MotdLoader();

        // Load icons for both normal and maintenance profiles
        loadProfileIcons(config, "normal", loader);
        loadProfileIcons(config, "maintenance", loader);

        iconCache.logSummary();
    }

    /**
     * Loads icons for a specific profile (normal or maintenance).
     */
    private void loadProfileIcons(FileConfiguration config, String profile, MotdLoader loader) {
        // Load default icon for the profile
        String defaultIcon = config.getString(profile + ".default-icon");
        if (defaultIcon != null && !defaultIcon.isBlank()) {
            iconCache.preloadIcon(defaultIcon);
        }

        // Legacy support: also check icon.files list
        List<String> legacyIcons = config.getStringList(profile + ".icon.files");
        for (String iconPath : legacyIcons) {
            if (iconPath != null && !iconPath.isBlank()) {
                iconCache.preloadIcon(iconPath);
            }
        }

        // Load per-MOTD icons
        ConfigurationSection section = config.getConfigurationSection(profile);
        List<MotdEntry> motds = loader.load(section, "motds");
        for (MotdEntry entry : motds) {
            if (entry.icon() != null && !entry.icon().isBlank()) {
                iconCache.preloadIcon(entry.icon());
            }
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LangManager getLangManager() {
        return langManager;
    }

    public MaintenanceManager getMaintenanceManager() {
        return maintenanceManager;
    }

    public IconCache getIconCache() {
        return iconCache;
    }

    public void logInfo(String message) {
        getLogger().info(message);
    }

    public void logWarning(String message) {
        getLogger().warning(message);
    }
}

