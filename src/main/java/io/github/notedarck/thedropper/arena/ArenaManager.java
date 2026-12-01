package io.github.notedarck.thedropper.arena;

import io.github.notedarck.thedropper.TheDropperPlugin;
import io.github.notedarck.thedropper.stats.StatsManager;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.io.File;
import java.util.*;

public final class ArenaManager {
    public enum State { WAITING, STARTING, RUNNING, ENDING }

    private final TheDropperPlugin plugin;
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Map<UUID, PlayerState> savedStates = new HashMap<>();
    private final YamlConfiguration items;
    private final StatsManager stats;
    private State state = State.WAITING;
    private BukkitTask task;
    private int countdown;
    private int remaining;
    private UUID winner;
    private String activeArena;

    public ArenaManager(TheDropperPlugin plugin) {
        this.plugin = plugin;
        plugin.saveResource("items.yml", false);
        this.items = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "items.yml"));
        this.stats = new StatsManager(plugin);
        this.activeArena = arenaNames().stream().findFirst().orElse("starter");
        this.remaining = gameTime();
    }

    public TheDropperPlugin plugin() { return plugin; }
    public State state() { return state; }
    public Set<UUID> players() { return Collections.unmodifiableSet(players); }
    public boolean isPlaying(Player player) { return players.contains(player.getUniqueId()); }
    public int maxPlayers() { return plugin.getConfig().getInt("settings.max-players", 8); }
    public int minPlayers() { return plugin.getConfig().getInt("settings.min-players", 1); }
    public int gameTime() { return plugin.getConfig().getInt("settings.game-time-seconds", 120); }
    public String activeArena() { return activeArena; }
    public StatsManager stats() { return stats; }
    public String arenaPath() { return "arenas." + activeArena; }

    public List<String> arenaNames() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("arenas");
        return section == null ? List.of() : new ArrayList<>(section.getKeys(false));
    }

    public boolean arenaEnabled(String name) { return plugin.getConfig().getBoolean("arenas." + name + ".enabled", true); }
    public String arenaDisplayName(String name) { return plugin.getConfig().getString("arenas." + name + ".display-name", name); }

    public void join(Player player) { join(player, activeArena); }

    public void join(Player player, String arena) {
        if (!arenaNames().contains(arena) || !arenaEnabled(arena)) { message(player, "Essa arena não está disponível."); return; }
        if (isPlaying(player)) { message(player, "Você já está na arena."); return; }
        if (state == State.RUNNING || state == State.ENDING) { message(player, "A partida já começou. Tente novamente em instantes."); return; }
        if (players.size() >= maxPlayers()) { message(player, "A arena está cheia."); return; }
        activeArena = arena;
        savedStates.put(player.getUniqueId(), PlayerState.capture(player));
        players.add(player.getUniqueId());
        player.setGameMode(GameMode.ADVENTURE);
        player.getInventory().clear();
        player.teleport(location("spawn"));
        message(player, "Você entrou em " + arenaDisplayName(activeArena) + ". Jogadores: " + players.size() + "/" + maxPlayers());
        if (players.size() >= minPlayers() && state == State.WAITING) startCountdown();
        updateScoreboards();
    }

    public void leave(Player player, String reason) {
        if (!isPlaying(player)) { message(player, "Você não está em uma partida."); return; }
        players.remove(player.getUniqueId()); restore(player); message(player, reason);
        if (players.isEmpty()) reset(); else if (state == State.STARTING && players.size() < minPlayers()) cancelCountdown();
        updateScoreboards();
    }

    public void forceStart() { if (!players.isEmpty() && state == State.WAITING) startCountdown(); }
    public void forceStop() { for (UUID uuid : new ArrayList<>(players)) { Player p = Bukkit.getPlayer(uuid); if (p != null) restore(p); } reset(); }

    private void startCountdown() {
        state = State.STARTING; countdown = plugin.getConfig().getInt("settings.countdown-seconds", 10); cancelTask();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (players.size() < minPlayers()) { cancelCountdown(); return; }
            if (countdown <= 0) { beginGame(); return; }
            if (countdown <= 5 || countdown % 5 == 0) broadcast("Partida iniciando em " + countdown + "...");
            updateScoreboards(); countdown--;
        }, 0L, 20L);
    }

    private void cancelCountdown() { cancelTask(); state = State.WAITING; broadcast("Contagem cancelada: jogadores insuficientes."); updateScoreboards(); }

    private void beginGame() {
        cancelTask(); state = State.RUNNING; remaining = gameTime();
        for (UUID uuid : players) { Player p = Bukkit.getPlayer(uuid); if (p != null) { stats.recordGame(p); p.teleport(location("spawn")); p.sendTitle("§b§lDROP!", "§fBoa sorte", 5, 30, 10); } }
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> { remaining--; updateScoreboards(); if (remaining <= 0) end("Tempo esgotado."); }, 20L, 20L);
    }

    public void finish(Player player) { if (!isPlaying(player) || state != State.RUNNING) return; winner = player.getUniqueId(); stats.recordWin(player, Math.max(1, gameTime() - remaining)); end(player.getName() + " venceu o Dropper!"); }
    public void fail(Player player) { if (!isPlaying(player) || state != State.RUNNING) return; stats.recordFall(player); player.teleport(location("spawn")); player.setFallDistance(0); message(player, "Você caiu! Tente novamente."); }

    private void end(String text) {
        if (state != State.RUNNING) return;
        cancelTask(); state = State.ENDING; broadcast(text);
        Bukkit.getScheduler().runTaskLater(plugin, () -> { for (UUID uuid : new ArrayList<>(players)) { Player p = Bukkit.getPlayer(uuid); if (p != null) restore(p); } reset(); }, 60L);
    }

    private void restore(Player player) { PlayerState state = savedStates.remove(player.getUniqueId()); if (state != null) state.restore(player); else player.teleport(lobby()); }
    private void reset() { cancelTask(); players.clear(); savedStates.clear(); state = State.WAITING; winner = null; remaining = 0; updateScoreboards(); }
    public void shutdown() { forceStop(); }

    public void openArenaMenu(Player player) {
        int size = Math.max(9, Math.min(54, items.getInt("menu.size", 27)));
        Inventory inventory = Bukkit.createInventory(null, size, color(items.getString("menu.title", "&bArenas de Dropper")));
        ItemStack filler = item("menu.filler", "", List.of());
        for (int i = 0; i < size; i++) inventory.setItem(i, filler);
        int slot = 10;
        for (String arena : arenaNames()) {
            if (slot >= size || slot == backSlot()) break;
            boolean enabled = arenaEnabled(arena);
            String path = enabled ? "menu.arena" : "menu.disabled";
            List<String> lore = items.getStringList(path + ".lore").stream().map(line -> replace(line, arena)).toList();
            inventory.setItem(slot++, item(path, replace(items.getString(path + ".name", arena), arena), lore));
        }
        inventory.setItem(statsSlot(), item("menu.stats", items.getString("menu.stats.name", "&bEstatísticas"), items.getStringList("menu.stats.lore")));
        inventory.setItem(backSlot(), item("menu.back", replace(items.getString("menu.back.name", "&cVoltar"), activeArena), items.getStringList("menu.back.lore").stream().map(line -> line.replace("%action%", backAction())).toList()));
        player.openInventory(inventory);
    }

    public boolean isArenaMenu(String title) { return color(items.getString("menu.title", "&bArenas de Dropper")).equals(title); }
    public void clickArenaMenu(Player player, int slot) {
        if (slot == backSlot()) { backFromMenu(player); return; }
        if (slot == statsSlot()) { stats.openBook(player, this); return; }
        int index = slot - 10;
        if (index < 0 || index >= arenaNames().size()) return;
        String arena = arenaNames().get(index);
        if (arenaEnabled(arena)) { player.closeInventory(); join(player, arena); }
    }

    public int backSlot() { return Math.max(0, Math.min(items.getInt("menu.size", 27) - 1, items.getInt("menu.back.slot", 22))); }
    public int statsSlot() { return Math.max(0, Math.min(items.getInt("menu.size", 27) - 1, items.getInt("menu.stats.slot", 4))); }

    public String backAction() {
        String action = items.getString("menu.back.action", "lobby").toLowerCase(Locale.ROOT);
        return action.equals("spawn") ? "spawn" : "lobby";
    }

    private void backFromMenu(Player player) {
        player.closeInventory();
        if (isPlaying(player)) { message(player, "Você está em uma partida. Use /drop leave primeiro."); return; }
        player.teleport(backAction().equals("spawn") ? location("spawn") : lobby());
        message(player, backAction().equals("spawn") ? "Você voltou ao spawn da arena." : "Você voltou ao lobby.");
    }

    private ItemStack item(String path, String name, List<String> lore) {
        Material material = Material.matchMaterial(items.getString(path + ".material", "STONE"));
        ItemStack stack = new ItemStack(material == null ? Material.STONE : material);
        ItemMeta meta = stack.getItemMeta(); meta.setDisplayName(color(name)); meta.setLore(lore.stream().map(this::color).toList()); stack.setItemMeta(meta); return stack;
    }

    private String replace(String text, String arena) { return text.replace("%arena%", arenaDisplayName(arena)).replace("%status%", state.name()).replace("%players%", String.valueOf(players.size())).replace("%max_players%", String.valueOf(maxPlayers())); }

    public void updateScoreboards() {
        for (UUID uuid : players) { Player p = Bukkit.getPlayer(uuid); if (p == null) continue; Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard(); Objective objective = board.registerNewObjective("dropper", "dummy", "§b§lTHE DROPPER"); objective.setDisplaySlot(DisplaySlot.SIDEBAR); objective.getScore("§7 ").setScore(6); objective.getScore("§fArena: §b" + arenaDisplayName(activeArena)).setScore(5); objective.getScore("§fEstado: §b" + state.name()).setScore(4); objective.getScore("§fJogadores: §b" + players.size() + "/" + maxPlayers()).setScore(3); objective.getScore("§fTempo: §b" + (state == State.RUNNING ? remaining : countdown)).setScore(2); objective.getScore("§f/drop menu").setScore(1); p.setScoreboard(board); }
    }

    public Location location(String part) {
        String prefix = part.equals("lobby") ? "lobby" : arenaPath() + "." + part;
        String worldName = plugin.getConfig().getString(prefix + ".world", "world"); World world = Bukkit.getWorld(worldName); if (world == null) world = Bukkit.getWorlds().get(0);
        return new Location(world, plugin.getConfig().getDouble(prefix + ".x"), plugin.getConfig().getDouble(prefix + ".y"), plugin.getConfig().getDouble(prefix + ".z"), (float) plugin.getConfig().getDouble(prefix + ".yaw"), (float) plugin.getConfig().getDouble(prefix + ".pitch"));
    }
    public Location lobby() { return location("lobby"); }
    public Location finish() { return location("finish"); }
    public double finishRadius() { return plugin.getConfig().getDouble(arenaPath() + ".finish.radius", 3.0); }
    public double deathY() { return plugin.getConfig().getDouble(arenaPath() + ".death-y", 60.0); }
    public boolean protectedArena() { return plugin.getConfig().getBoolean("settings.protect-arena", true); }
    private void cancelTask() { if (task != null) { task.cancel(); task = null; } }
    private void broadcast(String text) { for (UUID uuid : players) { Player p = Bukkit.getPlayer(uuid); if (p != null) message(p, text); } }
    private void message(Player p, String text) { p.sendMessage(color(plugin.getConfig().getString("messages.prefix", "") + text)); }
    private String color(String text) { return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text); }
    public String info() { return "arena=" + activeArena + ", estado=" + state + ", jogadores=" + players.size() + "/" + maxPlayers() + ", tempo=" + remaining; }
}
