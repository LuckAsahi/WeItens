package com.weitems;

import com.sk89q.worldedit.EmptyClipboardException;
import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

/**
 * Desenha com partículas (só para quem está segurando um item do plugin):
 * - verde: a área selecionada
 * - azul: onde o clipboard vai ser colado (segurando o item Colar)
 */
public final class SelectionVisualizer implements Runnable {

    private static final double MAX_DISTANCE_SQ = 48.0 * 48.0;
    private static final int MAX_PER_EDGE = 80;

    private static final Particle.DustOptions SELECTION =
            new Particle.DustOptions(Color.fromRGB(60, 255, 120), 1.0f);
    private static final Particle.DustOptions PASTE =
            new Particle.DustOptions(Color.fromRGB(80, 180, 255), 1.0f);

    @Override
    public void run() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            ToolItem main = ToolItem.from(p.getInventory().getItemInMainHand());
            ToolItem off = ToolItem.from(p.getInventory().getItemInOffHand());
            if (main == null && off == null) continue;
            if (!p.hasPermission("weitems.use")) continue;

            LocalSession session = WorldEdit.getInstance().getSessionManager()
                    .get(BukkitAdapter.adapt(p));

            drawSelection(p, session);
            if (main == ToolItem.PASTE) drawPastePreview(p, session);
        }
    }

    private void drawSelection(Player p, LocalSession session) {
        try {
            Region r = session.getSelection(BukkitAdapter.adapt(p.getWorld()));
            BlockVector3 min = r.getMinimumPoint();
            BlockVector3 max = r.getMaximumPoint();
            box(p,
                    min.getBlockX(), min.getBlockY(), min.getBlockZ(),
                    max.getBlockX() + 1, max.getBlockY() + 1, max.getBlockZ() + 1,
                    SELECTION);
        } catch (IncompleteRegionException ignored) {
            // sem seleção completa ainda
        }
    }

    private void drawPastePreview(Player p, LocalSession session) {
        try {
            ClipboardHolder holder = session.getClipboard();
            Clipboard clipboard = holder.getClipboard();
            Region r = clipboard.getRegion();
            BlockVector3 origin = clipboard.getOrigin();

            Location target = pasteTarget(p);
            BlockVector3 to = BlockVector3.at(
                    target.getBlockX(), target.getBlockY(), target.getBlockZ());

            BlockVector3 min = r.getMinimumPoint().subtract(origin).add(to);
            BlockVector3 max = r.getMaximumPoint().subtract(origin).add(to);
            box(p,
                    min.getBlockX(), min.getBlockY(), min.getBlockZ(),
                    max.getBlockX() + 1, max.getBlockY() + 1, max.getBlockZ() + 1,
                    PASTE);
        } catch (EmptyClipboardException ignored) {
            // nada copiado ainda
        }
    }

    /** Mesmo critério do clique: bloco mirado (face de fora) ou a posição do jogador. */
    private Location pasteTarget(Player p) {
        RayTraceResult res = p.rayTraceBlocks(6.0);
        if (res != null && res.getHitBlock() != null && res.getHitBlockFace() != null) {
            return res.getHitBlock().getRelative(res.getHitBlockFace()).getLocation();
        }
        return p.getLocation();
    }

    // ---------- desenho ----------

    private void box(Player p, double x1, double y1, double z1,
                     double x2, double y2, double z2, Particle.DustOptions opt) {
        Location base = p.getLocation();
        double[] xs = {x1, x2};
        double[] ys = {y1, y2};
        double[] zs = {z1, z2};

        for (double y : ys) for (double z : zs) line(p, base, x1, y, z, x2, y, z, opt);
        for (double x : xs) for (double z : zs) line(p, base, x, y1, z, x, y2, z, opt);
        for (double x : xs) for (double y : ys) line(p, base, x, y, z1, x, y, z2, opt);
    }

    private void line(Player p, Location base,
                      double x1, double y1, double z1,
                      double x2, double y2, double z2, Particle.DustOptions opt) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = (int) Math.min((long) MAX_PER_EDGE, Math.max(1L, Math.round(len / 0.75)));

        double bx = base.getX(), by = base.getY(), bz = base.getZ();
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double x = x1 + dx * t, y = y1 + dy * t, z = z1 + dz * t;

            double ox = x - bx, oy = y - by, oz = z - bz;
            if (ox * ox + oy * oy + oz * oz > MAX_DISTANCE_SQ) continue;

            p.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, opt);
        }
    }
}
