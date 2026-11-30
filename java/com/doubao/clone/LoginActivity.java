package com.doubao.clone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class LoginActivity extends Activity {

    private EditText phone, code;
    private CheckBox agree;
    private TextView getCode;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int left = 0;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            left--;
            if (left <= 0) {
                getCode.setText("获取验证码");
                getCode.setTextColor(Ui.BRAND);
                getCode.setEnabled(true);
            } else {
                getCode.setText(left + "s 后重发");
                getCode.setTextColor(Ui.TEXT_HINT);
                ui.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0xFFFFFFFF);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 12), Ui.dp(this, 24), Ui.dp(this, 24));

        // 顶部返回
        LinearLayout topRow = Ui.row(this);
        topRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 44)));
        ImageView back = Ui.icon(this, R.drawable.ic_back, 24);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        topRow.addView(back);
        root.addView(topRow);

        // 标题
        TextView title = Ui.text(this, "登录", 26, Ui.TEXT_MAIN, true);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setLayoutParams(marg(0, 22));
        root.addView(title);

        TextView sub = Ui.text(this, "登录后可同步你的对话记录", 13, Ui.TEXT_SUB, false);
        sub.setLayoutParams(marg(0, 7));
        root.addView(sub);

        root.addView(Ui.spacer(this, 30));

        // 手机号
        phone = new EditText(this);
        phone.setHint("请输入手机号");
        phone.setTextSize(16);
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        phone.setBackground(null);
        phone.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        root.addView(phone);
        root.addView(Ui.divider(this, 1));

        root.addView(Ui.spacer(this, 6));

        // 验证码行
        LinearLayout codeRow = Ui.row(this);
        code = new EditText(this);
        code.setHint("请输入验证码");
        code.setTextSize(16);
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        code.setBackground(null);
        code.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        code.setLayoutParams(clp);
        codeRow.addView(code);

        TextView getCode = Ui.text(this, "获取验证码", 14, Ui.BRAND, false);
        getCode.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), 0, Ui.dp(this, 8));
        getCode.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String p = phone.getText().toString().trim();
                if (!isPhone(p)) {
                    Toast.makeText(LoginActivity.this, "请输入正确的手机号", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(LoginActivity.this, "验证码已发送（演示环境任意 6 位数字可登录）", Toast.LENGTH_SHORT).show();
                left = 60;
                getCode.setEnabled(false);
                ui.postDelayed(tick, 1000);
            }
        });
        codeRow.addView(getCode);
        this.getCode = getCode;
        root.addView(codeRow);
        root.addView(Ui.divider(this, 1));

        root.addView(Ui.spacer(this, 18));

        // 协议
        LinearLayout agreeRow = Ui.row(this);
        agree = new CheckBox(this);
        agree.setTextSize(12);
        agree.setTextColor(Ui.TEXT_SUB);
        agree.setText("我已阅读并同意《用户协议》和《隐私政策》");
        agree.setPadding(0, 0, 0, 0);
        agreeRow.addView(agree);
        root.addView(agreeRow);

        root.addView(Ui.spacer(this, 22));

        // 登录按钮
        TextView login = Ui.text(this, "登录", 16, 0xFFFFFFFF, true);
        login.setGravity(Gravity.CENTER);
        login.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        login.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 26)));
        Ui.elevate(login, this, 3f);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 50));
        login.setLayoutParams(llp);
        login.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin(); }
        });
        root.addView(login);

        root.addView(Ui.spacer(this, 14));

        TextView oneKey = Ui.text(this, "本机号码一键登录", 13, Ui.BRAND, false);
        oneKey.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 40));
        oneKey.setLayoutParams(olp);
        oneKey.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { oneKeyLogin(); }
        });
        root.addView(oneKey);

        // 底部其它登录方式
        View flex = new View(this);
        flex.setLayoutParams(new LinearLayout.LayoutParams(0, 0, 1f));
        root.addView(flex);

        TextView other = Ui.text(this, "—— 其他登录方式 ——", 12, Ui.TEXT_HINT, false);
        other.setGravity(Gravity.CENTER);
        other.setLayoutParams(marg(0, 0));
        root.addView(other);

        LinearLayout social = Ui.row(this);
        social.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 16);
        social.setLayoutParams(slp);
        social.addView(circle("微信", 0xFF07C160));
        social.addView(circle("抖音", 0xFF1F2429));
        social.addView(circle("飞书", 0xFF3370FF));
        root.addView(social);

        setContentView(root);
    }

    private LinearLayout.LayoutParams marg(int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, top);
        lp.bottomMargin = Ui.dp(this, bottom);
        return lp;
    }

    private View circle(String label, int color) {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 66), Ui.dp(this, 46));
        wrap.setLayoutParams(lp);
        TextView tv = Ui.text(this, label, 13, color, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(Ui.round(Ui.CHIP_BG, Ui.dp(this, 23)));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46));
        tlp.gravity = Gravity.CENTER;
        tv.setLayoutParams(tlp);
        wrap.addView(tv);
        wrap.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { oneKeyLogin(); }
        });
        return wrap;
    }

    private boolean isPhone(String p) {
        return p != null && p.matches("1\\d{10}");
    }

    private void doLogin() {
        if (!agree.isChecked()) {
            Toast.makeText(this, "请先同意用户协议与隐私政策", Toast.LENGTH_SHORT).show();
            return;
        }
        String p = phone.getText().toString().trim();
        if (!isPhone(p)) {
            Toast.makeText(this, "请输入正确的手机号", Toast.LENGTH_SHORT).show();
            return;
        }
        String c = code.getText().toString().trim();
        if (c.length() != 6) {
            Toast.makeText(this, "请输入 6 位验证码", Toast.LENGTH_SHORT).show();
            return;
        }
        finishLogin();
    }

    /** 一键登录：模拟运营商取号成功 */
    private void oneKeyLogin() {
        if (!agree.isChecked()) {
            Toast.makeText(this, "请先同意用户协议与隐私政策", Toast.LENGTH_SHORT).show();
            return;
        }
        finishLogin();
    }

    private void finishLogin() {
        ui.removeCallbacks(tick);
        getSharedPreferences("doubao", MODE_PRIVATE).edit().putBoolean("logged", true).apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}

