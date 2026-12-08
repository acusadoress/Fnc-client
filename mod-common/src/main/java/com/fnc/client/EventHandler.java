package com.fnc.client;

import com.fnc.client.gui.HudRenderer;
import com.fnc.client.gui.MenuScreen;
import com.fnc.client.module.Module;
import com.fnc.client.module.ModuleManager;
import com.fnc.client.module.impl.InfoHuds;
import com.fnc.client.util.FpsCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class EventHandler {
    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean startupApplied;

    // ---------------- Ticks ----------------

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        ModuleManager mm = FNCMod.modules;
        if (mm == null) return;

        // Toggle sprint/sneak nas duas fases para nao "piscar" a corrida
        ModuleManager.toggleSprint.apply();
        ModuleManager.toggleSneak.apply();

        if (e.phase != TickEvent.Phase.END) return;

        if (!startupApplied && mc.gameSettings != null) {
            startupApplied = true;
            mm.applyStartupState();
        }

        for (Module m : mm.all()) {
            try {
                m.onTickAlways();
                if (m.isEnabled()) m.onTick();
            } catch (Throwable t) {
                // Um modulo com erro nunca deve derrubar o jogo
                System.err.println("[FNC] Erro no modulo " + m.id + ": " + t);
            }
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (FNCMod.modules == null) return;
        if (e.phase == TickEvent.Phase.START) {
            ModuleManager.noHurtCam.preRender();
            ModuleManager.perspective.preRender();
        } else {
            ModuleManager.perspective.postRender(e.renderTickTime);
            ModuleManager.noHurtCam.postRender();
            FpsCounter.onFrame();
        }
    }

    // ---------------- Entrada ----------------

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (FNCMod.keyMenu != null && FNCMod.keyMenu.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new MenuScreen());
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (FNCMod.modules == null) return;
        if (e.dwheel != 0 && ModuleManager.zoom.onScroll(e.dwheel)) {
            e.setCanceled(true); // nao trocar o slot da hotbar enquanto ajusta o zoom
            return;
        }
        if (e.buttonstate) {
            if (e.button == 0) {
                InfoHuds.LEFT.click();
                ModuleManager.reach.onLeftClick();
            } else if (e.button == 1) {
                InfoHuds.RIGHT.click();
            }
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (FNCMod.modules == null || e.entityPlayer != mc.thePlayer) return;
        ModuleManager.combo.onAttack(e.target);
    }

    // ---------------- Renderizacao ----------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onFov(FOVUpdateEvent e) {
        if (FNCMod.modules == null) return;
        if (ModuleManager.zoom.isZooming()) {
            e.newfov = ModuleManager.zoom.getFovMultiplier();
        }
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (FNCMod.modules == null || e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.gameSettings.showDebugInfo) return; // F3 aberto
        HudRenderer.renderAll(false);
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (FNCMod.modules == null) return;
        if (e.type == RenderGameOverlayEvent.ElementType.HELMET && ModuleManager.noPumpkin.isEnabled() && mc.thePlayer != null) {
            ItemStack helmet = mc.thePlayer.inventory.armorInventory[3];
            if (helmet != null && helmet.getItem() == Item.getItemFromBlock(Blocks.pumpkin)) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onBlockOverlay(RenderBlockOverlayEvent e) {
        if (FNCMod.modules == null) return;
        if (e.overlayType == RenderBlockOverlayEvent.OverlayType.FIRE && ModuleManager.noFire.isEnabled()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (FNCMod.modules == null) return;
        try {
            ModuleManager.tntTimer.onRenderWorld(e.partialTicks);
        } catch (Throwable t) {
            System.err.println("[FNC] Erro no timer de TNT: " + t);
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (FNCMod.modules == null || e.message == null) return;
        ModuleManager.autoGG.onChat(e.message.getUnformattedText());
    }
}
