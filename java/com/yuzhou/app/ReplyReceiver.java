package com.yuzhou.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** 通知栏「直接回复」：把文字存进待发送队列，打开 App 后自动发出 */
public class ReplyReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent i) {
        try {
            Bundle results = android.app.RemoteInput.getResultsFromIntent(i);
            if (results == null) return;
            CharSequence text = results.getCharSequence(Notifier.KEY_REPLY);
            if (text == null || text.toString().trim().length() == 0) return;
            Store.setPendingReply(c, text.toString().trim());
            Notifier.clear(c);
            Intent open = new Intent(c, SplashActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            c.startActivity(open);
        } catch (Throwable ignored) { }
    }
}
