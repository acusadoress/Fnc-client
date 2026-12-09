package com.fnc.client.util;

import java.io.File;

/** Detecta se o jogo esta rodando no celular (PojavLauncher no Android ou Amethyst/Pojav no iPhone). */
public final class Platform {
    private static Boolean mobile;

    private Platform() {
    }

    public static boolean isMobile() {
        if (mobile == null) mobile = detect();
        return mobile;
    }

    private static boolean detect() {
        try {
            // Variaveis que o PojavLauncher/Amethyst definem
            String[] envs = {"POJAV_NATIVEDIR", "POJAV_RENDERER", "POJAV_ENVIRON", "AMETHYST_RENDERER"};
            for (String e : envs) if (System.getenv(e) != null) return true;
            if (System.getProperty("pojav.path.minecraft") != null) return true;
            String os = System.getProperty("os.name", "").toLowerCase();
            String vendor = System.getProperty("java.vendor", "").toLowerCase();
            if (vendor.contains("android")) return true;
            // Android: existe o processo base do sistema
            if (os.contains("linux") && new File("/system/bin/app_process").exists()) return true;
            // iOS (Amethyst)
            if (os.contains("ios") || os.contains("darwin") && new File("/var/mobile").exists()) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }
}
