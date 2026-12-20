package com.weitems;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.EmptyClipboardException;
import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.BukkitPlayer;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extension.platform.permission.ActorSelectorLimits;
import com.sk89q.worldedit.function.mask.BlockTypeMask;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.regions.selector.limit.SelectorLimits;
import com.sk89q.worldedit.regions.RegionSelector;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.block.BlockType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Toda a lógica que conversa com a API do WorldEdit. */
public final class WEActions {

    private WEActions() {}

    private static final WorldEdit WE = WorldEdit.getInstance();

    // ---------- mensagens ----------

    public static void ok(Player p, String msg) {
        p.sendMessage(Component.text("[WEItems] ", NamedTextColor.DARK_GRAY)
                .append(Component.text(msg, NamedTextColor.GREEN)));
    }

    public static void err(Player p, String msg) {
        p.sendMessage(Component.text("[WEItems] ", NamedTextColor.DARK_GRAY)
                .append(Component.text(msg, NamedTextColor.RED)));
    }

    // ---------- seleção ----------

    public static void setPos(Player p, Block b, boolean primary) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);
        World world = BukkitAdapter.adapt(p.getWorld());

        RegionSelector selector = session.getRegionSelector(world);
        SelectorLimits limits = ActorSelectorLimits.forActor(actor);
        BlockVector3 pos = BlockVector3.at(b.getX(), b.getY(), b.getZ());

        if (primary) {
            if (selector.selectPrimary(pos, limits)) {
                selector.explainPrimarySelection(actor, session, pos);
            }
        } else {
            if (selector.selectSecondary(pos, limits)) {
                selector.explainSecondarySelection(actor, session, pos);
            }
        }
    }

    // ---------- edições na seleção ----------

    @FunctionalInterface
    private interface RegionEdit {
        int run(EditSession es, Region region) throws WorldEditException;
    }

    private static void withRegion(Player p, RegionEdit edit) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);
        World world = BukkitAdapter.adapt(p.getWorld());

        Region region;
        try {
            region = session.getSelection(world);
        } catch (IncompleteRegionException ex) {
            err(p, "Selecione duas posições com a varinha primeiro.");
            return;
        }

        try (EditSession es = session.createEditSession(actor)) {
            int changed = edit.run(es, region);
            session.remember(es);
            ok(p, changed + " bloco(s) alterado(s).");
        } catch (WorldEditException ex) {
            err(p, "Erro do WorldEdit: " + ex.getMessage());
        }
    }

    public static void fill(Player p) {
        Pattern pattern = Palette.pattern(p);
        if (pattern == null) {
            err(p, "Escolha um bloco com o Pincel primeiro (clique direito em um bloco).");
            return;
        }
        withRegion(p, (es, region) -> es.setBlocks(region, pattern));
    }

    public static void replace(Player p, Material from) {
        BlockType fromType = BukkitAdapter.asBlockType(from);
        if (fromType == null) {
            err(p, "Esse bloco não pode ser substituído.");
            return;
        }
        Pattern pattern = Palette.pattern(p);
        if (pattern == null) {
            err(p, "Escolha um bloco com o Pincel primeiro (clique direito em um bloco).");
            return;
        }
        withRegion(p, (es, region) ->
                es.replaceBlocks(region, new BlockTypeMask(es, fromType), pattern));
    }

    // ---------- copiar / colar ----------

    public static void copy(Player p) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);
        World world = BukkitAdapter.adapt(p.getWorld());

        try {
            Region region = session.getSelection(world);
            try (EditSession es = session.createEditSession(actor)) {
                BlockArrayClipboard clipboard = new BlockArrayClipboard(region);
                clipboard.setOrigin(session.getPlacementPosition(actor));

                ForwardExtentCopy op = new ForwardExtentCopy(
                        es, region, clipboard, region.getMinimumPoint());
                Operations.complete(op);

                session.setClipboard(new ClipboardHolder(clipboard));
            }
            ok(p, "Seleção copiada.");
        } catch (IncompleteRegionException ex) {
            err(p, "Selecione duas posições com a varinha primeiro.");
        } catch (WorldEditException ex) {
            err(p, "Erro do WorldEdit: " + ex.getMessage());
        }
    }

    public static void paste(Player p, Location at) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);

        try {
            ClipboardHolder holder = session.getClipboard();
            try (EditSession es = session.createEditSession(actor)) {
                Operation op = holder.createPaste(es)
                        .to(BlockVector3.at(at.getBlockX(), at.getBlockY(), at.getBlockZ()))
                        .ignoreAirBlocks(false)
                        .build();
                Operations.complete(op);
                session.remember(es);
            }
            ok(p, "Colado.");
        } catch (EmptyClipboardException ex) {
            err(p, "Nada copiado ainda. Use o item Copiar primeiro.");
        } catch (WorldEditException ex) {
            err(p, "Erro do WorldEdit: " + ex.getMessage());
        }
    }

    // ---------- desfazer / refazer ----------

    public static void undo(Player p) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);
        EditSession es = session.undo(session.getBlockBag(actor), actor);
        if (es == null) err(p, "Nada para desfazer.");
        else ok(p, "Desfeito.");
    }

    public static void redo(Player p) {
        BukkitPlayer actor = BukkitAdapter.adapt(p);
        LocalSession session = WE.getSessionManager().get(actor);
        EditSession es = session.redo(session.getBlockBag(actor), actor);
        if (es == null) err(p, "Nada para refazer.");
        else ok(p, "Refeito.");
    }
}
