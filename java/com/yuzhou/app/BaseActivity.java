package com.yuzhou.app;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/** 所有页面基类：字号缩放 + 深浅色状态栏适配 */
public class BaseActivity extends Activity {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Ui.wrap(base));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(getApplicationContext());
        Ui.applyStyle(this);
        applyWindowStyle();
    }

    protected void applyWindowStyle() {
        Window w = getWindow();
        w.setStatusBarColor(Ui.cardBg(this));
        w.setNavigationBarColor(Ui.cardBg(this));
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (Ui.dark(this)) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    /** 页面通用返回栏 */
    protected View backBar(String title) {
        android.widget.LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Ui.cardBg(this));
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        Ui.elevate(bar, this, 2f);

        android.widget.ImageView back = Ui.icon(this, R.drawable.ic_back, 22);
        back.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                Ui.dp(this, 34), Ui.dp(this, 34)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        back.setColorFilter(Ui.textMain(this));
        bar.addView(back);

        android.widget.TextView t = Ui.text(this, title, 17, Ui.textMain(this), true);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        bar.addView(t);
        return bar;
    }

    protected void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    @Override
    public void startActivity(android.content.Intent intent) {
        super.startActivity(intent);
        Ui.transition(this, false);
    }

    @Override
    public void finish() {
        super.finish();
        Ui.transition(this, true);
    }
}
