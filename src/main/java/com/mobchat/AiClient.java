package com.mobchat;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiClient {
    public interface Callback {
        void done(String text, String error);
    }

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "MobChat-AI");
        t.setDaemon(true);
        return t;
    });

    /** Roda em outra thread e devolve o resultado na thread principal do jogo. */
    public static void chat(final List<MemoryStore.Msg> msgs, final int maxTokens, final Callback cb) {
        EXEC.submit(() -> {
            String text = null;
            String err = null;
            try {
                text = request(msgs, maxTokens);
            } catch (Exception e) {
                err = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String ft = text;
            final String fe = err;
            Minecraft.getMinecraft().addScheduledTask(() -> cb.done(ft, fe));
        });
    }

    private static String request(List<MemoryStore.Msg> msgs, int maxTokens) throws Exception {
        String key = ChatConfig.apiKey.trim();
        if (key.isEmpty()) throw new Exception("Sem chave de API. Use /mobchat key SUA_CHAVE");

        JsonObject body = new JsonObject();
        body.addProperty("model", ChatConfig.model.trim());
        body.addProperty("max_tokens", maxTokens);
        JsonArray arr = new JsonArray();
        for (MemoryStore.Msg m : msgs) {
            JsonObject o = new JsonObject();
            o.addProperty("role", m.role);
            o.addProperty("content", m.content);
            arr.add(o);
        }
        body.add("messages", arr);

        String base = ChatConfig.apiUrl.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/chat/completions").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Authorization", "Bearer " + key);
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String resp = is == null ? "" : read(is);
        if (code >= 400) {
            if (resp.length() > 200) resp = resp.substring(0, 200);
            throw new Exception("HTTP " + code + " " + resp);
        }
        JsonObject j = new JsonParser().parse(resp).getAsJsonObject();
        JsonObject msg = j.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message");
        if (msg.get("content") == null || msg.get("content").isJsonNull()) {
            throw new Exception("A IA respondeu vazio. Aumente max_tokens no config.");
        }
        String text = msg.get("content").getAsString().trim();
        if (text.isEmpty()) throw new Exception("A IA respondeu vazio. Aumente max_tokens no config.");
        return text;
    }

    private static String read(InputStream is) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        is.close();
        return new String(bo.toByteArray(), StandardCharsets.UTF_8);
    }
}
