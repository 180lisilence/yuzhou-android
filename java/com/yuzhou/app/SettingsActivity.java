package com.yuzhou.app;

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
        page.addView(styleRow());
        page.addView(themeRow());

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
        page.addView(entry("朗读音色：" + voiceLabel(Store.voice(this)), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.setVoice(SettingsActivity.this, (Store.voice(SettingsActivity.this) + 1) % 4);
                recreate();
            }
        }));
        page.addView(entry("提示词库管理", new View.OnClickListener() {
            @Override public void onClick(View v) { open("prompts"); }
        }));

        page.addView(section("模型接口（可选）"));
        page.addView(field("Base URL", Store.baseUrl(this), false));
        page.addView(field("Model", Store.model(this), false));
        page.addView(field("API Key", Store.apiKey(this), true));
        page.addView(field("图片模型", ImageGen.model(this), false));
        TextView tip = Ui.text(this, "填写 OpenAI 兼容接口即可启用流式对话；留空则使用本地演示回复。",
                11, Ui.textHint(this), false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 6);
        tlp.bottomMargin = Ui.dp(this, 8);
        tip.setLayoutParams(tlp);
        page.addView(tip);

        // 常用网关：点一下自动填好 Base URL 与 Model，只需再填自己的 Key
        LinearLayout chips = Ui.row(this);
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chlp.bottomMargin = Ui.dp(this, 8);
        chips.setLayoutParams(chlp);
        final String[][] presets = {
                {"DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"},
                {"通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"},
                {"智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"},
                {"Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"},
                {"OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"},
        };
        for (final String[] p : presets) {
            TextView chip = Ui.text(this, p[0], 11, Ui.BRAND, false);
            chip.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 26), Ui.dp(this, 12)));
            chip.setPadding(Ui.dp(this, 9), Ui.dp(this, 5), Ui.dp(this, 9), Ui.dp(this, 5));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = Ui.dp(this, 6);
            chip.setLayoutParams(clp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Store.setBaseUrl(SettingsActivity.this, p[1]);
                    Store.setModel(SettingsActivity.this, p[2]);
                    toast("已切换为 " + p[0] + "，填上 Key 就能用");
                    recreate();
                }
            });
            chips.addView(chip);
        }
        page.addView(chips);

        page.addView(entry("测试接口连通性", new View.OnClickListener() {
            @Override public void onClick(View v) { testInterface(); }
        }));

        page.addView(section("隐私与数据"));
        page.addView(toggleRow("匿名使用统计", Store.analytics(this), new OnToggle() {
            @Override public void onChanged(boolean v) { Store.setAnalytics(SettingsActivity.this, v); }
        }));
        page.addView(entry("清除本地缓存", new View.OnClickListener() {
            @Override public void onClick(View v) { clearCacheDialog(); }
        }));

        page.addView(section("其他"));
        page.addView(entry("检查更新" + updateHint(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Update.checkManual(SettingsActivity.this);
            }
        }));
        page.addView(field("更新源地址（留空用默认）", Store.updateUrl(this), false));
        page.addView(field("灰度覆盖 0-100（留空跟随服务端）",
                Store.rolloutOverride(this) < 0 ? "" : String.valueOf(Store.rolloutOverride(this)), false));
        page.addView(entry("崩溃日志", new View.OnClickListener() {
            @Override public void onClick(View v) { showCrashLog(); }
        }));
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

    private String voiceLabel(int v) {
        if (v == 0) return "温和";
        if (v == 2) return "明快";
        if (v == 3) return "庄重";
        return "标准";
    }

    private String updateHint() {
        String p = Update.pendingLabel(this);
        return p.length() > 0 ? "   ·   " + p : "";
    }

    private void showCrashLog() {
        String log = Store.crashLog(this);
        if (log == null || log.trim().length() == 0) {
            toast("暂无崩溃记录");
            return;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("最近一次崩溃")
                .setMessage(log)
                .setPositiveButton("关闭", null)
                .setNegativeButton("清除日志", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        Store.clearCrash(SettingsActivity.this);
                        toast("已清除崩溃日志");
                    }
                })
                .show();
    }

    /** 连通性测试：请求 /models，看状态码和返回头 */
    private void testInterface() {
        final String base = Store.baseUrl(this);
        final String key = Store.apiKey(this);
        if (key.length() == 0) { toast("先填写 API Key 再测试"); return; }
        toast("正在测试…");
        new Thread(new Runnable() {
            @Override public void run() {
                String result;
                try {
                    java.net.URL u = new java.net.URL(base.replaceAll("/+$", "") + "/models");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("Authorization", "Bearer " + key);
                    int code = conn.getResponseCode();
                    java.io.InputStream in = code >= 200 && code < 300
                            ? conn.getInputStream() : conn.getErrorStream();
                    StringBuilder sb = new StringBuilder();
                    if (in != null) {
                        byte[] buf = new byte[2048];
                        int n;
                        while ((n = in.read(buf)) > 0 && sb.length() < 1200) {
                            sb.append(new String(buf, 0, n, "UTF-8"));
                        }
                        in.close();
                    }
                    conn.disconnect();
                    if (code >= 200 && code < 300) result = "连接成功（HTTP " + code + "）";
                    else result = "失败 HTTP " + code + "\n" + sb.toString();
                } catch (final Exception e) {
                    result = "连接异常：" + e.getMessage();
                }
                final String r = result;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        new android.app.AlertDialog.Builder(SettingsActivity.this)
                                .setTitle("接口测试")
                                .setMessage(r)
                                .setPositiveButton("知道了", null)
                                .show();
                    }
                });
            }
        }).start();
    }

    /** 清缓存：只清消息 / 全清 */
    private void clearCacheDialog() {
        String[] ops = {"只清空所有会话消息", "全部重置（含登录态与设置）"};
        new android.app.AlertDialog.Builder(this)
                .setTitle("清除本地缓存")
                .setItems(ops, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        if (w == 0) {
                            Store.clearAllMessages(SettingsActivity.this);
                            toast("已清空所有会话消息");
                        } else {
                            getSharedPreferences("doubao", MODE_PRIVATE).edit().clear().apply();
                            getSharedPreferences("doubao.store", MODE_PRIVATE).edit().clear().apply();
                            toast("已全部重置，重启应用生效");
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void open(String mode) {
        Intent i = new Intent(this, PagesActivity.class);
        i.putExtra("mode", mode);
        startActivity(i);
    }

    /** 主题三档：跟随系统 / 浅色 / 深色 */
    private View themeRow() {
        LinearLayout wrap = Ui.column(this);
        wrap.setBackground(Ui.card(this, 14));
        Ui.elevate(wrap, this, 1f);
        wrap.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = Ui.dp(this, 8);
        wrap.setLayoutParams(wlp);

        wrap.addView(Ui.text(this, "主题", 14, Ui.textMain(this), false));

        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);

        final String[] names = {"跟随系统", "浅色", "深色"};
        final int[] modes = {0, 1, 2};
        final int cur = Store.themeMode(this);
        for (int i = 0; i < names.length; i++) {
            final int m = modes[i];
            TextView pill = Ui.text(this, names[i], 13,
                    m == cur ? 0xFFFFFFFF : Ui.textMain(this), true);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(m == cur
                    ? Ui.round(Ui.BRAND, Ui.dp(this, 18))
                    : Ui.round(Ui.chipBg(this), Ui.dp(this, 18)));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, Ui.dp(this, 36), 1f);
            plp.rightMargin = i < names.length - 1 ? Ui.dp(this, 8) : 0;
            pill.setLayoutParams(plp);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Store.setThemeMode(SettingsActivity.this, m);
                    dirty = true;
                    recreate();
                }
            });
            row.addView(pill);
        }
        wrap.addView(row);
        return wrap;
    }

    /** 界面风格：两套原创设计并存，点一下整套换 */
    private View styleRow() {
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.card(this, 14));
        Ui.elevate(box, this, 1f);
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));

        box.addView(Ui.text(this, "界面风格", 14, Ui.textMain(this), true));
        TextView sub = Ui.text(this, "两套原创设计，切换后立即生效", 11, Ui.textSub(this), false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        box.addView(sub);

        String[][] opts = {{"墨航", "深冷 · 青瓷 · 圆润"}, {"素纸", "浅暖 · 朱砂 · 方正"}};
        LinearLayout row = Ui.row(this);
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            boolean active = Store.style(this) == i;
            LinearLayout cell = Ui.column(this);
            cell.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            cell.setBackground(Ui.round(active ? Ui.alphaColor(Ui.BRAND, 28) : Ui.chipBg(this), Ui.dp(this, 10),
                    active ? Ui.BRAND : Ui.cardLine(this), Ui.dp(this, 1)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = Ui.dp(this, i == 0 ? 8 : 0);
            cell.setLayoutParams(lp);
            cell.addView(Ui.text(this, opts[i][0], 14, active ? Ui.BRAND : Ui.textMain(this), true));
            cell.addView(Ui.text(this, opts[i][1], 11, Ui.textSub(this), false));
            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Store.setStyle(SettingsActivity.this, idx);
                    recreate();
                }
            });
            row.addView(cell);
        }
        box.addView(row);
        return box;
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
        else if ("图片模型".equals(label)) {
            getSharedPreferences("doubao.store", MODE_PRIVATE).edit()
                    .putString("imageModel", v.length() == 0 ? "dall-e-3" : v).apply();
        }
        else if (label.startsWith("更新源地址")) {
            Store.setUpdateUrl(this, v);
            Store.setLastUpdateCheck(this, 0L);
        }
        else if (label.startsWith("灰度覆盖")) {
            Store.setRolloutOverride(this, v.length() == 0 ? -1 : Integer.parseInt(v));
        }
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

