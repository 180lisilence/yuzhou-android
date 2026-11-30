package com.yuzhou.app;

import android.content.Context;

import java.io.PrintWriter;
import java.io.StringWriter;

/** 崩溃兜底：未捕获异常落盘到本地，设置页可查看与清除 */
public class CrashLog {

    private static boolean installed = false;

    public static void install(final Context app) {
        if (installed) return;
        installed = true;
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    String info = "时间：" + new java.text.SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                            .format(new java.util.Date())
                            + "\n线程：" + t.getName()
                            + "\n" + sw.toString();
                    Store.addCrash(app, info);
                } catch (Throwable ignored) { }
                if (old != null) old.uncaughtException(t, e);
            }
        });
    }
}
