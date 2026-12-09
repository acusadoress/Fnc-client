package com.fnc.client.module.impl;

import com.fnc.client.compat.Compat;
import com.fnc.client.module.Category;
import com.fnc.client.module.TextHudModule;
import com.fnc.client.util.ClickCounter;
import com.fnc.client.util.FpsCounter;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** HUDs simples de informacao: FPS, CPS, Ping, Coordenadas. */
public final class InfoHuds {
    private InfoHuds() {
    }

    public static final ClickCounter LEFT = new ClickCounter();
    public static final ClickCounter RIGHT = new ClickCounter();

    public static class Fps extends TextHudModule {
        public Fps() {
            super("fps", "FPS", "Mostra seu FPS", Category.HUD, true, 0, 0);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.redstone);
        }

        @Override
        protected String[] lines(boolean preview) {
            return new String[]{"FPS: " + FpsCounter.get()};
        }
    }

    public static class Cps extends TextHudModule {
        public Cps() {
            super("cps", "CPS", "Cliques por segundo", Category.HUD, true, 0, 1);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.arrow);
        }

        @Override
        protected String[] lines(boolean preview) {
            return new String[]{"CPS: " + LEFT.getCps() + " | " + RIGHT.getCps()};
        }
    }

    public static class Ping extends TextHudModule {
        public Ping() {
            super("ping", "Ping", "Seu ping no servidor", Category.HUD, true, 0, 2);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Blocks.redstone_torch);
        }

        @Override
        protected String[] lines(boolean preview) {
            int p = Compat.getPing();
            return new String[]{"Ping: " + (p < 0 ? (preview ? "35" : "--") : String.valueOf(p)) + " ms"};
        }
    }

    public static class Coords extends TextHudModule {
        private static final String[] DIRS = {"Sul (+Z)", "Oeste (-X)", "Norte (-Z)", "Leste (+X)"};

        public Coords() {
            super("coords", "Coordenadas", "XYZ e direcao", Category.HUD, false, 0, 3);
        }

        @Override
        protected ItemStack createIcon() {
            return new ItemStack(Items.compass);
        }

        @Override
        protected String[] lines(boolean preview) {
            if (mc.thePlayer == null) return new String[]{"X: 0 Y: 64 Z: 0", "Direcao: Norte (-Z)"};
            int x = MathHelper.floor_double(mc.thePlayer.posX);
            int y = MathHelper.floor_double(mc.thePlayer.posY);
            int z = MathHelper.floor_double(mc.thePlayer.posZ);
            int dir = MathHelper.floor_double(mc.thePlayer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            return new String[]{"X: " + x + " Y: " + y + " Z: " + z, "Direcao: " + DIRS[dir]};
        }
    }
}
