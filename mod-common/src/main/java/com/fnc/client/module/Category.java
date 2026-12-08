package com.fnc.client.module;

public enum Category {
    PVP("PvP"),
    HUD("HUD"),
    BEDWARS("BedWars"),
    HG("HG"),
    VISUAL("Visual / FPS");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
