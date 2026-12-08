package com.fnc.client.module.impl;

import com.fnc.client.module.Category;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** BedWars: conta ferro, ouro, diamante, esmeralda e la no inventario (Mush, KaizenMC, etc). */
public class BedwarsResources extends ItemCounterHud {
    private ItemStack[] icons;
    private static final String[] LABELS = {"Ferro", "Ouro", "Diamante", "Esmeralda", "La"};

    public BedwarsResources() {
        super("bw_resources", "Recursos BedWars", "Conta ferro/ouro/diamante/esmeralda/la", Category.BEDWARS, true, 150);
    }

    @Override
    protected ItemStack[] icons() {
        if (icons == null) {
            icons = new ItemStack[]{new ItemStack(Items.iron_ingot), new ItemStack(Items.gold_ingot),
                    new ItemStack(Items.diamond), new ItemStack(Items.emerald), new ItemStack(Blocks.wool)};
        }
        return icons;
    }

    @Override
    protected String[] labels() {
        return LABELS;
    }

    @Override
    protected int[] counts() {
        final Item wool = Item.getItemFromBlock(Blocks.wool);
        return new int[]{
                count(new ItemFilter() {
                    public boolean matches(ItemStack s) {
                        return s.getItem() == Items.iron_ingot;
                    }
                }),
                count(new ItemFilter() {
                    public boolean matches(ItemStack s) {
                        return s.getItem() == Items.gold_ingot;
                    }
                }),
                count(new ItemFilter() {
                    public boolean matches(ItemStack s) {
                        return s.getItem() == Items.diamond;
                    }
                }),
                count(new ItemFilter() {
                    public boolean matches(ItemStack s) {
                        return s.getItem() == Items.emerald;
                    }
                }),
                count(new ItemFilter() {
                    public boolean matches(ItemStack s) {
                        return s.getItem() == wool;
                    }
                })
        };
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.iron_ingot);
    }
}
