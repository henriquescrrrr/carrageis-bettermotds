package pt.henrique.bettermotds.maintenance;

import pt.henrique.bettermotds.BetterMOTDS;
import org.bukkit.plugin.Plugin;

import java.io.File;

public class MaintenanceManager {

    // Minimum interval between full state resolutions. Server list pings fire on
    // the async network thread and can be spammed by an attacker; re-resolving the
    // provider (reflection) and reading the MaintenancePlugin state file from disk
    // on every single ping is a DoS vector, so we cache the result briefly.
    private static final long CHECK_INTERVAL_MS = 1000L;

    private final BetterMOTDS plugin;

    // Written from the async ping/pre-login threads and the main thread -> volatile.
    private volatile boolean maintenanceEnabled;
    private volatile String maintenanceReason = "";
    private volatile long lastCheck;

    public MaintenanceManager(BetterMOTDS plugin) {
        this.plugin = plugin;
        refreshState();
    }

    /**
     * Throttled state check for hot paths (pings, pre-login). Avoids disk I/O and
     * reflection on every event. Falls back to the cached state within the interval.
     */
    public void checkMaintenanceState() {
        long now = System.currentTimeMillis();
        if (now - lastCheck < CHECK_INTERVAL_MS) {
            return;
        }
        refreshState();
    }

    /**
     * Forces an immediate state refresh, bypassing the throttle. Used on enable and
     * on /motd reload so administrator changes take effect right away.
     */
    public void refreshState() {
        lastCheck = System.currentTimeMillis();

        // Resolved fresh each time (local, not a shared field) so provider selection
        // is deterministic and free of cross-thread state.
        MaintenanceProvider provider = null;

        // 1) Preferred: hook MaintenancePlugin & call API via reflection.
        Plugin maintenancePlugin = plugin.getServer().getPluginManager().getPlugin("MaintenancePlugin");
        if (maintenancePlugin != null && maintenancePlugin.isEnabled()) {
            try {
                provider = new ReflectionMaintenanceProvider(maintenancePlugin);
            } catch (ReflectiveOperationException ignored) {
                // If the plugin exists but doesn't expose the expected methods, we just fall back.
                provider = null;
            }
        }

        // 2) Fallback: shared state file.
        if (provider == null) {
            File stateFile = new File(plugin.getDataFolder().getParentFile(), "MaintenancePlugin/state.yml");
            if (stateFile.exists()) {
                provider = new StateFileMaintenanceProvider(stateFile);
            }
        }

        // 3) Final fallback: config toggle.
        if (provider == null) {
            maintenanceEnabled = plugin.getConfigManager().getConfig().getBoolean("maintenance.enabled", false);
            maintenanceReason = plugin.getConfigManager().getConfig().getString("maintenance.reason", "");
            return;
        }

        maintenanceEnabled = provider.isMaintenanceEnabled();
        String reason = provider.getMaintenanceReason();
        maintenanceReason = reason != null ? reason : "";
    }

    public boolean isMaintenanceEnabled() {
        return maintenanceEnabled;
    }

    public String getMaintenanceReason() {
        return maintenanceReason;
    }
}

