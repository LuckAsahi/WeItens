package com.weitems;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WEItemsCommand implements TabExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Só jogadores podem usar este comando.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("all")) {
            for (ToolItem tool : ToolItem.values()) give(p, tool);
            WEActions.ok(p, "Você recebeu todos os itens.");
            return true;
        }

        try {
            ToolItem tool = ToolItem.valueOf(args[0].toUpperCase(Locale.ROOT));
            give(p, tool);
            WEActions.ok(p, "Você recebeu: " + tool.name().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            WEActions.err(p, "Uso: /" + label + " [wand|brush|set|replace|copy|paste|undo|redo|all]");
        }
        return true;
    }

    private void give(Player p, ToolItem tool) {
        for (ItemStack left : p.getInventory().addItem(tool.create()).values()) {
            p.getWorld().dropItem(p.getLocation(), left);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            out.add("all");
            for (ToolItem t : ToolItem.values()) out.add(t.name().toLowerCase(Locale.ROOT));
            out.removeIf(s -> !s.startsWith(prefix));
        }
        return out;
    }
}
