package com.fnc.client.util;

import com.fnc.client.FNCMod;
import com.fnc.client.compat.Compat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Descobre quais jogadores perto de voce tambem usam o FNC Client.
 * A cada 60 s manda ao servidor do FNC o seu nick e os nicks dos jogadores
 * carregados no mundo; o servidor responde quais deles estao com o FNC aberto.
 * Usamos o nick (e nao o UUID) porque servidores piratas como o Mush trocam o UUID.
 * Nenhum outro dado e enviado. Sem servidor configurado, so voce aparece com o icone.
 */
public final class UserTracker {
    private static final long INTERVAL_MS = 45000L;
    private static volatile Set<String> fncUsers = Collections.emptySet();
    private static Thread thread;

    private UserTracker() {
    }

    public static boolean isFncUser(EntityPlayer p) {
        if (p == null) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (p == mc.thePlayer) return true;
        String name = Compat.playerName(p);
        return name != null && fncUsers.contains(name.toLowerCase());
    }

    /** Mesmo teste, pelo nick (usado na lista do TAB). */
    public static boolean isFncName(String name) {
        if (name == null) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getSession() != null && name.equalsIgnoreCase(mc.getSession().getUsername())) return true;
        return fncUsers.contains(name.toLowerCase());
    }

    private static boolean validName(String n) {
        return n != null && n.matches("[A-Za-z0-9_]{2,16}");
    }

    public static synchronized void start() {
        if (thread != null) return;
        final String api = FNCMod.API_URL == null ? "" : FNCMod.API_URL.trim();
        if (api.isEmpty() || !api.startsWith("https://")) {
            System.out.println("[FNC] Servidor de icones nao configurado: so o seu proprio icone aparece.");
            return;
        }
        thread = new Thread(new Runnable() {
            public void run() {
                loop(api);
            }
        }, "FNC-UserTracker");
        thread.setDaemon(true);
        thread.start();
    }

    private static void loop(String api) {
        boolean wasInWorld = false;
        long last = 0;
        while (true) {
            try {
                Minecraft mc = Minecraft.getMinecraft();
                boolean inWorld = mc.thePlayer != null && mc.theWorld != null;
                long now = System.currentTimeMillis();
                // Avisa logo que entra num mundo/servidor e depois a cada 45 s
                if (inWorld && (!wasInWorld || now - last >= INTERVAL_MS)) {
                    if (!wasInWorld) Thread.sleep(3000); // espera o TAB carregar
                    ping(api);
                    last = System.currentTimeMillis();
                }
                wasInWorld = inWorld;
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) {
                // Sem internet ou servidor fora do ar: tenta de novo no proximo ciclo
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static void ping(String api) throws Exception {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        JsonObject body = new JsonObject();
        String self = mc.getSession() != null ? mc.getSession().getUsername() : null;
        if (!validName(self)) return;
        body.addProperty("name", self.toLowerCase());
        JsonArray check = new JsonArray();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        int n = 0;
        // copia para evitar ConcurrentModification (a lista e do thread do jogo)
        Object[] players = mc.theWorld.playerEntities.toArray();
        for (Object o : players) {
            if (!(o instanceof EntityPlayer) || n >= 200) continue;
            EntityPlayer ep = (EntityPlayer) o;
            UUID id = ep.getUniqueID();
            if (id != null && id.version() == 2) continue; // NPCs (Citizens) usam UUID v2
            String nm = Compat.playerName(ep);
            if (!validName(nm) || !seen.add(nm.toLowerCase())) continue;
            check.add(new com.google.gson.JsonPrimitive(nm.toLowerCase()));
            n++;
        }
        // tambem todos os nicks do TAB (jogadores longe de voce)
        for (String nm : Compat.tabNames()) {
            if (n >= 200) break;
            if (!validName(nm) || !seen.add(nm.toLowerCase())) continue;
            check.add(new com.google.gson.JsonPrimitive(nm.toLowerCase()));
            n++;
        }
        body.add("check", check);

        HttpURLConnection con = (HttpURLConnection) new URL(api.replaceAll("/+$", "") + "/ping").openConnection();
        con.setConnectTimeout(5000);
        con.setReadTimeout(5000);
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        con.setRequestProperty("Content-Type", "application/json");
        con.setRequestProperty("User-Agent", "FNC-Client/" + FNCMod.VERSION);
        byte[] data = body.toString().getBytes("UTF-8");
        OutputStream out = con.getOutputStream();
        try {
            out.write(data);
        } finally {
            out.close();
        }
        if (con.getResponseCode() != 200) return;
        InputStream in = con.getInputStream();
        try {
            JsonElement el = new JsonParser().parse(new InputStreamReader(in, "UTF-8"));
            if (!el.isJsonObject() || !el.getAsJsonObject().has("users")) return;
            Set<String> set = new HashSet<String>();
            for (JsonElement u : el.getAsJsonObject().getAsJsonArray("users")) set.add(u.getAsString().toLowerCase());
            fncUsers = set;
        } finally {
            in.close();
        }
    }
}
