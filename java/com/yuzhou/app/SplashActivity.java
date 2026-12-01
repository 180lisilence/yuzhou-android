package com.yuzhou.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SplashActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyStyle(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.pageBg(this));

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        col.setLayoutParams(lp);

        AvatarView avatar = new AvatarView(this);
        int s = Ui.dp(this, 92);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        avatar.setLayoutParams(alp);
        avatar.config("语舟", 0, Ui.BRAND, Ui.MINT);

        TextView name = Ui.text(this, "语舟", 30, Ui.textMain(this), true);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.gravity = Gravity.CENTER_HORIZONTAL;
        nlp.topMargin = Ui.dp(this, 18);
        name.setLayoutParams(nlp);

        TextView slogan = Ui.text(this, "你的 AI 朋友，随时都在", Ui.T_SUB, Ui.textSub(this), false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.gravity = Gravity.CENTER_HORIZONTAL;
        slp.topMargin = Ui.dp(this, 8);
        slogan.setLayoutParams(slp);

        col.addView(avatar);
        col.addView(name);
        col.addView(slogan);

        TextView foot = Ui.text(this, "内容由 AI 生成", Ui.T_CAP, Ui.textHint(this), false);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        flp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        flp.bottomMargin = Ui.dp(this, 34);
        foot.setLayoutParams(flp);

        root.addView(col);
        root.addView(foot);
        setContentView(root);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                boolean logged = getSharedPreferences("doubao", MODE_PRIVATE).getBoolean("logged", false);
                startActivity(new Intent(SplashActivity.this, logged ? MainActivity.class : LoginActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }
        }, 1500);
    }
}
