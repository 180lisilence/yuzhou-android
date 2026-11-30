package com.doubao.clone;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** 设置页：深色模式 / 字号 / 语音朗读 / 联网搜索 / 隐私 / API / 清缓存 / 关于 */
public class SettingsActivity extends BaseActivity {

    private LinearLayout root;
    private boolean dirty = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));

        root.addView(backBar("设置"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 30));

        page.addView(section("外观"));
        page.addView(toggleRow("深色模式", Store.dark(this), new OnToggle() {
            @Override public void onChanged(boolean v) {
                Store.setDark(SettingsActivity.this, v);
                dirty = true;
                recreate();
            }
        }));

        SeekBar seek = new SeekBar(this);
        seek.setMax(45);
        seek.setProgress(Store.fontScale(this) - 85);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 42));
        seek.setLayoutParams(slp);
        final TextView hint = Ui.text(this, "字号：" + Store.fontScale(this) + "%", 12, Ui.textSub(this), false);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int v = p + 85;
                hint.setText("字号：" + v + "%");
                Store.setFontScale(SettingsActivity.this, v);
                dirty = true;
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { recreate(); }
        });
        page.addView(hint);
        page.addView(seek);

        page.addView(section("对话"));
        page.addView(toggleRow("联网搜索开关", Store.searchOn(this), new OnToggle() {
            @Override public void onChanged(boolean v) { Store.setSearchOn(SettingsActivity.this, v); }
        }));
        page.addView(toggleRow("自动朗读 AI 回复", Store.readAloud(this), new OnToggle() {
            @Override public void onChanged(boolean v) { Store.setReadAloud(SettingsActivity.this, v); }
        }));

        page.addView(section("模型接口（可选）"));
        page.addView(field("Base URL", Store.baseUrl(this), false));
        page.addView(field("Model", Store.model(this), false));
        page.addView(field("API Key", Store.apiKey(this), true));
        TextView tip = Ui.text(this, "填写 OpenAI 兼容接口即可启用流式对话；留空则使用本地演示回复。",
                11, Ui.textHint(this), false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 6);
        tlp.bottomMargin = Ui.dp(this, 8);
        tip.setLayoutParams(tlp);
        page.addView(tip);

        page.addView(section("隐私与数据"));
        page.addView(toggleRow("匿名使用统计", Store.analytics(this), new OnToggle() {
            @Override public void onChanged(boolean v) { Store.setAnalytics(SettingsActivity.this, v); }
        }));
        page.addView(entry("清除本地缓存", new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSharedPreferences("doubao.store", MODE_PRIVATE).edit()
                        .remove("msgs_").apply();
                getSharedPreferences("doubao", MODE_PRIVATE).edit().clear().apply();
                toast("已清除缓存（登录态与消息已重置）");
            }
        }));

        page.addView(section("其他"));
        page.addView(entry("用量与额度", new View.OnClickListener() {
            @Override public void onClick(View v) { open("usage"); }
        }));
        page.addView(entry("帮助中心", new View.OnClickListener() {
            @Override public void onClick(View v) { open("help"); }
        }));
        page.addView(entry("意见反馈", new View.OnClickListener() {
            @Override public void onClick(View v) { open("feedback"); }
        }));
        page.addView(entry("关于语舟", new View.OnClickListener() {
            @Override public void onClick(View v) { open("about"); }
        }));

        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private void open(String mode) {
        Intent i = new Intent(this, PagesActivity.class);
        i.putExtra("mode", mode);
        startActivity(i);
    }

    private TextView section(String title) {
        TextView t = Ui.text(this, title, 13, Ui.textSub(this), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 16);
        lp.bottomMargin = Ui.dp(this, 6);
        lp.leftMargin = Ui.dp(this, 4);
        t.setLayoutParams(lp);
        return t;
    }

    private interface OnToggle { void onChanged(boolean v); }

    private View toggleRow(String label, boolean value, final OnToggle cb) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.card(this, 14));
        Ui.elevate(row, this, 1f);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);

        TextView t = Ui.text(this, label, 14, Ui.textMain(this), false);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);

        final CheckBox box = new CheckBox(this);
        box.setChecked(value);
        box.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.BRAND));
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { cb.onChanged(box.isChecked()); }
        });
        row.addView(box);
        return row;
    }

    private View field(final String label, final String value, final boolean secret) {
        LinearLayout wrap = Ui.column(this);
        wrap.setBackground(Ui.card(this, 14));
        wrap.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 6));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = Ui.dp(this, 8);
        wrap.setLayoutParams(wlp);

        TextView l = Ui.text(this, label, 11, Ui.textSub(this), false);
        wrap.addView(l);

        final EditText e = new EditText(this);
        e.setText(value);
        e.setTextSize(13);
        e.setSingleLine(true);
        e.setTextColor(Ui.textMain(this));
        e.setHintTextColor(Ui.textHint(this));
        if (secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setBackground(null);
        e.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        final String[] old = {value};
        e.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) saveField(label, e.getText().toString().trim(), old[0]);
            }
        });
        wrap.addView(e);
        return wrap;
    }

    private void saveField(String label, String v, String old) {
        if (v.equals(old)) return;
        if ("Base URL".equals(label)) Store.setBaseUrl(this, v);
        else if ("Model".equals(label)) Store.setModel(this, v);
        else if ("API Key".equals(label)) Store.setApiKey(this, v);
        toast(label + " 已保存");
    }

    private View entry(String label, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.card(this, 14));
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);
        TextView t = Ui.text(this, label, 14, Ui.textMain(this), false);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        TextView arrow = Ui.text(this, "›", 16, Ui.textHint(this), false);
        arrow.setGravity(Gravity.CENTER);
        row.addView(arrow);
        row.setOnClickListener(click);
        return row;
    }
}
