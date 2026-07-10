package pt.henrique.bettermotds.maintenance;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

public final class ReflectionMaintenanceProvider implements MaintenanceProvider {

    private final Plugin maintenancePlugin;
    private final Method isMaintenanceEnabled;
    private final @Nullable Method getMaintenanceReason;

    public ReflectionMaintenanceProvider(Plugin maintenancePlugin) throws ReflectiveOperationException {
        this.maintenancePlugin = maintenancePlugin;
        Class<?> clazz = maintenancePlugin.getClass();
        this.isMaintenanceEnabled = clazz.getMethod("isMaintenanceEnabled");
        Method reason;
        try {
            reason = clazz.getMethod("getMaintenanceReason");
        } catch (NoSuchMethodException ignored) {
            reason = null;
        }
        this.getMaintenanceReason = reason;
    }

    @Override
    public boolean isMaintenanceEnabled() {
        try {
            Object result = isMaintenanceEnabled.invoke(maintenancePlugin);
            return result instanceof Boolean b && b;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public @Nullable String getMaintenanceReason() {
        if (getMaintenanceReason == null) return null;
        try {
            Object result = getMaintenanceReason.invoke(maintenancePlugin);
            return result != null ? String.valueOf(result) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}

