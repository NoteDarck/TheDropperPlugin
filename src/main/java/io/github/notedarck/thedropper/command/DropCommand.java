package io.github.notedarck.thedropper.command;

import io.github.notedarck.thedropper.arena.ArenaManager;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;

public final class DropCommand implements CommandExecutor, TabCompleter {
    private final ArenaManager manager;
    public DropCommand(ArenaManager manager) { this.manager = manager; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Somente jogadores podem usar este comando."); return true; }
        String sub = args.length == 0 ? "play" : args[0].toLowerCase();
        if (!sub.equals("leave") && !sub.equals("sair") && !player.hasPermission("thedropper.play")) {
            player.sendMessage("§cVocê não tem permissão para usar este comando.");
            return true;
        }
        switch (sub) {
            case "play", "join" -> manager.join(player);
            case "leave", "sair" -> manager.leave(player, "Você saiu da partida.");
            case "stats" -> manager.stats().openBook(player, manager);
            case "menu", "arenas", "arena" -> manager.openArenaMenu(player);
            default -> player.sendMessage("§bTheDropper §8» §fUse /drop <play|leave|stats|menu>");
        }
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) { return args.length == 1 ? List.of("play", "leave", "stats", "menu", "arenas") : List.of(); }
}
