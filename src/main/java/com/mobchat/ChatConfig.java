package com.mobchat;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public class ChatConfig {
    public static String apiUrl = "";
    public static String apiKey = "";
    public static String model = "";
    public static String language = "";
    public static int maxTokens = 600;

    private static Configuration cfg;

    public static void load(File file) {
        cfg = new Configuration(file);
        sync();
    }

    private static void sync() {
        apiUrl = cfg.getString("api_url", "general",
                "https://generativelanguage.googleapis.com/v1beta/openai",
                "URL base de uma API compativel com OpenAI");
        apiKey = cfg.getString("api_key", "general", "", "Sua chave de API");
        model = cfg.getString("model", "general", "gemini-2.5-flash", "Nome do modelo");
        language = cfg.getString("language", "general", "português do Brasil", "Idioma das respostas");
        maxTokens = cfg.getInt("max_tokens", "general", 600, 100, 4000, "Tamanho maximo da resposta");
        if (cfg.hasChanged()) cfg.save();
    }

    public static void set(String key, String value) {
        cfg.get("general", key, "").set(value);
        cfg.save();
        sync();
    }
}
