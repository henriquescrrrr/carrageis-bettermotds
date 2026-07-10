package pt.henrique.bettermotds.maintenance;

import org.jetbrains.annotations.Nullable;

/**
 * Simple abstraction over different MaintenancePlugin integration approaches.
 */
public interface MaintenanceProvider {
    boolean isMaintenanceEnabled();

    @Nullable
    String getMaintenanceReason();
}

