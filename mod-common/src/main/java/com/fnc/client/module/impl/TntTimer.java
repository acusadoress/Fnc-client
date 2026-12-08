package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;

import java.util.Locale;

/** BedWars: mostra o tempo ate a TNT explodir em cima dela. */
public class TntTimer extends Module {
    private static final double MAX_DIST_SQ = 48 * 48;

    public TntTimer() {
        super("tnt_timer", "Timer de TNT", "Contagem em cima da TNT acesa", Category.BEDWARS, true);
    }

    public void onRenderWorld(float pt) {
        if (!isEnabled() || mc.theWorld == null) return;
        Entity view = Compat.viewEntity();
        if (view == null) return;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        for (Object o : mc.theWorld.loadedEntityList) {
            if (!(o instanceof EntityTNTPrimed)) continue;
            EntityTNTPrimed tnt = (EntityTNTPrimed) o;
            if (tnt.isDead) continue;
            double x = tnt.lastTickPosX + (tnt.posX - tnt.lastTickPosX) * pt - cx;
            double y = tnt.lastTickPosY + (tnt.posY - tnt.lastTickPosY) * pt - cy;
            double z = tnt.lastTickPosZ + (tnt.posZ - tnt.lastTickPosZ) * pt - cz;
            if (x * x + y * y + z * z > MAX_DIST_SQ) continue;
            double seconds = Math.max(0, (tnt.fuse - pt) / 20.0);
            int color = seconds > 2.5 ? 0x55FF55 : seconds > 1.0 ? 0xFFFF55 : 0xFF5555;
            Compat.drawWorldText(String.format(Locale.ROOT, "%.1fs", seconds), x, y + tnt.height + 0.6, z, color | 0xFF000000);
        }
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Blocks.tnt);
    }
}
