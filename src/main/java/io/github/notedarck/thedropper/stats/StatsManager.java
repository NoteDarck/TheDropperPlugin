package io.github.notedarck.thedropper.stats;

import io.github.notedarck.thedropper.TheDropperPlugin;
import io.github.notedarck.thedropper.arena.ArenaManager;
import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.Material;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class StatsManager {
    private final TheDropperPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public StatsManager(TheDropperPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void recordGame(Player player) { increment(player, "games"); }
    public void recordWin(Player player, int seconds) {
        increment(player, "wins");
        int best = get(player, "best-time");
        if (best == 0 || seconds < best) set(player, "best-time", seconds);
        save();
    }
    public void recordFall(Player player) { increment(player, "falls"); }

    public int get(Player player, String key) { return data.getInt(path(player) + "." + key, 0); }
    private void increment(Player player, String key) { set(player, key, get(player, key) + 1); save(); }
    private void set(Player player, String key, int value) { data.set(path(player) + "." + key, value); }
    private String path(Player player) { return "players." + player.getUniqueId(); }

    public void openBook(Player player, ArenaManager arenaManager) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setTitle("Estatísticas");
        meta.setAuthor("TheDropper");
        meta.addPage(
                page("&b&lTHE DROPPER\n\n&0Jogador: &b" + player.getName() +
                        "\n\n&0Partidas: &b" + get(player, "games") +
                        "\n&0Vitórias: &b" + get(player, "wins") +
                        "\n&0Quedas: &b" + get(player, "falls") +
                        "\n&0Melhor tempo: &b" + formatTime(get(player, "best-time"))),
                page("&b&lPARTIDA ATUAL\n\n&0Arena: &b" + arenaManager.arenaDisplayName(arenaManager.activeArena()) +
                        "\n&0Estado: &b" + arenaManager.state().name() +
                        "\n&0Jogadores: &b" + arenaManager.players().size() + "/" + arenaManager.maxPlayers() +
                        "\n\n&0Use &b/drop menu &0para escolher outra arena."));
        book.setItemMeta(meta);
        player.openBook(book);
    }

    private String page(String text) { return ChatColor.translateAlternateColorCodes('&', text); }
    private String formatTime(int seconds) { return seconds <= 0 ? "--" : (seconds / 60) + "m " + (seconds % 60) + "s"; }
    private void save() { try { data.save(file); } catch (IOException exception) { plugin.getLogger().warning("Não foi possível salvar stats.yml: " + exception.getMessage()); } }
}
