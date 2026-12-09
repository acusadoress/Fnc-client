package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.FNCMod;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import com.fnc.client.setting.SliderSetting;
import com.fnc.client.setting.TextSetting;
import net.minecraft.util.EnumChatFormatting;

import java.util.Locale;

/**
 * Manda "gg" no chat quando a partida termina.
 * As frases que disparam ficam em config/fnc-client.json (autoGGTriggers),
 * assim da para ajustar para o Mush, KaizenMC ou qualquer servidor.
 */
public class AutoGG extends Module {
    private int delay = -1;
    private long lastSent;

    private final TextSetting message;
    private final SliderSetting delaySec;

    public AutoGG() {
        super("autogg", "Auto GG", "Manda gg no fim da partida", Category.BEDWARS, false);
        message = add(new TextSetting("msg", "Mensagem", "gg", 64));
        delaySec = add(new SliderSetting("delay", "Atraso", 1.5, 0, 5, 0.5, "s"));
    }

    public void onChat(String raw) {
        if (!isEnabled() || raw == null) return;
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(raw);
        if (text == null) return;
        String lower = text.toLowerCase(Locale.ROOT).trim();
        for (String trigger : FNCMod.config.data.autoGGTriggers) {
            if (trigger == null || trigger.trim().isEmpty()) continue;
            String t = trigger.toLowerCase(Locale.ROOT);
            int idx = lower.indexOf(t);
            if (idx < 0) continue;
            // Ignora mensagens de jogadores ("Nick: venceu a partida kkk")
            int colon = lower.indexOf(": ");
            if (colon >= 0 && colon < idx && !t.contains(":")) continue;
            if (System.currentTimeMillis() - lastSent < 15000L) return;
            delay = Math.max(1, (int) Math.round(delaySec.get() * 20));
            return;
        }
    }

    @Override
    public void onTick() {
        if (delay < 0) return;
        if (--delay <= 0) {
            delay = -1;
            if (mc.thePlayer != null) {
                lastSent = System.currentTimeMillis();
                String m = message.get().trim();
                mc.thePlayer.sendChatMessage(m.isEmpty() ? "gg" : m);
            }
        }
    }

    @Override
    protected void onDisable() {
        delay = -1;
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.writable_book);
    }
}
