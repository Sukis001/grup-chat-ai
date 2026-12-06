package com.luascok.grupchatai;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Minimal OpenAI-compatible chat-completions client.
 * All calls are made from native code so WebView CORS / mixed-content
 * rules can never interfere. API keys are passed in per call from the
 * bridge (which reads them from app-private storage) and are never logged.
 */
public class ApiClient {

    public static class Result {
        public final boolean ok;
        public final String content;
        public final String error;
        public final int status;

        Result(boolean ok, String content, String error, int status) {
            this.ok = ok;
            this.content = content;
            this.error = error;
            this.status = status;
        }
    }

    public static Result chatCompletion(String baseUrl, String apiKey, String model,
                                        JSONArray messages, int maxTokens) {
        String endpoint = baseUrl.trim().replaceAll("/+$", "") + "/chat/completions";
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(90000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            }
            JSONObject body = new JSONObject();
            body.put("model", model);
            body.put("messages", messages);
            body.put("max_tokens", maxTokens);
            OutputStream os = conn.getOutputStream();
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            os.close();

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
            String text = "";
            if (stream != null) {
                StringBuilder sb = new StringBuilder();
                BufferedReader r = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                text = sb.toString();
            }

            if (status >= 200 && status < 300) {
                JSONObject json = new JSONObject(text);
                JSONArray choices = json.optJSONArray("choices");
                JSONObject msg = choices != null && choices.length() > 0
                        ? choices.optJSONObject(0).optJSONObject("message") : null;
                String content = msg != null ? msg.optString("content", "").trim() : "";
                if (!content.isEmpty()) {
                    return new Result(true, content, null, status);
                }
                return new Result(false, null, "Respons API kosong (HTTP " + status + ")", status);
            }
            String snippet = text.replace('\n', ' ');
            if (snippet.length() > 220) snippet = snippet.substring(0, 220);
            return new Result(false, null, "HTTP " + status + ": " + snippet, status);
        } catch (Exception e) {
            String m = e.getMessage();
            return new Result(false, null, e.getClass().getSimpleName() + ": " + (m == null ? "koneksi gagal" : m), -1);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Real authenticated probe: a 1-token chat completion. */
    public static Result testConnection(String baseUrl, String apiKey, String model) {
        JSONArray msgs = new JSONArray();
        try {
            msgs.put(new JSONObject().put("role", "user").put("content", "ping"));
        } catch (Exception ignored) {
        }
        return chatCompletion(baseUrl, apiKey, model, msgs, 1);
    }
}
