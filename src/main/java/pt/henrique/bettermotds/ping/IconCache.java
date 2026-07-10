package pt.henrique.bettermotds.ping;

import pt.henrique.bettermotds.BetterMOTDS;
import org.bukkit.Bukkit;
import org.bukkit.util.CachedServerIcon;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages server icon loading and caching. Icons are loaded into memory
 * on startup/reload so that pings are O(1) lookups with no disk I/O.
 */
public final class IconCache {


    private final BetterMOTDS plugin;

    // Thread-safe map: icon path -> cached icon (null if failed to load)
    private final Map<String, CachedServerIcon> cache = new ConcurrentHashMap<>();

    // Statistics for reload logging
    private int loadedCount = 0;
    private int failedCount = 0;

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

        // ConcurrentHashMap doesn't allow null values, so only cache successful loads
        if (icon != null) {
            cache.put(iconPath, icon);
            loadedCount++;
        } else {
            failedCount++;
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
            File iconsDir = new File(dataFolder, "icons");
            iconFile = new File(iconsDir, iconPath);
        }

        // Last fallback: direct in plugin folder
        if (!iconFile.exists()) {
            iconFile = new File(dataFolder, iconPath);
        }

        if (!iconFile.exists()) {
            logWarning("Icon file not found: " + iconPath + " (expected at " + iconFile.getAbsolutePath() + ")");
            return null;
        }

        try {
            CachedServerIcon icon = Bukkit.loadServerIcon(iconFile);
            logInfo("Loaded icon: " + iconPath);
            return icon;
        } catch (Exception e) {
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
     * @return number of icons that failed to load in this load cycle
     */
    public int getFailedCount() {
        return failedCount;
    }

    /**
     * Logs a summary of the icon loading results.
     */
    public void logSummary() {
        if (loadedCount > 0 || failedCount > 0) {
            logInfo("Icon loading complete: " + loadedCount + " loaded, " + failedCount + " failed.");
        }
    }

    private void logInfo(String message) {
        plugin.logInfo(message);
    }

    private void logWarning(String message) {
        plugin.logWarning(message);
    }
}

