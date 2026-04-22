package com.potato.improvedDebugStick;

import com.potato.improvedDebugStick.Commands.PluginReloadCommand;
import com.potato.improvedDebugStick.Crafts.DebugStickCraft;
import com.potato.improvedDebugStick.Listeners.PlayerInteract;
import de.tr7zw.changeme.nbtapi.NBT;
import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {

    @Override
    public void onEnable() {
        boolean successInit = NBT.preloadApi();

        if (!successInit) {
            getLogger().info("Failed to preload NBT API!");
            getServer().getPluginManager().disablePlugin(this);

            return;
        }

        saveDefaultConfig();

        getServer().getPluginManager().registerEvents(new PlayerInteract(this), this);

        PluginReloadCommand command = new PluginReloadCommand(this);
        registerCommand(command.name(), command);

        crafts();
    }

    private void crafts() {
        new DebugStickCraft(this).register();
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
