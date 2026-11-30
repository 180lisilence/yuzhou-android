package com.doubao.clone;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** 极简 OpenAI 兼容流式客户端（DeepSeek / 中转站 / 任意兼容接口） */
public class Llm {

    public interface Callback {
        void onDelta(String piece);
        void onDone(String full);
        void onError(String message);
    }

    private volatile boolean stopped = false;
    private Thread worker;

    public void stop() {
        stopped = true;
        if (worker != null) worker.interrupt();
    }

    public boolean hasKey(Context c) {
        String k = Store.apiKey(c);
        return k != null && k.trim().length() > 8;
    }

    /** history: 交替的 [role, content] 列表，role = user / assistant */
    public void send(Context c, List<String[]> history, String system, Callback cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        final String key = Store.apiKey(c).trim();
        final String base = Store.baseUrl(c).endsWith("/")
                ? Store.baseUrl(c).substring(0, Store.baseUrl(c).length() - 1)
                : Store.baseUrl(c);
        final String model = Store.model(c);
        final boolean withSearch = Store.searchOn(c);
        stopped = false;

        worker = new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(base + "/chat/completions");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Authorization", "Bearer " + key);

                    JSONObject body = new JSONObject();
                    body.put("model", model);
                    body.put("stream", true);
                    JSONArray msgs = new JSONArray();
                    JSONObject sys = new JSONObject();
                    sys.put("role", "system");
                    sys.put("content", (withSearch
                            ? "回答时如涉及事实性信息，请说明信息来源或标注不确定。"
                            : "") + system);
                    msgs.put(sys);
                    for (String[] h : history) {
                        JSONObject o = new JSONObject();
                        o.put("role", h[0]);
                        o.put("content", h[1]);
                        msgs.put(o);
                    }
                    body.put("messages", msgs);

                    OutputStream os = conn.getOutputStream();
                    os.write(body.toString().getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int code = conn.getResponseCode();
                    if (code != 200) {
                        final String err = "接口返回 " + code;
                        ui.post(new Runnable() {
                            @Override public void run() { cb.onError(err); }
                        });
                        return;
                    }

                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    String line;
                    final StringBuilder full = new StringBuilder();
                    while ((line = br.readLine()) != null) {
                        if (stopped) break;
                        line = line.trim();
                        if (line.length() == 0 || !line.startsWith("data:")) continue;
                        String data = line.substring(5).trim();
                        if ("[DONE]".equals(data)) break;
                        try {
                            JSONObject o = new JSONObject(data);
                            JSONArray choices = o.optJSONArray("choices");
                            if (choices == null || choices.length() == 0) continue;
                            JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
                            if (delta == null) continue;
                            final String piece = delta.optString("content", "");
                            if (piece.length() == 0) continue;
                            full.append(piece);
                            ui.post(new Runnable() {
                                @Override public void run() { cb.onDelta(piece); }
                            });
                        } catch (Exception ignored) { }
                    }
                    br.close();

                    final String text = full.toString();
                    ui.post(new Runnable() {
                        @Override public void run() { cb.onDone(text); }
                    });
                } catch (Exception e) {
                    final String msg = e.getClass().getSimpleName() + ": " + e.getMessage();
                    ui.post(new Runnable() {
                        @Override public void run() { cb.onError(msg); }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        });
        worker.start();
    }
}
