package com.fnc.client.module;

public enum Category {
    PVP("PvP"),
    HUD("HUD"),
    BEDWARS("BedWars"),
    HG("HG"),
    VISUAL("Visual"),
    PERFORMANCE("FNC Desempenho"),
    INTERFACE("Interface");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
