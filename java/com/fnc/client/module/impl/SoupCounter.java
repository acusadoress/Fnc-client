package com.fnc.client.module.impl;

import com.fnc.client.module.Category;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** HG: conta sopas e materiais de recraft (potes, cogumelos, cacau). */
public class SoupCounter extends ItemCounterHud {
    private ItemStack[] icons;
    private static final String[] LABELS = {"Sopas", "Potes", "Cogumelos", "Cacau"};

    public SoupCounter() {
        super("hg_soups", "Contador de Sopas (HG)", "Sopas e recraft no inventario", Category.HG, true, 245);
    }

    @Override
    protected ItemStack[] icons() {
        if (icons == null) {
            icons = new ItemStack[]{new ItemStack(Items.mushroom_stew), new ItemStack(Items.bowl),
                    new ItemStack(Blocks.red_mushroom), new ItemStack(Items.dye, 1, 3)};
        }
        return icons;
    }

    @Override
    protected String[] labels() {
        return LABELS;
    }

    @Override
    protected int[] counts() {
        final Item red = Item.getItemFromBlock(Blocks.red_mushroom);
        final Item brown = Item.getItemFromBlock(Blocks.brown_mushroom);
        int soups = count(new ItemFilter() {
            public boolean matches(ItemStack s) {
                return s.getItem() == Items.mushroom_stew;
            }
        });
        int bowls = count(new ItemFilter() {
            public boolean matches(ItemStack s) {
                return s.getItem() == Items.bowl;
            }
        });
        int reds = count(new ItemFilter() {
            public boolean matches(ItemStack s) {
                return s.getItem() == red;
            }
        });
        int browns = count(new ItemFilter() {
            public boolean matches(ItemStack s) {
                return s.getItem() == brown;
            }
        });
        int cocoa = count(new ItemFilter() {
            public boolean matches(ItemStack s) {
                return s.getItem() == Items.dye && s.getItemDamage() == 3;
            }
        });
        // Cogumelos = pares vermelho + marrom (cada par faz 1 sopa)
        return new int[]{soups, bowls, Math.min(reds, browns), cocoa};
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.mushroom_stew);
    }
}
