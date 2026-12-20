package com.weitems;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.function.pattern.RandomPattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Paleta de blocos de cada jogador (guardada no próprio jogador, então
 * sobrevive a reinícios). Blocos repetidos aumentam a proporção na mistura.
 */
public final class Palette {

    private static final int MAX_ENTRIES = 64;
    private static NamespacedKey key;

    private Palette() {}

    public static void init(Plugin plugin) {
        key = new NamespacedKey(plugin, "palette");
    }

    public static List<Material> get(Player p) {
        List<Material> out = new ArrayList<>();
        String raw = p.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (raw == null || raw.isEmpty()) return out;
        for (String s : raw.split(",")) {
            Material m = Material.matchMaterial(s);
            if (m != null && m.isBlock()) out.add(m);
        }
        return out;
    }

    private static void save(Player p, List<Material> list) {
        StringBuilder sb = new StringBuilder();
        for (Material m : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(m.name());
        }
        p.getPersistentDataContainer().set(key, PersistentDataType.STRING, sb.toString());
    }

    /** Clique direito em bloco: a paleta passa a ter só esse bloco. */
    public static void choose(Player p, Material m) {
        save(p, List.of(m));
        announce(p);
    }

    /** Agachado + clique direito: adiciona o bloco à mistura. */
    public static void add(Player p, Material m) {
        List<Material> list = get(p);
        // paleta vazia ou só "ar": começa uma mistura nova
        if (list.size() == 1 && list.get(0).isAir()) list.clear();
        if (list.size() >= MAX_ENTRIES) {
            p.sendActionBar(Component.text("Paleta cheia.", NamedTextColor.RED));
            return;
        }
        list.add(m);
        save(p, list);
        announce(p);
    }

    /** Clique no ar: cancela a mistura e passa a usar ar (apaga blocos). */
    public static void clearToAir(Player p) {
        save(p, List.of(Material.AIR));
        announce(p);
    }

    public static boolean isEmpty(Player p) {
        return get(p).isEmpty();
    }

    /** Monta o padrão do WorldEdit a partir da paleta, ou null se estiver vazia. */
    public static Pattern pattern(Player p) {
        List<Material> list = get(p);
        if (list.isEmpty()) return null;

        Map<Material, Integer> counts = counts(list);
        if (counts.size() == 1) {
            return BukkitAdapter.adapt(list.get(0).createBlockData());
        }
        RandomPattern random = new RandomPattern();
        for (Map.Entry<Material, Integer> e : counts.entrySet()) {
            random.add(BukkitAdapter.adapt(e.getKey().createBlockData()), e.getValue());
        }
        return random;
    }

    public static void announce(Player p) {
        List<Material> list = get(p);
        if (list.isEmpty()) {
            p.sendActionBar(Component.text("Paleta vazia", NamedTextColor.GRAY));
            return;
        }
        Map<Material, Integer> counts = counts(list);
        if (counts.size() == 1 && list.get(0).isAir()) {
            p.sendActionBar(Component.text("Paleta: ar (apaga blocos)", NamedTextColor.LIGHT_PURPLE));
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Material, Integer> e : counts.entrySet()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(name(e.getKey())).append(' ')
              .append(Math.round(100.0 * e.getValue() / list.size())).append('%');
        }
        p.sendActionBar(Component.text("Paleta: " + sb, NamedTextColor.LIGHT_PURPLE));
    }

    private static Map<Material, Integer> counts(List<Material> list) {
        Map<Material, Integer> counts = new LinkedHashMap<>();
        for (Material m : list) counts.merge(m, 1, Integer::sum);
        return counts;
    }

    private static String name(Material m) {
        return m.isAir() ? "ar" : m.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
