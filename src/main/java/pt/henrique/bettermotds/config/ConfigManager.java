package pt.henrique.bettermotds.config;

import pt.henrique.bettermotds.BetterMOTDS;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

    private final BetterMOTDS plugin;
    // Read from the async server-list-ping / pre-login threads while /motd reload
    // reassigns it on the main thread -> volatile for safe publication.
    private volatile FileConfiguration config;

    public ConfigManager(BetterMOTDS plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        this.config = plugin.getConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public String getLanguage() {
        // pt_PT is the plugin's default locale (see lang/pt_PT.yml).
        return config.getString("language", "pt_PT");
    }
}

