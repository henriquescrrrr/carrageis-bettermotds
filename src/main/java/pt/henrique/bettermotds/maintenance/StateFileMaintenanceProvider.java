package pt.henrique.bettermotds.maintenance;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.File;

public final class StateFileMaintenanceProvider implements MaintenanceProvider {

    private final File stateFile;

    public StateFileMaintenanceProvider(File stateFile) {
        this.stateFile = stateFile;
    }

    @Override
    public boolean isMaintenanceEnabled() {
        if (!stateFile.exists()) return false;
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(stateFile);
        return cfg.getBoolean("maintenance", false);
    }

    @Override
    public @Nullable String getMaintenanceReason() {
        if (!stateFile.exists()) return null;
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(stateFile);
        return cfg.getString("reason", null);
    }
}

