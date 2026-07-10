package pt.henrique.bettermotds.ping;

import org.bukkit.Bukkit;

import java.util.HashMap;
import java.util.Map;

public final class PlaceholderService {

    public Map<String, String> buildBasePlaceholders(int fakeOnline, int fakeMax, String maintenanceReason) {
        Map<String, String> map = new HashMap<>();
        map.put("online", String.valueOf(Bukkit.getOnlinePlayers().size()));
        map.put("max", String.valueOf(Bukkit.getMaxPlayers()));
        map.put("fake_online", String.valueOf(fakeOnline));
        map.put("fake_max", String.valueOf(fakeMax));
        map.put("reason", maintenanceReason == null ? "" : maintenanceReason);
        map.put("tps", String.format("%.2f", getServerTpsSafe()));
        return map;
    }

    private double getServerTpsSafe() {
        try {
            double[] tps = Bukkit.getServer().getTPS();
            return tps.length > 0 ? tps[0] : 20.0;
        } catch (Throwable ignored) {
            return 20.0;
        }
    }
}

