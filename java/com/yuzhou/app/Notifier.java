package com.yuzhou.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 前台在后台完成回复时的轻提醒 */
public class Notifier {

    private static final String CH_ID = "yuzhou_reply";
    private static final int ID = 1001;
    public static final String KEY_REPLY = "reply";

    public static void replyDone(Context c, String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH_ID, "回复完成",
                        NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("AI 回复生成完成时提醒");
                ch.enableLights(false);
                ch.enableVibration(false);
                ch.setShowBadge(true);
                nm.createNotificationChannel(ch);
            }
            Intent i = new Intent(c, SplashActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 0, i,
                    Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);

            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, CH_ID) : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_nav_chat)
                    .setContentTitle(title == null || title.length() == 0 ? "语舟" : title)
                    .setContentText(shorten(body))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            if (Build.VERSION.SDK_INT >= 23) {
                android.app.RemoteInput ri = new android.app.RemoteInput.Builder(KEY_REPLY)
                        .setLabel("直接回复…").build();
                Intent rr = new Intent(c, ReplyReceiver.class);
                PendingIntent rpi = PendingIntent.getBroadcast(c, 1, rr,
                        PendingIntent.FLAG_IMMUTABLE);
                Notification.Action act = new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_send),
                        "回复", rpi).addRemoteInput(ri).build();
                b.addAction(act);
            }
            nm.notify(ID, b.build());
        } catch (Throwable ignored) { }
    }

    public static void clear(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(ID);
        } catch (Throwable ignored) { }
    }

    private static String shorten(String s) {
        if (s == null) return "";
        String t = s.replace("\n", " ").trim();
        return t.length() > 40 ? t.substring(0, 40) + "…" : t;
    }
}
