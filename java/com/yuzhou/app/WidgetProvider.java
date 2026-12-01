package com.yuzhou.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

/** 桌面小组件：一句话入口，点「新对话」直接进聊天 */
public class WidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setTextViewText(R.id.widget_title, "语舟");
            v.setTextViewText(R.id.widget_sub,
                    Store.searchOn(c) ? "联网搜索已开启" : "随时都在的 AI 朋友");
            Intent open = new Intent(c, SplashActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
            v.setOnClickPendingIntent(R.id.widget_root,
                    PendingIntent.getActivity(c, 0, open, flags));
            v.setOnClickPendingIntent(R.id.widget_new,
                    PendingIntent.getActivity(c, 1, open, flags));
            mgr.updateAppWidget(id, v);
        }
    }
}
