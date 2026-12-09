package com.fnc.client.module.impl;

import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.HudModule;
import com.fnc.client.util.Draw;
import net.minecraft.item.ItemStack;

/** Base para HUDs que contam itens do inventario (recursos do BedWars, sopas do HG). */
public abstract class ItemCounterHud extends HudModule {
    private static final int ROW = 17;
    private final int defaultRowY;

    protected ItemCounterHud(String id, String name, String desc, Category cat, boolean def, int defaultRowY) {
        super(id, name, desc, cat, def);
        this.defaultRowY = defaultRowY;
    }

    /** Icones exibidos. */
    protected abstract ItemStack[] icons();

    /** Rotulos (mesmo tamanho de icons()). */
    protected abstract String[] labels();

    /** Quantidades atuais (mesmo tamanho de icons()). */
    protected abstract int[] counts();

    /** Conta itens no inventario principal que satisfazem o filtro. */
    protected static int count(ItemFilter filter) {
        if (mc.thePlayer == null) return 0;
        int total = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory) {
            if (s != null && filter.matches(s)) total += s.stackSize;
        }
        return total;
    }

    public interface ItemFilter {
        boolean matches(ItemStack stack);
    }

    @Override
    public int getWidth(boolean preview) {
        int max = 0;
        for (String l : labels()) max = Math.max(max, Draw.width(l + ": 000"));
        return 18 + max + 6;
    }

    @Override
    public int getHeight(boolean preview) {
        return icons().length * ROW + 2;
    }

    @Override
    public void render(boolean preview) {
        ItemStack[] icons = icons();
        String[] labels = labels();
        int[] counts = counts();
        Draw.rect(0, 0, getWidth(preview), getHeight(preview), Draw.BG);
        for (int i = 0; i < icons.length; i++) {
            int y = 1 + i * ROW;
            Compat.renderItem(icons[i], 1, y);
            int c = counts[i];
            Draw.text(labels[i] + ": " + c, 19, y + 4, c > 0 ? 0xFFFFFFFF : 0xFF777777);
        }
    }

    @Override
    public int defaultX(int w, int h) {
        return 4;
    }

    @Override
    public int defaultY(int w, int h) {
        return defaultRowY;
    }
}
