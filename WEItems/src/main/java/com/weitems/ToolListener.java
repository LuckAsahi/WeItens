package com.weitems;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ToolListener implements Listener {

    private static final long COOLDOWN_MS = 250;
    private static final long BRUSH_COOLDOWN_MS = 350;
    private final Map<UUID, Long> lastUse = new HashMap<>();

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;

        ToolItem tool = ToolItem.from(e.getItem());
        if (tool == null) return;

        // Impede quebrar/colocar blocos ou usar o item normalmente
        e.setCancelled(true);

        Player p = e.getPlayer();
        if (!p.hasPermission("weitems.use")) {
            WEActions.err(p, "Você não tem permissão para usar este item.");
            return;
        }

        Action a = e.getAction();
        boolean left = a == Action.LEFT_CLICK_BLOCK || a == Action.LEFT_CLICK_AIR;
        boolean right = a == Action.RIGHT_CLICK_BLOCK || a == Action.RIGHT_CLICK_AIR;
        Block clicked = e.getClickedBlock();

        // Varinha: pos1 / pos2
        if (tool == ToolItem.WAND) {
            if (clicked == null) return;
            if (left) WEActions.setPos(p, clicked, true);
            else if (right) WEActions.setPos(p, clicked, false);
            return;
        }

        if (!right) return;

        // Pincel: escolhe / mistura / limpa a paleta
        if (tool == ToolItem.BRUSH) {
            if (onCooldown(p, BRUSH_COOLDOWN_MS)) return;
            if (clicked == null) {
                Palette.clearToAir(p);                    // clique no ar = ar (cancela a mistura)
            } else if (p.isSneaking()) {
                Palette.add(p, clicked.getType());        // agachado = adiciona à mistura
            } else {
                Palette.choose(p, clicked.getType());     // normal = escolhe só esse bloco
            }
            return;
        }

        if (onCooldown(p, COOLDOWN_MS)) return;

        switch (tool) {
            case SET -> WEActions.fill(p);
            case REPLACE -> {
                if (clicked == null) {
                    WEActions.err(p, "Clique direito em um bloco para escolher qual tipo substituir.");
                    return;
                }
                WEActions.replace(p, clicked.getType());
            }
            case COPY -> WEActions.copy(p);
            case PASTE -> {
                Location at = clicked != null
                        ? clicked.getRelative(e.getBlockFace()).getLocation()
                        : p.getLocation();
                WEActions.paste(p, at);
            }
            case UNDO -> WEActions.undo(p);
            case REDO -> WEActions.redo(p);
            default -> { }
        }
    }

    private boolean onCooldown(Player p, long ms) {
        long now = System.currentTimeMillis();
        Long last = lastUse.get(p.getUniqueId());
        if (last != null && now - last < ms) return true;
        lastUse.put(p.getUniqueId(), now);
        return false;
    }
}
