package com.mobchat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Guarda as conversas e lembrancas de cada mob (pelo UUID dele) num arquivo JSON. */
public class MemoryStore {
    public static class Msg {
        public String role;
        public String content;
        public Msg(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    public static class Mem {
        public String type = "";
        public String notes = "";
        public List<Msg> messages = new ArrayList<Msg>();
        public String mood = "neutro";      // amigo | neutro | hostil
        public boolean follow = false;      // seguindo o jogador
        public boolean pendingReset = false;
        public transient boolean summarizing = false;
    }

    private static File file;
    private static Map<String, Mem> data = new HashMap<String, Mem>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized void init(File dir) {
        dir.mkdirs();
        file = new File(dir, "memorias.json");
        if (!file.exists()) return;
        try (Reader r = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            Type t = new TypeToken<Map<String, Mem>>() {}.getType();
            Map<String, Mem> m = GSON.fromJson(r, t);
            if (m != null) data = m;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static synchronized Mem get(UUID id) {
        String k = id.toString();
        Mem m = data.get(k);
        if (m == null) {
            m = new Mem();
            data.put(k, m);
        }
        if (m.messages == null) m.messages = new ArrayList<Msg>();
        if (m.notes == null) m.notes = "";
        if (m.mood == null) m.mood = "neutro";
        return m;
    }

    public static synchronized Mem peek(UUID id) {
        return data.get(id.toString());
    }

    /** Mobs que precisam de atencao do BehaviorHandler (humor diferente de neutro, seguindo, ou voltando ao normal). */
    public static synchronized Set<UUID> activeIds() {
        Set<UUID> ids = new HashSet<UUID>();
        for (Map.Entry<String, Mem> en : data.entrySet()) {
            Mem m = en.getValue();
            if (m == null) continue;
            String mood = m.mood == null ? "neutro" : m.mood;
            if (!mood.equals("neutro") || m.follow || m.pendingReset) {
                try {
                    ids.add(UUID.fromString(en.getKey()));
                } catch (Exception ignored) {
                }
            }
        }
        return ids;
    }

    public static synchronized void remove(UUID id) {
        data.remove(id.toString());
        save();
    }

    public static synchronized void save() {
        if (file == null) return;
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            GSON.toJson(data, w);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
