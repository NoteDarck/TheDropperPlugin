package io.github.notedarck.thedropper.command;

import io.github.notedarck.thedropper.arena.ArenaManager;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;

public final class DropAdminCommand implements CommandExecutor, TabCompleter {
    private final ArenaManager manager;
    public DropAdminCommand(ArenaManager manager) { this.manager = manager; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("thedropper.admin")) { sender.sendMessage("§cSem permissão."); return true; }
        String sub = args.length == 0 ? "info" : args[0].toLowerCase();
        switch (sub) {
            case "setlobby" -> { if (!(sender instanceof Player p)) return true; manager.plugin().getConfig().set("lobby.world", p.getWorld().getName()); manager.plugin().getConfig().set("lobby.x", p.getLocation().getX()); manager.plugin().getConfig().set("lobby.y", p.getLocation().getY()); manager.plugin().getConfig().set("lobby.z", p.getLocation().getZ()); manager.plugin().getConfig().set("lobby.yaw", p.getLocation().getYaw()); manager.plugin().getConfig().set("lobby.pitch", p.getLocation().getPitch()); manager.plugin().saveConfig(); sender.sendMessage("§aLobby definido."); }
            case "setspawn" -> setLocation(sender, manager.arenaPath() + ".spawn", "Spawn da arena ativa definido.");
            case "setfinish" -> setLocation(sender, manager.arenaPath() + ".finish", "Chegada da arena ativa definida.");
            case "setdeathy" -> { if (!(sender instanceof Player p)) return true; manager.plugin().getConfig().set(manager.arenaPath() + ".death-y", p.getLocation().getY()); manager.plugin().saveConfig(); sender.sendMessage("§aAltura de morte da arena ativa definida."); }
            case "start" -> { manager.forceStart(); sender.sendMessage("§aPartida forçada."); }
            case "stop" -> { manager.forceStop(); sender.sendMessage("§aArena parada."); }
            case "reload" -> { manager.plugin().reloadConfig(); sender.sendMessage("§aConfiguração recarregada."); }
            case "info" -> sender.sendMessage("§bTheDropper §8» §f" + manager.info());
            default -> sender.sendMessage("§bTheDropper §8» §fUse /dropadmin <setlobby|setspawn|setfinish|setdeathy|info|reload|start|stop>");
        }
        return true;
    }
    private void setLocation(CommandSender sender, String path, String message) { if (!(sender instanceof Player p)) return; manager.plugin().getConfig().set(path + ".world", p.getWorld().getName()); manager.plugin().getConfig().set(path + ".x", p.getLocation().getX()); manager.plugin().getConfig().set(path + ".y", p.getLocation().getY()); manager.plugin().getConfig().set(path + ".z", p.getLocation().getZ()); manager.plugin().getConfig().set(path + ".yaw", p.getLocation().getYaw()); manager.plugin().getConfig().set(path + ".pitch", p.getLocation().getPitch()); manager.plugin().saveConfig(); sender.sendMessage("§a" + message); }
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) { return args.length == 1 ? List.of("setlobby", "setspawn", "setfinish", "setdeathy", "info", "reload", "start", "stop") : List.of(); }
}
