package com.fnc.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Configuracao salva em config/fnc-client.json */
public class FNCConfig {

    public static class ModuleData {
        public boolean enabled;
        public int x = -1;
        public int y = -1;
        public float scale = 1.0f;
        public Map<String, String> settings = new HashMap<String, String>();
    }

    public static class Data {
        public Map<String, ModuleData> modules = new HashMap<String, ModuleData>();
        public float zoomFactor = 4.0f;
        public boolean zoomSmoothCamera = true;
        public float originalGamma = -1f;
        public String autoGGMessage = "gg";
        public List<String> autoGGTriggers = new ArrayList<String>();
        public int backgroundFpsLimit = 30;
        public Map<String, String> extra = new HashMap<String, String>();
    }

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final File file;
    public Data data = new Data();

    public FNCConfig(File file) {
        this.file = file;
    }

    public void load() {
        if (file.exists()) {
            Reader r = null;
            try {
                r = new InputStreamReader(new FileInputStream(file), UTF8);
                Data loaded = gson.fromJson(r, Data.class);
                if (loaded != null) data = loaded;
            } catch (Exception e) {
                System.err.println("[FNC] Config corrompida, usando padrao: " + e);
                data = new Data();
            } finally {
                closeQuietly(r);
            }
        }
        // Gson pode deixar campos nulos se o JSON estiver incompleto
        if (data.modules == null) data.modules = new HashMap<String, ModuleData>();
        if (data.extra == null) data.extra = new HashMap<String, String>();
        if (data.autoGGTriggers == null) data.autoGGTriggers = new ArrayList<String>();
        if (data.autoGGMessage == null || data.autoGGMessage.trim().isEmpty()) data.autoGGMessage = "gg";
        if (data.zoomFactor < 1.5f || data.zoomFactor > 10f) data.zoomFactor = 4.0f;
        if (data.backgroundFpsLimit < 5) data.backgroundFpsLimit = 30;
        if (data.autoGGTriggers.isEmpty()) {
            // Mensagens comuns de fim de partida (edite no arquivo se o servidor usar outra frase)
            data.autoGGTriggers.add("venceu a partida");
            data.autoGGTriggers.add("vencedor:");
            data.autoGGTriggers.add("voce venceu");
            data.autoGGTriggers.add("você venceu");
            data.autoGGTriggers.add("vitoria!");
            data.autoGGTriggers.add("vitória!");
            data.autoGGTriggers.add("ganhou a partida");
            data.autoGGTriggers.add("winner:");
        }
    }

    public ModuleData module(String id) {
        ModuleData d = data.modules.get(id);
        if (d == null) {
            d = new ModuleData();
            data.modules.put(id, d);
        }
        return d;
    }

    public boolean hasModule(String id) {
        return data.modules.containsKey(id);
    }

    public synchronized void save() {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        File tmp = new File(file.getPath() + ".tmp");
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(tmp), UTF8);
            gson.toJson(data, w);
            w.flush();
            w.close();
            w = null;
            if (file.exists() && !file.delete()) {
                System.err.println("[FNC] Nao consegui substituir a config");
            }
            if (!tmp.renameTo(file)) {
                System.err.println("[FNC] Falha ao salvar config");
            }
        } catch (Exception e) {
            System.err.println("[FNC] Erro ao salvar config: " + e);
        } finally {
            closeQuietly(w);
        }
    }

    private static void closeQuietly(java.io.Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (Exception ignored) {
        }
    }
}
