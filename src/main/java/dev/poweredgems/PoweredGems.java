package dev.poweredgems;

import org.bukkit.plugin.java.JavaPlugin;

public final class PoweredGems extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("Hello World");
    }

    @Override
    public void onDisable() {
        getLogger().info("PoweredGems has been disabled.");
    }
}
