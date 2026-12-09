package com.fnc.client;

import com.fnc.client.compat.Compat;
import com.fnc.client.config.FNCConfig;
import com.fnc.client.module.ModuleManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import java.io.File;

/**
 * FNC Client - mod principal.
 * Este arquivo e compartilhado entre 1.8.9 e 1.7.10. Na 1.7.10 o Gradle troca
 * automaticamente "net.minecraftforge.fml." por "cpw.mods.fml." nos imports.
 */
@Mod(modid = FNCMod.MODID, name = FNCMod.NAME, version = FNCMod.VERSION, acceptableRemoteVersions = "*")
public class FNCMod {
    public static final String MODID = "fncclient";
    public static final String NAME = "FNC Client";
    public static final String VERSION = "1.0.0";

    /**
     * Endereco do servidor que mostra o icone FNC no nome de quem usa o client.
     * Depois de publicar o servidor (pasta "server" + README), cole aqui o link, ex:
     * "https://fnc-users.SEU-NOME.workers.dev"
     */
    public static final String API_URL = "https://fnc-users.um71conta.workers.dev";

    public static final String KEY_CATEGORY = "FNC Client";
    public static KeyBinding keyMenu;
    public static KeyBinding keyPerspective;
    public static KeyBinding keyZoom;

    public static FNCConfig config;
    public static ModuleManager modules;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        File cfgFile = new File(event.getModConfigurationDirectory(), "fnc-client.json");
        config = new FNCConfig(cfgFile);
        config.load();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        keyMenu = new KeyBinding("Abrir menu FNC", Keyboard.KEY_RSHIFT, KEY_CATEGORY);
        keyPerspective = new KeyBinding("Perspective (segurar)", Keyboard.KEY_LMENU, KEY_CATEGORY);
        keyZoom = new KeyBinding("Zoom (segurar)", Keyboard.KEY_C, KEY_CATEGORY);
        ClientRegistry.registerKeyBinding(keyMenu);
        ClientRegistry.registerKeyBinding(keyPerspective);
        ClientRegistry.registerKeyBinding(keyZoom);

        modules = new ModuleManager();
        modules.loadFromConfig(config);

        Compat.registerEvents(new EventHandler());
        Compat.registerVersionEvents();
        com.fnc.client.util.UserTracker.start();

        try {
            Display.setTitle("FNC Client " + Compat.MC_VERSION);
        } catch (Throwable ignored) {
            // Titulo da janela e apenas cosmetico
        }
    }
}
