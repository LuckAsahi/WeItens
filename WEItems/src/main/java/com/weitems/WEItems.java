package com.weitems;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class WEItems extends JavaPlugin {

    @Override
    public void onEnable() {
        ToolItem.init(this);
        Palette.init(this);
        getServer().getPluginManager().registerEvents(new ToolListener(), this);

        PluginCommand cmd = getCommand("weitems");
        if (cmd != null) {
            WEItemsCommand handler = new WEItemsCommand();
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        // partículas da seleção / prévia de colagem (a cada 10 ticks)
        getServer().getScheduler().runTaskTimer(this, new SelectionVisualizer(), 20L, 10L);

        getLogger().info("WEItems ativado.");
    }
}
