package io.github.notedarck.thedropper.listener;

import io.github.notedarck.thedropper.arena.ArenaManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ArenaListener implements Listener {
    private final ArenaManager manager;
    public ArenaListener(ArenaManager manager) { this.manager = manager; }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!manager.isPlaying(player) || manager.state() != ArenaManager.State.RUNNING) return;
        if (event.getTo() == null) return;
        if (event.getTo().getY() <= manager.deathY()) { manager.fail(player); return; }
        if (event.getTo().getWorld().equals(manager.finish().getWorld()) && event.getTo().distanceSquared(manager.finish()) <= manager.finishRadius() * manager.finishRadius()) manager.finish(player);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !manager.isPlaying(player)) return;
        event.setCancelled(true);
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) manager.fail(player);
    }

    @EventHandler public void onBreak(BlockBreakEvent event) { if (manager.isPlaying(event.getPlayer()) && manager.protectedArena()) event.setCancelled(true); }
    @EventHandler public void onPlace(BlockPlaceEvent event) { if (manager.isPlaying(event.getPlayer()) && manager.protectedArena()) event.setCancelled(true); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { if (manager.isPlaying(event.getPlayer())) manager.leave(event.getPlayer(), "Você saiu da partida."); }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!manager.isArenaMenu(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (event.getClickedInventory() == event.getView().getTopInventory()) manager.clickArenaMenu(player, event.getRawSlot());
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (manager.isArenaMenu(event.getView().getTitle())) event.setCancelled(true);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (manager.isPlaying(event.getPlayer()) && (event.getMessage().toLowerCase().startsWith("/stop") || event.getMessage().toLowerCase().startsWith("/reload"))) event.setCancelled(true);
    }
}
