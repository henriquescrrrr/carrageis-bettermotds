package pt.henrique.bettermotds.lang;

import pt.henrique.bettermotds.BetterMOTDS;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LangManager {

    private final BetterMOTDS plugin;
    // Read from the async pre-login thread (kick message) while /motd reload may be
    // repopulating it on the main thread -> use a concurrent map + volatile field.
    private final Map<String, FileConfiguration> languages = new ConcurrentHashMap<>();
    private volatile String currentLang;

    public LangManager(BetterMOTDS plugin) {
        this.plugin = plugin;
        loadLanguages();
    }

    public void loadLanguages() {
        languages.clear();
        File langFolder = new File(plugin.getDataFolder(), "lang");
        if (!langFolder.exists()) {
            langFolder.mkdirs();
        }

        saveDefaultLanguage("en_US");
        saveDefaultLanguage("pt_PT");

        File[] langFiles = langFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (langFiles != null) {
            for (File langFile : langFiles) {
                String langName = langFile.getName().replace(".yml", "");
                languages.put(langName, YamlConfiguration.loadConfiguration(langFile));
            }
        }
        currentLang = plugin.getConfigManager().getLanguage();
    }

    private void saveDefaultLanguage(String langName) {
        File langFile = new File(plugin.getDataFolder(), "lang/" + langName + ".yml");
        if (!langFile.exists()) {
            try {
                plugin.saveResource("lang/" + langName + ".yml", false);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Could not save default language file: " + langName + ".yml - " + e.getMessage());
            }
        }
    }

    public String getMessage(String path) {
        // Prefer the configured language, then fall back to pt_PT (the plugin's default
        // locale), then en_US, so a missing/misconfigured language never blanks messages.
        FileConfiguration langConfig = languages.get(currentLang);
        if (langConfig == null) langConfig = languages.get("pt_PT");
        if (langConfig == null) langConfig = languages.get("en_US");
        if (langConfig == null) {
            return "Message not found: " + path;
        }
        return langConfig.getString(path, "Message not found: " + path);
    }

    public String getMessage(String path, Map<String, String> placeholders) {
        String message = getMessage(path);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return message;
    }
}

