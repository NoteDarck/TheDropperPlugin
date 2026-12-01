package io.github.notedarck.thedropper.arena;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;

public final class PlayerState {
    private final Location location;
    private final ItemStack[] inventory;
    private final ItemStack[] armor;
    private final ItemStack offhand;
    private final GameMode gameMode;
    private final boolean allowFlight;
    private final boolean flying;
    private final int level;
    private final float exp;
    private final Collection<PotionEffect> effects;

    private PlayerState(Player player) {
        this.location = player.getLocation().clone();
        this.inventory = player.getInventory().getContents().clone();
        this.armor = player.getInventory().getArmorContents().clone();
        this.offhand = player.getInventory().getItemInOffHand().clone();
        this.gameMode = player.getGameMode();
        this.allowFlight = player.getAllowFlight();
        this.flying = player.isFlying();
        this.level = player.getLevel();
        this.exp = player.getExp();
        this.effects = player.getActivePotionEffects();
    }

    public static PlayerState capture(Player player) {
        return new PlayerState(player);
    }

    public void restore(Player player) {
        player.teleport(location);
        player.getInventory().setContents(inventory);
        player.getInventory().setArmorContents(armor);
        player.getInventory().setItemInOffHand(offhand);
        player.setGameMode(gameMode);
        player.setAllowFlight(allowFlight);
        player.setFlying(allowFlight && flying);
        player.setLevel(level);
        player.setExp(exp);
        for (PotionEffect effect : player.getActivePotionEffects()) player.removePotionEffect(effect.getType());
        player.addPotionEffects(effects);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setFireTicks(0);
    }
}
