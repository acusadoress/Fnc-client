package com.fnc.client.module.impl;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import com.fnc.client.module.Category;
import com.fnc.client.module.Module;
import net.minecraft.client.settings.KeyBinding;

/** Toggle Sneak: aperte Shift uma vez para ficar agachado. */
public class ToggleSneak extends Module {
    private boolean toggled;

    public ToggleSneak() {
        super("togglesneak", "Toggle Sneak", "Aperte Shift uma vez para agachar", Category.PVP, false);
    }

    public boolean isToggled() {
        return toggled;
    }

    public void apply() {
        if (!isEnabled() || mc.thePlayer == null) return;
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        while (sneak.isPressed()) {
            toggled = !toggled;
            if (!toggled) ToggleSprint.release(sneak);
        }
        if (toggled && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(sneak.getKeyCode(), true);
        }
    }

    @Override
    protected void onDisable() {
        if (toggled) {
            toggled = false;
            ToggleSprint.release(mc.gameSettings.keyBindSneak);
        }
    }

    @Override
    protected ItemStack createIcon() {
        return new ItemStack(Items.leather_boots);
    }
}
