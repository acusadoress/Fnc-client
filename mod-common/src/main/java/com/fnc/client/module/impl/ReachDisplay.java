package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.TextHudModule;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.Locale;

/** Mostra a distancia do ultimo hit (apenas leitura, nao altera o alcance). */
public class ReachDisplay extends TextHudModule {
    private double lastReach = -1;
    private long lastHit;

    public ReachDisplay() {
        super("reach", "Reach Display", "Distancia do seu ultimo hit", Category.PVP, true, 0, 4);
    }

    /** Chamado quando o jogador clica com o botao esquerdo. */
    public void onLeftClick() {
        if (!isEnabled() || mc.thePlayer == null) return;
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.hitVec != null) {
            Vec3 eyes = Compat.eyes(mc.thePlayer, 1.0f);
            lastReach = eyes.distanceTo(mop.hitVec);
            lastHit = System.currentTimeMillis();
        }
    }

    @Override
    protected String[] lines(boolean preview) {
        boolean recent = lastReach >= 0 && System.currentTimeMillis() - lastHit < 3000L;
        String v = recent ? String.format(Locale.ROOT, "%.2f", lastReach) : (preview ? "2.95" : "--");
        return new String[]{"Alcance: " + v};
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.diamond_sword);
    }
}
