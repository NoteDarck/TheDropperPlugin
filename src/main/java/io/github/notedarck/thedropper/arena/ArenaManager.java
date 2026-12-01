package io.github.notedarck.thedropper.arena;

import io.github.notedarck.thedropper.TheDropperPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.*;
import java.util.stream.Collectors;

public final class ArenaManager {
    public enum State { WAITING, STARTING, RUNNING, ENDING }

    private final TheDropperPlugin plugin;
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Map<UUID, PlayerState> savedStates = new HashMap<>();
    private State state = State.WAITING;
    private BukkitTask task;
    private int countdown;
    private int remaining;
    private int gameTime;
    private UUID winner;

    public ArenaManager(TheDropperPlugin plugin) {
        this.plugin = plugin;
        this.remaining = plugin.getConfig().getInt("settings.game-time-seconds", 120);
    }

    public TheDropperPlugin plugin() { return plugin; }
    public State state() { return state; }
    public Set<UUID> players() { return Collections.unmodifiableSet(players); }
    public boolean isPlaying(Player player) { return players.contains(player.getUniqueId()); }
    public int maxPlayers() { return plugin.getConfig().getInt("settings.max-players", 8); }
    public int minPlayers() { return plugin.getConfig().getInt("settings.min-players", 1); }

    public void join(Player player) {
        if (isPlaying(player)) { message(player, "Você já está na arena."); return; }
        if (state == State.RUNNING || state == State.ENDING) { message(player, "A partida já começou. Tente novamente em instantes."); return; }
        if (players.size() >= maxPlayers()) { message(player, "A arena está cheia."); return; }
        savedStates.put(player.getUniqueId(), PlayerState.capture(player));
        players.add(player.getUniqueId());
        player.setGameMode(GameMode.ADVENTURE);
        player.getInventory().clear();
        player.teleport(location("arena.spawn"));
        message(player, "Você entrou na fila. Jogadores: " + players.size() + "/" + maxPlayers());
        if (players.size() >= minPlayers() && state == State.WAITING) startCountdown();
        updateScoreboards();
    }

    public void leave(Player player, String reason) {
        if (!isPlaying(player)) { message(player, "Você não está em uma partida."); return; }
        players.remove(player.getUniqueId());
        restore(player);
        message(player, reason);
        if (players.isEmpty()) reset();
        else if (state == State.STARTING && players.size() < minPlayers()) cancelCountdown();
        updateScoreboards();
    }

    public void forceStart() { if (!players.isEmpty() && state == State.WAITING) startCountdown(); }

    public void forceStop() {
        for (UUID uuid : new ArrayList<>(players)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) restore(player);
        }
        reset();
    }

    private void startCountdown() {
        state = State.STARTING;
        countdown = plugin.getConfig().getInt("settings.countdown-seconds", 10);
        cancelTask();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (players.size() < minPlayers()) { cancelCountdown(); return; }
            if (countdown <= 0) { beginGame(); return; }
            if (countdown <= 5 || countdown % 5 == 0) broadcast("Partida iniciando em " + countdown + "...");
            updateScoreboards();
            countdown--;
        }, 0L, 20L);
    }

    private void cancelCountdown() {
        cancelTask(); state = State.WAITING; broadcast("Contagem cancelada: jogadores insuficientes."); updateScoreboards();
    }

    private void beginGame() {
        cancelTask(); state = State.RUNNING; gameTime = 0; remaining = plugin.getConfig().getInt("settings.game-time-seconds", 120);
        for (UUID uuid : players) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) { player.teleport(location("arena.spawn")); player.setGameMode(GameMode.ADVENTURE); player.sendTitle("§b§lDROP!", "§fBoa sorte", 5, 30, 10); }
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            gameTime++; remaining--;
            updateScoreboards();
            if (remaining <= 0) end(null, "Tempo esgotado.");
        }, 20L, 20L);
    }

    public void finish(Player player) {
        if (!isPlaying(player) || state != State.RUNNING) return;
        winner = player.getUniqueId();
        end(player, player.getName() + " venceu o Dropper!");
    }

    public void fail(Player player) {
        if (!isPlaying(player) || state != State.RUNNING) return;
        player.teleport(location("arena.spawn"));
        player.setFallDistance(0);
        message(player, "Você caiu! Tente novamente.");
    }

    private void end(Player winnerPlayer, String text) {
        if (state != State.RUNNING) return;
        cancelTask(); state = State.ENDING; broadcast(text);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (UUID uuid : new ArrayList<>(players)) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) restore(player);
            }
            reset();
        }, 60L);
    }

    private void restore(Player player) {
        PlayerState state = savedStates.remove(player.getUniqueId());
        if (state != null) state.restore(player); else player.teleport(lobby());
    }

    private void reset() {
        cancelTask(); players.clear(); savedStates.clear(); state = State.WAITING; winner = null; remaining = 0; updateScoreboards();
    }

    public void shutdown() { forceStop(); }

    public void updateScoreboards() {
        for (UUID uuid : players) {
            Player player = Bukkit.getPlayer(uuid); if (player == null) continue;
            Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective objective = board.registerNewObjective("dropper", "dummy", "§b§lTHE DROPPER");
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.getScore("§7 ").setScore(6);
            objective.getScore("§fEstado: §b" + state.name()).setScore(5);
            objective.getScore("§fJogadores: §b" + players.size() + "/" + maxPlayers()).setScore(4);
            objective.getScore("§fTempo: §b" + (state == State.RUNNING ? remaining : countdown)).setScore(3);
            objective.getScore("§7 ").setScore(2);
            objective.getScore("§fUse §b/drop leave").setScore(1);
            player.setScoreboard(board);
        }
    }

    public Location location(String path) {
        String base = path.startsWith("arena") ? "arena." : "";
        String worldName = plugin.getConfig().getString(base + (path.equals("lobby") ? "world" : path.substring(path.lastIndexOf('.') + 1) + ".world"));
        if (path.equals("lobby")) worldName = plugin.getConfig().getString("lobby.world", "world");
        else worldName = plugin.getConfig().getString(path + ".world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) world = Bukkit.getWorlds().get(0);
        String prefix = path;
        return new Location(world, plugin.getConfig().getDouble(prefix + ".x"), plugin.getConfig().getDouble(prefix + ".y"), plugin.getConfig().getDouble(prefix + ".z"), (float) plugin.getConfig().getDouble(prefix + ".yaw"), (float) plugin.getConfig().getDouble(prefix + ".pitch"));
    }

    public Location lobby() { return location("lobby"); }
    public Location finish() { return location("arena.finish"); }
    public double finishRadius() { return plugin.getConfig().getDouble("arena.finish.radius", 3.0); }
    public double deathY() { return plugin.getConfig().getDouble("arena.death-y", 60.0); }
    public boolean protectedArena() { return plugin.getConfig().getBoolean("settings.protect-arena", true); }

    private void cancelTask() { if (task != null) { task.cancel(); task = null; } }
    private void broadcast(String message) { for (UUID uuid : players) { Player p = Bukkit.getPlayer(uuid); if (p != null) message(p, message); } }
    private void message(Player p, String message) { p.sendMessage(color(plugin.getConfig().getString("messages.prefix", "") + message)); }
    private String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }

    public String info() { return "estado=" + state + ", jogadores=" + players.size() + "/" + maxPlayers() + ", tempo=" + remaining; }
}
