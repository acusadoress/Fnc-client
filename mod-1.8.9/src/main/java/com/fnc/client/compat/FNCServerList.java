package com.fnc.client.compat;

import com.fnc.client.gui.FNCMultiplayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.Tessellator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lista de servidores sem o fundo de terra e com filtro da pesquisa. (1.8.9) */
public class FNCServerList extends ServerSelectionList {
    public FNCServerList(GuiMultiplayer owner, Minecraft mc, int width, int height, int top, int bottom, int slotHeight) {
        super(owner, mc, width, height, top, bottom, slotHeight);
    }

    /** Indices reais dos itens que passam no filtro. */
    private List<Integer> visible() {
        int total = super.getSize();
        List<Integer> out = new ArrayList<Integer>(total);
        String q = FNCMultiplayer.filter.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < total; i++) {
            if (q.isEmpty()) {
                out.add(i);
                continue;
            }
            GuiListExtended.IGuiListEntry e = super.getListEntry(i);
            if (e instanceof ServerListEntryNormal) {
                ServerData d = ((ServerListEntryNormal) e).getServerData();
                String all = (d.serverName + " " + d.serverIP).toLowerCase(Locale.ROOT);
                if (all.contains(q)) out.add(i);
            }
        }
        return out;
    }

    @Override
    protected int getSize() {
        return visible().size();
    }

    @Override
    public GuiListExtended.IGuiListEntry getListEntry(int index) {
        List<Integer> v = visible();
        if (index < 0 || index >= v.size()) return super.getListEntry(Math.max(0, Math.min(index, super.getSize() - 1)));
        return super.getListEntry(v.get(index));
    }

    /** Sem fundo de terra: o painel escuro e desenhado pela tela. */
    @Override
    protected void drawContainerBackground(Tessellator tessellator) {
    }

    /** Sem as faixas de terra em cima e embaixo da lista. */
    @Override
    protected void overlayBackground(int startY, int endY, int startAlpha, int endAlpha) {
    }
}
