package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Remove o tremor da camera ao levar dano.
 * Funciona sem mixin: durante o frame zeramos hurtTime do jogador (a camera usa esse valor)
 * e restauramos no fim do frame, entao a logica do jogo (ticks) nao e afetada.
 */
public class NoHurtCam extends Module {
    private EntityPlayer patched;
    private int savedHurtTime;

    public NoHurtCam() {
        super("nohurtcam", "No Hurt Cam", "Tira o tremor da tela ao tomar hit", Category.PVP, true);
    }

    public void preRender() {
        if (!isEnabled() || mc.thePlayer == null) return;
        patched = mc.thePlayer;
        savedHurtTime = patched.hurtTime;
        patched.hurtTime = 0;
    }

    public void postRender() {
        if (patched != null) {
            // So restaura se ninguem mudou o valor durante o frame
            if (patched.hurtTime == 0) patched.hurtTime = savedHurtTime;
            patched = null;
        }
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.iron_sword);
    }
}
