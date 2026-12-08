package com.fnc.client.module.impl;

import net.minecraft.init.Blocks;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.HudModule;
import com.fnc.client.util.Draw;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Mostra armadura e item na mao com durabilidade. */
public class ArmorStatus extends HudModule {
    private static final int ROW = 17;
    private static ItemStack[] previewItems;

    public ArmorStatus() {
        super("armor", "Armor Status", "Durabilidade da armadura", Category.HUD, true);
    }

    private ItemStack[] items(boolean preview) {
        if (mc.thePlayer == null || preview && isEmpty()) {
            if (previewItems == null) {
                previewItems = new ItemStack[]{
                        new ItemStack(Items.diamond_helmet), new ItemStack(Items.diamond_chestplate),
                        new ItemStack(Items.diamond_leggings), new ItemStack(Items.diamond_boots),
                        new ItemStack(Items.diamond_sword)};
            }
            return previewItems;
        }
        ItemStack[] armor = mc.thePlayer.inventory.armorInventory;
        // armorInventory: 0 = botas ... 3 = capacete -> mostramos do capacete para as botas
        return new ItemStack[]{armor[3], armor[2], armor[1], armor[0], mc.thePlayer.getCurrentEquippedItem()};
    }

    private boolean isEmpty() {
        if (mc.thePlayer == null) return true;
        for (ItemStack s : mc.thePlayer.inventory.armorInventory) if (s != null) return false;
        return mc.thePlayer.getCurrentEquippedItem() == null;
    }

    @Override
    public int getWidth(boolean preview) {
        return 18 + Draw.width("0000") + 4;
    }

    @Override
    public int getHeight(boolean preview) {
        int n = 0;
        for (ItemStack s : items(preview)) if (s != null) n++;
        return Math.max(ROW, n * ROW);
    }

    @Override
    public void render(boolean preview) {
        int y = 0;
        for (ItemStack s : items(preview)) {
            if (s == null) continue;
            Compat.renderItem(s, 0, y);
            if (s.isItemStackDamageable()) {
                int left = s.getMaxDamage() - s.getItemDamage();
                float pct = left / (float) s.getMaxDamage();
                int color = pct > 0.5f ? 0xFF55FF55 : pct > 0.2f ? 0xFFFFFF55 : 0xFFFF5555;
                Draw.text(String.valueOf(left), 18, y + 4, color);
            } else if (s.stackSize > 1) {
                Draw.text(String.valueOf(s.stackSize), 18, y + 4, 0xFFFFFFFF);
            }
            y += ROW;
        }
    }

    @Override
    public int defaultX(int w, int h) {
        return w - getWidth(true) - 4;
    }

    @Override
    public int defaultY(int w, int h) {
        return 96;
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.diamond_chestplate);
    }
}
