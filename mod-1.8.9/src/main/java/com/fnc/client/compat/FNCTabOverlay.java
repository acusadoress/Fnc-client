package com.fnc.client.compat;

import com.fnc.client.module.ModuleManager;
import com.fnc.client.util.UserTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;

/** Lista do TAB com o icone FNC antes do nick de quem usa o client. (1.8.9) */
public class FNCTabOverlay extends GuiPlayerTabOverlay {
    private static final String GAP = "    "; // 4 espacos = 16 px para o icone

    public FNCTabOverlay(Minecraft mc, GuiIngame gui) {
        super(mc, gui);
    }

    private static boolean showIcon(NetworkPlayerInfo info) {
        return ModuleManager.fncIcon != null && ModuleManager.fncIcon.isEnabled()
                && info != null && info.getGameProfile() != null
                && UserTracker.isFncName(info.getGameProfile().getName());
    }

    @Override
    public String getPlayerName(NetworkPlayerInfo info) {
        String name = super.getPlayerName(info);
        return showIcon(info) ? GAP + name : name;
    }

    @Override
    protected void drawPing(int width, int x, int y, NetworkPlayerInfo info) {
        super.drawPing(width, x, y, info);
        if (!showIcon(info)) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean heads = mc.isIntegratedServerRunning()
                || (mc.getNetHandler() != null && mc.getNetHandler().getNetworkManager().getIsencrypted());
        int ix = x + (heads ? 9 : 0) + 1;
        Compat.drawTexture(Compat.FNC_TAG, ix, y + 1, 14, 7, 1f);
    }
}
