package com.fnc.client.module;

import net.minecraft.client.Minecraft;

public abstract class Module {
    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    private final boolean defaultEnabled;
    private boolean enabled;

    protected Module(String id, String name, String description, Category category, boolean defaultEnabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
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
