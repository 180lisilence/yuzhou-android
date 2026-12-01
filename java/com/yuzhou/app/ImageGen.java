package com.yuzhou.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;


/** 按 OpenAI 兼容的 /images/generations 接口出图 */
public class ImageGen {

    public interface Callback {
        void onImage(Bitmap bmp);
        void onError(String message);
    }

    private volatile boolean stopped = false;

    public static boolean hasKey(Context c) {
        return Store.apiKey(c).trim().length() > 0;
    }

    public static String model(Context c) {
        return c.getSharedPreferences("doubao.store", Context.MODE_PRIVATE)
                .getString("imageModel", "dall-e-3");
    }

    public void stop() { stopped = true; }

    public void generate(Context c, final String prompt, final Callback cb) {
        final Handler ui = new Handler(Looper.getMainLooper());
        final String key = Store.apiKey(c).trim();
        String b = Store.baseUrl(c);
        final String base = b.endsWith("/") ? b.substring(0, b.length() - 1) : b;
        final String m = model(c);
        stopped = false;
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(base + "/images/generations");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(20000);
                    conn.setReadTimeout(120000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Authorization", "Bearer " + key);

                    JSONObject body = new JSONObject();
                    body.put("model", m);
                    body.put("prompt", prompt);
                    body.put("n", 1);
                    body.put("size", "1024x1024");
                    OutputStream os = conn.getOutputStream();
                    os.write(body.toString().getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int code = conn.getResponseCode();
                    InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                    StringBuilder sb = new StringBuilder();
                    BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();
                    if (stopped) return;
                    if (code < 200 || code >= 300) {
                        final String err = "HTTP " + code + " " + sb;
                        ui.post(new Runnable() { @Override public void run() { cb.onError(err); } });
                        return;
                    }
                    JSONObject o = new JSONObject(sb.toString());
                    JSONArray arr = o.optJSONArray("data");
                    if (arr == null || arr.length() == 0) {
                        ui.post(new Runnable() { @Override public void run() { cb.onError("接口没有返回图片"); } });
                        return;
                    }
                    JSONObject first = arr.getJSONObject(0);
                    String b64 = first.optString("b64_json", "");
                    Bitmap bmp = null;
                    if (b64.length() > 0) {
                        byte[] raw = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                        bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
                    } else {
                        String imgUrl = first.optString("url", "");
                        if (imgUrl.length() > 0) bmp = download(imgUrl);
                    }
                    final Bitmap out = bmp;
                    if (out == null) {
                        ui.post(new Runnable() { @Override public void run() { cb.onError("图片解码失败"); } });
                        return;
                    }
                    ui.post(new Runnable() { @Override public void run() { cb.onImage(out); } });
                } catch (final Exception e) {
                    ui.post(new Runnable() { @Override public void run() { cb.onError(String.valueOf(e)); } });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private Bitmap download(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        InputStream is = c.getInputStream();
        Bitmap b = BitmapFactory.decodeStream(is);
        is.close();
        c.disconnect();
        return b;
    }
}

