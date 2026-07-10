package pt.henrique.bettermotds.listener;

import pt.henrique.bettermotds.BetterMOTDS;
import pt.henrique.bettermotds.util.Formatting;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;

import java.util.Collections;

public final class MaintenanceJoinListener implements Listener {

    private final BetterMOTDS plugin;

    public MaintenanceJoinListener(BetterMOTDS plugin) {
        this.plugin = plugin;
    }

    private boolean isJoinBlockEnabled() {
        return plugin.getConfigManager().getConfig().getBoolean("maintenance.join-block.enabled", true);
    }

    private String buildKickMessage() {
        String key = plugin.getConfigManager().getConfig().getString("maintenance.join-block.kick-message-key", "maintenance.kick_message");

        String reason = plugin.getMaintenanceManager().getMaintenanceReason();
        if (reason == null || reason.isBlank()) {
            reason = plugin.getConfigManager().getConfig().getString("maintenance.join-block.default-reason", "");
        }

        return plugin.getLangManager().getMessage(key, Collections.singletonMap("reason", reason == null ? "" : reason));
    }

    // NOTE: the join block is intentionally NOT enforced in AsyncPlayerPreLoginEvent.
    // There is no Player at pre-login, so the motd.maintenance.bypass permission cannot
    // be evaluated there; and once a pre-login event is disallowed the connection is
    // dropped and PlayerLoginEvent never fires -- which would make the bypass branch
    // dead code and lock staff out during maintenance. We block in PlayerLoginEvent
    // instead, where the Player (and its permissions) are available. This fails closed
    // (no maintenance state == no block) and never grants an unintended bypass.

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent event) {
        plugin.getMaintenanceManager().checkMaintenanceState();
        if (!plugin.getMaintenanceManager().isMaintenanceEnabled()) return;
        if (!isJoinBlockEnabled()) return;

        // Staff with the bypass permission may join during maintenance.
        if (event.getPlayer().hasPermission("motd.maintenance.bypass")) return;

        event.disallow(PlayerLoginEvent.Result.KICK_OTHER, Formatting.format(buildKickMessage()));
    }
}

