package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.module.Category;
import com.fnc.client.module.TextHudModule;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;

/** Lista de efeitos de pocao ativos com tempo restante. */
public class PotionStatus extends TextHudModule {
    private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

    public PotionStatus() {
        super("potions", "Potion Status", "Efeitos ativos e tempo", Category.HUD, true, 1, 12);
    }

    @Override
    protected String[] lines(boolean preview) {
        List<String> out = new ArrayList<String>();
        if (mc.thePlayer != null) {
            for (Object o : mc.thePlayer.getActivePotionEffects()) {
                PotionEffect e = (PotionEffect) o;
                int id = e.getPotionID();
                if (id < 0 || id >= Potion.potionTypes.length) continue;
                Potion p = Potion.potionTypes[id];
                if (p == null) continue;
                int amp = e.getAmplifier();
                String lvl = amp >= 0 && amp < ROMAN.length ? ROMAN[amp] : " " + (amp + 1);
                out.add(I18n.format(p.getName()) + lvl + " " + Potion.getDurationString(e));
            }
        }
        if (out.isEmpty()) {
            if (preview) out.add("Velocidade II 1:30");
            else return new String[0];
        }
        return out.toArray(new String[out.size()]);
    }

    @Override
    public int getWidth(boolean preview) {
        return lines(preview).length == 0 ? 0 : super.getWidth(preview);
    }

    @Override
    public int getHeight(boolean preview) {
        return lines(preview).length == 0 ? 0 : super.getHeight(preview);
    }

    @Override
    public void render(boolean preview) {
        if (lines(preview).length == 0) return;
        super.render(preview);
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.potionitem);
    }
}
