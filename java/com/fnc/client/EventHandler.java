package com.fnc.client;

import com.fnc.client.gui.HudRenderer;
import com.fnc.client.compat.Compat;
import com.fnc.client.gui.FNCMainMenu;
import com.fnc.client.gui.FNCPauseMenu;
import com.fnc.client.gui.HomeScreen;
import com.fnc.client.module.Module;
import com.fnc.client.module.ModuleManager;
import com.fnc.client.module.impl.InfoHuds;
import com.fnc.client.util.FpsCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraft.entity.player.EntityPlayer;
import com.fnc.client.util.UserTracker;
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

        Compat.installIngameGui();
        // Launcher pediu "entrar direto no servidor": conecta quando o menu principal aparecer
        if (mc.theWorld == null && (mc.currentScreen instanceof FNCMainMenu || mc.currentScreen instanceof GuiMainMenu)) {
            Compat.autoConnect(mc.currentScreen);
        }
        Compat.installArmorLayers();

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
            ModuleManager.timeChanger.preRender();
            ModuleManager.weather.preRender();
        } else {
            ModuleManager.weather.postRender();
            ModuleManager.timeChanger.postRender();
            ModuleManager.perspective.postRender(e.renderTickTime);
            ModuleManager.noHurtCam.postRender();
            FpsCounter.onFrame();
        }
    }

    // ---------------- Entrada ----------------

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (FNCMod.keyMenu != null && FNCMod.keyMenu.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new HomeScreen());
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
        if (mc.thePlayer != null) e.newfov = ModuleManager.dynamicFov.compute(mc.thePlayer, e.newfov);
        if (ModuleManager.zoom.isZooming()) {
            e.newfov = ModuleManager.zoom.getFovMultiplier();
        }
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (FNCMod.modules == null || e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.gameSettings.showDebugInfo) return; // F3 aberto
        if (mc.currentScreen instanceof HomeScreen) return; // o editor ja desenha os HUDs
        HudRenderer.renderAll(false);
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (FNCMod.modules == null) return;
        if (e.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS && ModuleManager.crosshair.isEnabled()) {
            e.setCanceled(true);
            // So desenha em 1a pessoa e sem F3, igual a mira normal
            if (mc.gameSettings.thirdPersonView == 0 && !mc.gameSettings.showDebugInfo) {
                int[] size = Compat.scaledSize();
                ModuleManager.crosshair.draw(size[0], size[1]);
            }
            return;
        }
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
            ModuleManager.chunkBorders.onRenderWorld(e.partialTicks);
        } catch (Throwable t) {
            System.err.println("[FNC] Erro ao desenhar no mundo: " + t);
        }
    }

    // ---------- Freelook: a cabeca do boneco nao segue a camera ----------
    @SubscribeEvent
    public void onRenderPlayerPre(RenderPlayerEvent.Pre e) {
        if (FNCMod.modules != null) ModuleManager.perspective.onRenderPlayerPre(e.entityPlayer);
    }

    @SubscribeEvent
    public void onRenderPlayerPost(RenderPlayerEvent.Post e) {
        if (FNCMod.modules != null) ModuleManager.perspective.onRenderPlayerPost(e.entityPlayer);
    }

    // ---------- Block Overlay ----------
    @SubscribeEvent
    public void onBlockHighlight(net.minecraftforge.client.event.DrawBlockHighlightEvent e) {
        if (FNCMod.modules == null || !ModuleManager.blockOverlay.isEnabled()) return;
        try {
            if (Compat.drawBlockOverlay(e.target, e.player, e.partialTicks, ModuleManager.blockOverlay)) e.setCanceled(true);
        } catch (Throwable t) {
            // se der erro, fica o contorno normal
        }
    }

    // ---------- Desempenho: nao desenhar entidades longe ----------
    @SuppressWarnings("rawtypes")
    @SubscribeEvent
    public void onRenderLivingPre(RenderLivingEvent.Pre e) {
        if (FNCMod.modules == null) return;
        if (ModuleManager.entityCulling.shouldHide(e.entity, Compat.viewEntity())) e.setCanceled(true);
    }

    // ---------- Icone FNC no nome ----------
    @SuppressWarnings("rawtypes")
    @SubscribeEvent
    public void onRenderName(RenderLivingEvent.Specials.Post e) {
        if (FNCMod.modules == null || !ModuleManager.fncIcon.isEnabled()) return;
        if (!(e.entity instanceof EntityPlayer) || mc.gameSettings.hideGUI) return;
        EntityPlayer p = (EntityPlayer) e.entity;
        if (p == mc.thePlayer && (!ModuleManager.fncIcon.showSelf.get() || mc.gameSettings.thirdPersonView == 0)) return;
        if (!UserTracker.isFncUser(p)) return;
        try {
            Compat.drawNametagIcon(p, e.x, e.y, e.z);
        } catch (Throwable t) {
            // so visual
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent e) {
        if (FNCMod.modules == null || e.gui == null) return;
        // So troca as telas originais (nao mexe em telas de outros mods)
        if (e.gui.getClass() == GuiMainMenu.class && ModuleManager.mainMenu.isEnabled()) {
            e.gui = new FNCMainMenu();
        } else if (e.gui.getClass() == net.minecraft.client.gui.GuiMultiplayer.class && ModuleManager.mainMenu.isEnabled()) {
            net.minecraft.client.gui.GuiScreen parent = Compat.multiplayerParent((net.minecraft.client.gui.GuiMultiplayer) e.gui);
            e.gui = new com.fnc.client.gui.FNCMultiplayer(parent != null ? parent : new FNCMainMenu());
        } else if (e.gui.getClass() == GuiIngameMenu.class && ModuleManager.pauseMenu.isEnabled()) {
            e.gui = new FNCPauseMenu();
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (FNCMod.modules == null || e.message == null) return;
        ModuleManager.autoGG.onChat(e.message.getUnformattedText());
    }
}
