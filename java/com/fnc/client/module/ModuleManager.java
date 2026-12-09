package com.fnc.client.module;

import com.fnc.client.config.FNCConfig;
import com.fnc.client.module.impl.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    // Referencias diretas para os modulos usados nos eventos
    public static NoHurtCam noHurtCam;
    public static Perspective perspective;
    public static Zoom zoom;
    public static ToggleSprint toggleSprint;
    public static ToggleSneak toggleSneak;
    public static ReachDisplay reach;
    public static ComboCounter combo;
    public static TntTimer tntTimer;
    public static AutoGG autoGG;
    public static VisualModules.Fullbright fullbright;
    public static VisualModules.NoFireOverlay noFire;
    public static VisualModules.NoPumpkin noPumpkin;
    public static ExtraModules.Crosshair crosshair;
    public static ExtraModules.Scoreboard scoreboard;
    public static ExtraModules.TimeChanger timeChanger;
    public static ExtraModules.WeatherChanger weather;
    public static ExtraModules.ChunkBorders chunkBorders;
    public static ExtraModules.MainMenu mainMenu;
    public static ExtraModules.PauseMenu pauseMenu;
    public static RenderModules.OldAnimations oldAnimations;
    public static RenderModules.MotionBlur motionBlur;
    public static RenderModules.AspectRatio aspectRatio;
    public static RenderModules.FncIcon fncIcon;
    public static QolModules.DynamicFov dynamicFov;
    public static QolModules.BlockOverlay blockOverlay;
    public static QolModules.EntityCulling entityCulling;

    /** No celular estes comecam desligados (precisam de teclado/mouse ou pesam no GPU do celular). */
    private static final java.util.Set<String> MOBILE_OFF = new java.util.HashSet<String>(java.util.Arrays.asList(
            "keystrokes", "togglesneak", "motion_blur", "aspect_ratio", "chunk_borders", "bgfps"));

    private final List<Module> all = new ArrayList<Module>();
    private final List<HudModule> huds = new ArrayList<HudModule>();
    private FNCConfig config;

    public ModuleManager() {
        add(noHurtCam = new NoHurtCam());
        add(perspective = new Perspective());
        add(zoom = new Zoom());
        add(toggleSprint = new ToggleSprint());
        add(toggleSneak = new ToggleSneak());
        add(reach = new ReachDisplay());
        add(combo = new ComboCounter());
        add(crosshair = new ExtraModules.Crosshair());
        add(oldAnimations = new RenderModules.OldAnimations());

        add(new InfoHuds.Fps());
        add(new InfoHuds.Cps());
        add(new InfoHuds.Ping());
        add(new InfoHuds.Coords());
        add(new Keystrokes());
        add(new ArmorStatus());
        add(new PotionStatus());
        add(new ExtraModules.Clock());
        add(new ExtraModules.SessionTime());
        add(new ExtraModules.Memory());
        add(new ExtraModules.DayCounter());

        add(new BedwarsResources());
        add(tntTimer = new TntTimer());
        add(autoGG = new AutoGG());
        add(new ExtraModules.TextHotkeys());

        add(new SoupCounter());
        add(new ExtraModules.Saturation());

        add(fullbright = new VisualModules.Fullbright());
        add(noFire = new VisualModules.NoFireOverlay());
        add(noPumpkin = new VisualModules.NoPumpkin());
        add(new VisualModules.BackgroundFps());
        add(timeChanger = new ExtraModules.TimeChanger());
        add(weather = new ExtraModules.WeatherChanger());
        add(new ExtraModules.Hitbox());
        add(chunkBorders = new ExtraModules.ChunkBorders());
        add(motionBlur = new RenderModules.MotionBlur());
        add(dynamicFov = new QolModules.DynamicFov());
        add(blockOverlay = new QolModules.BlockOverlay());
        add(new QolModules.PotatoMode());
        add(entityCulling = new QolModules.EntityCulling());
        add(aspectRatio = new RenderModules.AspectRatio());

        add(mainMenu = new ExtraModules.MainMenu());
        add(pauseMenu = new ExtraModules.PauseMenu());
        add(scoreboard = new ExtraModules.Scoreboard());
        add(fncIcon = new RenderModules.FncIcon());
    }

    private void add(Module m) {
        all.add(m);
        if (m instanceof HudModule) huds.add((HudModule) m);
    }

    public List<Module> all() {
        return Collections.unmodifiableList(all);
    }

    public List<HudModule> huds() {
        return Collections.unmodifiableList(huds);
    }

    public List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<Module>();
        for (Module m : all) if (m.category == c) out.add(m);
        return out;
    }

    public void loadFromConfig(FNCConfig cfg) {
        this.config = cfg;
        for (Module m : all) {
            boolean known = cfg.hasModule(m.id);
            FNCConfig.ModuleData d = cfg.module(m.id);
            if (!known) d.enabled = m.isDefaultEnabled() && !(com.fnc.client.util.Platform.isMobile() && MOBILE_OFF.contains(m.id));
            m.setEnabledSilently(d.enabled);
            if (d.settings == null) d.settings = new java.util.HashMap<String, String>();
            for (com.fnc.client.setting.Setting st : m.getSettings()) {
                String v = d.settings.get(st.id);
                if (v != null) st.load(v);
            }
            if (m instanceof HudModule) {
                HudModule h = (HudModule) m;
                h.x = d.x;
                h.y = d.y;
                h.scale = (d.scale >= 0.5f && d.scale <= 3f) ? d.scale : 1f;
            }
        }
        cfg.save();
    }

    /** Aplica efeitos colaterais de modulos ligados ao iniciar (chamado no primeiro tick com mundo). */
    public void applyStartupState() {
        if (fullbright.isEnabled()) fullbright.onTick();
        else VisualModules.Fullbright.restore();
        for (Module m : all) {
            if (m instanceof ExtraModules.Hitbox && m.isEnabled()) com.fnc.client.compat.Compat.setHitboxes(true);
        }
    }

    public void save() {
        if (config == null) return;
        for (Module m : all) {
            FNCConfig.ModuleData d = config.module(m.id);
            d.enabled = m.isEnabled();
            if (d.settings == null) d.settings = new java.util.HashMap<String, String>();
            for (com.fnc.client.setting.Setting st : m.getSettings()) d.settings.put(st.id, st.save());
            if (m instanceof HudModule) {
                HudModule h = (HudModule) m;
                d.x = h.x;
                d.y = h.y;
                d.scale = h.scale;
            }
        }
        config.save();
    }
}
