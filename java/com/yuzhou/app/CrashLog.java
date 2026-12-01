package com.yuzhou.app;

import android.content.Context;
import android.os.Build;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URL;

/** 崩溃兜底：本地落盘 + 可选上报（设置里「使用统计」打开才会上报，且只发崩溃栈） */
public class CrashLog {

    private static boolean installed = false;
    /** 上报地址：nginx 上的 /yuzhou/crash，返回 200 即算收到 */
    private static final String REPORT_URL = "http://59.110.105.227:8081/yuzhou/crash";

    public static void install(final Context app) {
        if (installed) return;
        installed = true;
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                String info = "";
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    info = "时间：" + new java.text.SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                            .format(new java.util.Date())
                            + "\n设备：" + Build.MANUFACTURER + " " + Build.MODEL
                            + " / Android " + Build.VERSION.RELEASE
                            + " / 版本 " + Update.localName(app)
                            + "\n线程：" + t.getName()
                            + "\n" + sw.toString();
                    Store.addCrash(app, info);
                } catch (Throwable ignored) { }
                try {
                    if (Store.analytics(app) && info.length() > 0) report(info);
                } catch (Throwable ignored) { }
                if (old != null) old.uncaughtException(t, e);
            }
        });
    }

    /** 同步短超时上报，失败静默（不能拖住崩溃退出） */
    private static void report(final String body) {
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection c = null;
                try {
                    URL u = new URL(REPORT_URL);
                    c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(4000);
                    c.setReadTimeout(4000);
                    c.setRequestMethod("POST");
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
                    OutputStream os = c.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.flush();
                    os.close();
                    c.getResponseCode();
                } catch (Throwable ignored) {
                } finally {
                    if (c != null) c.disconnect();
                }
            }
        }).start();
        try { Thread.sleep(1200); } catch (Throwable ignored) { }
    }
}
