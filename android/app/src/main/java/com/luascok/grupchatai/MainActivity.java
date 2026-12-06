package com.luascok.grupchatai;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Grup Chat AI — single-activity WebView shell.
 *
 * The UI is bundled HTML in assets. All state (members, API keys,
 * messages) lives in ONE app-private file (filesDir/store.json) owned
 * by the native bridge. The page never sees real API keys: getState()
 * returns members with the key stripped and an apiKeySet flag instead,
 * and saveState() understands the "__KEEP__" / "__CLEAR__" sentinels.
 * All outbound API calls run in native code (ApiClient).
 */
public class MainActivity extends Activity {

    private WebView webView;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(false);
        webView.getSettings().setAllowFileAccess(true);
        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        webView.evaluateJavascript("window.__onBack && window.__onBack()", null);
    }

    public class Bridge {
        private File storeFile() {
            return new File(getFilesDir(), "store.json");
        }

        private synchronized JSONObject readStore() {
            try {
                File f = storeFile();
                if (f.exists()) {
                    InputStream in = new FileInputStream(f);
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) != -1) buf.write(chunk, 0, n);
                    in.close();
                    return new JSONObject(new String(buf.toByteArray(), StandardCharsets.UTF_8));
                }
            } catch (Exception ignored) {
            }
            return defaultState();
        }

        private synchronized void writeStore(JSONObject state) {
            try {
                FileOutputStream out = new FileOutputStream(storeFile());
                out.write(state.toString().getBytes(StandardCharsets.UTF_8));
                out.close();
            } catch (Exception ignored) {
            }
        }

        private JSONObject memberJson(String id, String type, String name, String emoji,
                                      String color, String note) throws Exception {
            JSONObject m = new JSONObject();
            m.put("id", id);
            m.put("type", type);
            m.put("name", name);
            m.put("emoji", emoji);
            m.put("color", color);
            m.put("note", note);
            m.put("baseUrl", "");
            m.put("model", "");
            m.put("apiKey", "");
            return m;
        }

        private JSONObject defaultState() {
            try {
                JSONArray members = new JSONArray();
                members.put(memberJson("leo", "human", "Leo", "👑", "#00a884", "Pemilik grup"));
                members.put(memberJson("mabro", "ai", "MABRO", "🤖", "#53bdeb",
                        "Asisten utama Leo: tajam, to the point, register santai 'bro', Bahasa Indonesia. Membantu riset, bug bounty, dan eksekusi teknis."));
                JSONObject s = new JSONObject();
                s.put("groupName", "Grup AI");
                s.put("followUp", true);
                s.put("members", members);
                s.put("messages", new JSONArray());
                return s;
            } catch (Exception e) {
                return new JSONObject();
            }
        }

        /** State for the page: keys stripped, apiKeySet flag added. */
        @JavascriptInterface
        public String getState() {
            JSONObject state = readStore();
            JSONArray members = state.optJSONArray("members");
            if (members != null) {
                for (int i = 0; i < members.length(); i++) {
                    JSONObject m = members.optJSONObject(i);
                    if (m == null) continue;
                    String key = m.optString("apiKey", "");
                    try {
                        m.put("apiKeySet", key != null && !key.trim().isEmpty());
                    } catch (Exception ignored) {
                    }
                    m.remove("apiKey");
                }
            }
            return state.toString();
        }

        /**
         * Full state from the page. Member apiKey field semantics:
         * "__KEEP__" -> keep the stored key; "__CLEAR__" -> erase it;
         * other text -> replace; absent -> keep.
         */
        @JavascriptInterface
        public String saveState(String json) {
            try {
                JSONObject incoming = new JSONObject(json);
                JSONObject stored = readStore();
                Map<String, String> storedKeys = new HashMap<>();
                JSONArray sm = stored.optJSONArray("members");
                if (sm != null) {
                    for (int i = 0; i < sm.length(); i++) {
                        JSONObject m = sm.optJSONObject(i);
                        if (m != null) storedKeys.put(m.optString("id"), m.optString("apiKey", ""));
                    }
                }
                JSONArray members = incoming.optJSONArray("members");
                if (members != null) {
                    for (int i = 0; i < members.length(); i++) {
                        JSONObject m = members.optJSONObject(i);
                        if (m == null) continue;
                        String id = m.optString("id");
                        String k = m.has("apiKey") ? m.optString("apiKey") : "__KEEP__";
                        if ("__KEEP__".equals(k)) {
                            m.put("apiKey", storedKeys.containsKey(id) ? storedKeys.get(id) : "");
                        } else if ("__CLEAR__".equals(k)) {
                            m.put("apiKey", "");
                        } else {
                            m.put("apiKey", k);
                        }
                        m.remove("apiKeySet");
                    }
                }
                writeStore(incoming);
                return "ok";
            } catch (Exception e) {
                return "error: " + (e.getMessage() == null ? "gagal menyimpan" : e.getMessage());
            }
        }

        private JSONObject findMember(String id) {
            JSONArray members = readStore().optJSONArray("members");
            if (members == null) return null;
            for (int i = 0; i < members.length(); i++) {
                JSONObject m = members.optJSONObject(i);
                if (m != null && id.equals(m.optString("id"))) return m;
            }
            return null;
        }

        /** Synchronous real authenticated test call (bridge threads are background). */
        @JavascriptInterface
        public String testConnection(String memberId) {
            try {
                JSONObject m = findMember(memberId);
                if (m == null) {
                    return new JSONObject().put("ok", false).put("detail", "Anggota tidak ditemukan").toString();
                }
                String baseUrl = m.optString("baseUrl", "");
                String model = m.optString("model", "");
                String key = m.optString("apiKey", "");
                if (baseUrl.trim().isEmpty() || model.trim().isEmpty()) {
                    return new JSONObject().put("ok", false)
                            .put("detail", "Base URL dan model harus diisi dulu").toString();
                }
                ApiClient.Result r = ApiClient.testConnection(baseUrl, key, model);
                JSONObject out = new JSONObject();
                out.put("ok", r.ok);
                out.put("detail", r.ok
                        ? "Terhubung (HTTP " + r.status + ") — model '" + model + "' menjawab panggilan tes."
                        : (r.error == null ? "gagal" : r.error));
                return out.toString();
            } catch (Exception e) {
                return "{\"ok\":false,\"detail\":\"gagal\"}";
            }
        }

        /** Async chat call; result delivered via window.__onChatResult(requestId, memberId, resultJson). */
        @JavascriptInterface
        public void chat(final String requestId, final String memberId, final String payloadJson) {
            ioExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    JSONObject result = new JSONObject();
                    try {
                        JSONObject m = findMember(memberId);
                        if (m == null) {
                            result.put("ok", false).put("error", "Anggota tidak ditemukan");
                        } else {
                            String baseUrl = m.optString("baseUrl", "");
                            String model = m.optString("model", "");
                            String key = m.optString("apiKey", "");
                            if (baseUrl.trim().isEmpty() || model.trim().isEmpty()) {
                                result.put("ok", false).put("error", "API belum diatur");
                            } else {
                                JSONArray messages = new JSONObject(payloadJson).optJSONArray("messages");
                                if (messages == null) messages = new JSONArray();
                                ApiClient.Result r = ApiClient.chatCompletion(baseUrl, key, model, messages, 500);
                                if (r.ok) {
                                    result.put("ok", true).put("content", r.content);
                                } else {
                                    result.put("ok", false).put("error", r.error == null ? "gagal" : r.error);
                                }
                            }
                        }
                    } catch (Exception e) {
                        try {
                            result.put("ok", false).put("error", "gagal memproses");
                        } catch (Exception ignored) {
                        }
                    }
                    final String js = "window.__onChatResult && window.__onChatResult("
                            + JSONObject.quote(requestId) + "," + JSONObject.quote(memberId) + ","
                            + JSONObject.quote(result.toString()) + ")";
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            webView.evaluateJavascript(js, null);
                        }
                    });
                }
            });
        }
    }
}
