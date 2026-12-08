package com.fnc.client.util;

/** Contador de FPS proprio (igual nas duas versoes, nao depende de campos privados do jogo). */
public final class FpsCounter {
    private static int frames;
    private static int fps;
    private static long lastSecond = System.currentTimeMillis();

    private FpsCounter() {
    }

    public static void onFrame() {
        frames++;
        long now = System.currentTimeMillis();
        if (now - lastSecond >= 1000L) {
            fps = (int) (frames * 1000L / (now - lastSecond));
            frames = 0;
            lastSecond = now;
        }
    }

    public static int get() {
        return fps;
    }
}
