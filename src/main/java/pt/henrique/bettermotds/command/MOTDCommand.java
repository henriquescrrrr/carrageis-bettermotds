package pt.henrique.bettermotds.command;

import pt.henrique.bettermotds.BetterMOTDS;
import pt.henrique.bettermotds.util.Formatting;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;

public class MOTDCommand implements CommandExecutor {

    private final BetterMOTDS plugin;

    public MOTDCommand(BetterMOTDS plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("motd.admin")) {
            sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.no_permission")));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.reload")));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.status.header")));
            if (plugin.getMaintenanceManager().isMaintenanceEnabled()) {
                sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.status.maintenance")));
                sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.status.maintenance_reason",
                        Collections.singletonMap("reason", plugin.getMaintenanceManager().getMaintenanceReason()))));
            } else {
                sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.status.normal")));
            }
            return true;
        }

        sender.sendMessage(Formatting.format(plugin.getLangManager().getMessage("command.usage")));
        return true;
    }
}

