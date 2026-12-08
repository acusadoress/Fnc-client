package com.fnc.client.module;

import com.fnc.client.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    private final boolean defaultEnabled;
    private boolean enabled;
    private final List<Setting> settings = new ArrayList<Setting>();
    private ItemStack icon;
    private boolean iconCreated;

    protected Module(String id, String name, String description, Category category, boolean defaultEnabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
    }

    /** Registra uma opcao (chamar no construtor do mod). */
    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public Setting getSetting(String sid) {
        for (Setting s : settings) if (s.id.equals(sid)) return s;
        return null;
    }

    /** Icone do card no menu de mods (um item do Minecraft). */
    protected ItemStack createIcon() {
        return null;
    }

    public ItemStack getIcon() {
        if (!iconCreated) {
            iconCreated = true;
            try {
                icon = createIcon();
            } catch (Throwable t) {
                icon = null;
            }
        }
        return icon;
    }

    /** Chamado quando uma opcao muda na tela de opcoes. */
    public void onSettingChanged(Setting s) {
    }

    public boolean isDefaultEnabled() {
        return defaultEnabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (value) onEnable();
        else onDisable();
    }

    /** Usado so no carregamento da config (sem disparar onEnable antes do jogo estar pronto). */
    void setEnabledSilently(boolean value) {
        enabled = value;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    /** Chamado no fim de cada tick do cliente (20x por segundo), apenas se habilitado. */
    public void onTick() {
    }

    /** Chamado sempre, mesmo desabilitado (para limpar estado). */
    public void onTickAlways() {
    }
}
