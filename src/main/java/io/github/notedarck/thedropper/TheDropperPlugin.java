package io.github.notedarck.thedropper;

import io.github.notedarck.thedropper.arena.ArenaManager;
import io.github.notedarck.thedropper.command.DropAdminCommand;
import io.github.notedarck.thedropper.command.DropCommand;
import io.github.notedarck.thedropper.listener.ArenaListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class TheDropperPlugin extends JavaPlugin {
    private ArenaManager arenaManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        arenaManager = new ArenaManager(this);
        getServer().getPluginManager().registerEvents(new ArenaListener(arenaManager), this);
        getCommand("drop").setExecutor(new DropCommand(arenaManager));
        getCommand("drop").setTabCompleter(new DropCommand(arenaManager));
        getCommand("dropadmin").setExecutor(new DropAdminCommand(arenaManager));
        getCommand("dropadmin").setTabCompleter(new DropAdminCommand(arenaManager));
        getLogger().info("TheDropper enabled for Paper 26.2");
    }

    @Override
    public void onDisable() {
        if (arenaManager != null) arenaManager.shutdown();
    }
}
