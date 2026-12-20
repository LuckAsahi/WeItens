package com.weitems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

public enum ToolItem {
    WAND(Material.WOODEN_AXE, "Varinha de Seleção", NamedTextColor.GOLD,
            "Clique esquerdo em bloco: posição 1",
            "Clique direito em bloco: posição 2"),
    BRUSH(Material.BRUSH, "Pincel de Blocos", NamedTextColor.LIGHT_PURPLE,
            "Clique direito em bloco: escolhe o bloco",
            "Agachado + clique direito: adiciona à mistura",
            "(repetir o mesmo bloco aumenta a proporção)",
            "Clique direito no ar: usa ar (apaga blocos)"),
    SET(Material.GOLDEN_SHOVEL, "Preencher", NamedTextColor.YELLOW,
            "Clique direito: preenche a seleção",
            "com a paleta do Pincel"),
    REPLACE(Material.GOLDEN_PICKAXE, "Substituir", NamedTextColor.AQUA,
            "Clique direito em um bloco: troca todos os",
            "blocos desse tipo na seleção pela",
            "paleta do Pincel"),
    COPY(Material.BOOK, "Copiar", NamedTextColor.GREEN,
            "Clique direito: copia a seleção",
            "(fique perto do canto ao copiar)"),
    PASTE(Material.PAPER, "Colar", NamedTextColor.GREEN,
            "Clique direito em bloco: cola ali",
            "Clique direito no ar: cola onde você está"),
    UNDO(Material.RED_DYE, "Desfazer", NamedTextColor.RED,
            "Clique direito: desfaz a última edição"),
    REDO(Material.LIME_DYE, "Refazer", NamedTextColor.GREEN,
            "Clique direito: refaz a edição desfeita");

    private static NamespacedKey key;

    private final Material material;
    private final String displayName;
    private final NamedTextColor color;
    private final String[] lore;

    ToolItem(Material material, String displayName, NamedTextColor color, String... lore) {
        this.material = material;
        this.displayName = displayName;
        this.color = color;
        this.lore = lore;
    }

    public static void init(Plugin plugin) {
        key = new NamespacedKey(plugin, "tool");
    }

    public ItemStack create() {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(displayName, color)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Component.text(line, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lines);
        meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, name());
        item.setItemMeta(meta);
        return item;
    }

    /** Retorna a ferramenta correspondente ao item, ou null se não for um item do plugin. */
    public static ToolItem from(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer()
                .get(key, PersistentDataType.STRING);
        if (id == null) return null;
        try {
            return valueOf(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
