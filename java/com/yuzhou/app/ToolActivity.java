package com.yuzhou.app;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;


/**
 * 创作工具通用页：AI 生图 / 帮我写作 / 音乐生成 / 视频生成 / PPT 生成 / 智能翻译
 * 统一走「输入一句话 → 流式生成 → 复制 / 保存到创作记录」
 */
public class ToolActivity extends BaseActivity {

    private String tool = "帮我写作";
    private EditText input;
    private TextView output;
    private android.widget.ImageView imageView;
    private final ImageGen imageGen = new ImageGen();
    private TextView genBtn;
    private final Llm llm = new Llm();
    private final StringBuilder acc = new StringBuilder();
    private boolean generating = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String t = getIntent().getStringExtra("tool");
        if (t != null && t.length() > 0) tool = t;
        String preset = getIntent().getStringExtra("prompt");

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));
        root.addView(backBar(tool));

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 24));

        LinearLayout tip = Ui.column(this);
        tip.setBackground(Ui.card(this, 14));
        tip.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        tip.addView(Ui.text(this, desc(), 12, Ui.textSub(this), false));
        page.addView(tip);

        // 输入区
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.card(this, 14));
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 10);
        box.setLayoutParams(blp);

        input = new EditText(this);
        input.setHint(hint());
        input.setHintTextColor(Ui.textHint(this));
        input.setTextColor(Ui.textMain(this));
        input.setTextSize(14);
        input.setMinLines(3);
        input.setGravity(Gravity.TOP);
        input.setBackground(null);
        box.addView(input);
        page.addView(box);

        // 风格模板：点一下把关键词追加到需求里
        LinearLayout styleRow = Ui.row(this);
        LinearLayout.LayoutParams srp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srp.topMargin = Ui.dp(this, 10);
        styleRow.setLayoutParams(srp);
        String[] styles = styles();
        for (final String s : styles) {
            TextView chip = Ui.text(this, s, 12, Ui.textMain(this), false);
            chip.setBackground(Ui.card(this, 14));
            chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            Ui.ripple(chip, this, 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String cur = input.getText().toString().trim();
                    if (cur.contains(s)) return;
                    input.setText(cur.length() == 0 ? s : cur + "，" + s);
                    input.setSelection(input.getText().length());
                }
            });
            styleRow.addView(chip);
        }
        page.addView(styleRow);

        genBtn = Ui.text(this, "开始生成", 15, 0xFFFFFFFF, true);
        genBtn.setGravity(Gravity.CENTER);
        genBtn.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 14)));
        Ui.elevate(genBtn, this, 2f);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 48));
        glp.topMargin = Ui.dp(this, 12);
        genBtn.setLayoutParams(glp);
        genBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (generating) { llm.stop(); return; }
                run();
            }
        });
        page.addView(genBtn);

        if (preset != null && preset.length() > 0) {
            input.setText(preset);
            input.setSelection(preset.length());
        }

        // 输出区
        LinearLayout outBox = Ui.column(this);
        outBox.setBackground(Ui.card(this, 14));
        outBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.topMargin = Ui.dp(this, 12);
        outBox.setLayoutParams(olp);

        outBox.addView(Ui.text(this, "生成结果", 12, Ui.textSub(this), false));
        imageView = new android.widget.ImageView(this);
        imageView.setAdjustViewBounds(true);
        LinearLayout.LayoutParams ivlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ivlp.topMargin = Ui.dp(this, 10);
        imageView.setLayoutParams(ivlp);
        imageView.setVisibility(View.GONE);
        imageView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                android.widget.Toast.makeText(ToolActivity.this, "长按结果可保存到创作记录", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        outBox.addView(imageView);
        output = Ui.text(this, "还没有内容，先在上方写一句需求。", 14, Ui.textMain(this), false);
        output.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 8);
        output.setLayoutParams(tlp);
        outBox.addView(output);
        page.addView(outBox);

        // 结果操作
        LinearLayout ops = Ui.row(this);
        LinearLayout.LayoutParams oplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        oplp.topMargin = Ui.dp(this, 12);
        ops.setLayoutParams(oplp);
        ops.addView(action("复制结果", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (acc.length() == 0) { toast("还没有可复制的内容"); return; }
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("yuzhou", acc.toString()));
                toast("已复制");
            }
        }));
        ops.addView(action("保存到创作记录", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (acc.length() == 0) { toast("还没有可保存的内容"); return; }
                Store.addRecord(ToolActivity.this, tool + "：" + input.getText().toString().trim(),
                        acc.toString());
                toast("已保存到「我的 - 创作记录」");
            }
        }));
        ops.addView(action("清空", new View.OnClickListener() {
            @Override public void onClick(View v) {
                input.setText("");
                acc.setLength(0);
                output.setText("还没有内容，先在上方写一句需求。");
            }
        }));
        page.addView(ops);

        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private TextView action(String label, View.OnClickListener l) {
        TextView t = Ui.text(this, label, 13, Ui.textMain(this), false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.card(this, 12));
        Ui.elevate(t, this, 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f);
        lp.rightMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        t.setOnClickListener(l);
        return t;
    }

    private String[] styles() {
        switch (tool) {
            case "AI 生图": return new String[]{"写实", "赛博朋克", "国风", "水彩", "16:9"};
            case "音乐生成": return new String[]{"民谣", "流行", "摇滚", "轻音乐", "3 段"};
            case "视频生成": return new String[]{"30 秒", "竖屏", "Vlog", "口播", "快节奏"};
            case "PPT 生成": return new String[]{"10 页", "极简", "商务", "学术", "带数据"};
            case "智能翻译": return new String[]{"英文", "日文", "韩文", "口语化", "正式"};
            default: return new String[]{"简洁", "正式", "口语化", "300 字", "带标题"};
        }
    }
    private String desc() {
        switch (tool) {
            case "AI 生图": return "描述画面（主体 / 风格 / 光线 / 尺寸），我会给出可直接用于生图模型的详细提示词，并存进创作记录。";
            case "音乐生成": return "给一句主题或情绪，我会写出歌词与编曲建议（风格 / BPM / 段落）。";
            case "视频生成": return "给一个主题，我会拆成分镜脚本：镜头、画面、字幕、时长。";
            case "PPT 生成": return "给一个主题，我会输出可直接排版的页面大纲与每页要点。";
            case "智能翻译": return "粘贴要翻译的句子，中英日韩互译，保留原语气。";
            default: return "说清对象、语气、篇幅，我会给出可直接用的初稿。";
        }
    }

    private String hint() {
        switch (tool) {
            case "AI 生图": return "例：雨夜霓虹街道，赛博朋克风格，16:9";
            case "音乐生成": return "例：写一首关于毕业的民谣，3 段";
            case "视频生成": return "例：30 秒短视频，讲一杯咖啡的制作";
            case "PPT 生成": return "例：给团队做一页季度复盘 PPT";
            case "智能翻译": return "例：今天天气很好，适合出门散步 → 英/日/韩";
            default: return "例：帮我写一段产品发布会开场白，90 秒";
        }
    }

    private String systemPrompt() {
        switch (tool) {
            case "AI 生图":
                return "你是提示词工程师。把用户的画面想法扩写成英文与中文两版生图提示词，"
                        + "包含主体、环境、光线、镜头、风格、比例，输出结构清晰、可直接复制使用。";
            case "音乐生成":
                return "你是作词人与编曲。根据主题输出：歌名、风格与 BPM、三段歌词（主歌/副歌/主歌2/副歌），"
                        + "并给配器与节奏建议。中文输出。";
            case "视频生成":
                return "你是短视频编导。输出分镜表：镜号、时长、画面描述、字幕/口播、转场、配乐建议。"
                        + "按表格化条目排列，中文输出。";
            case "PPT 生成":
                return "你是演示顾问。输出 PPT 大纲：封面、目录、每页标题 + 3 个要点 + 配图建议，"
                        + "控制在 10 页内，中文输出。";
            case "智能翻译":
                return "你是专业译者。先给出目标语言的译文，再附一行说明语气与用词选择。若用户未指定语种，"
                        + "默认译为英文与日文。";
            default:
                return "你是中文写作助手。按用户要求的对象、语气、篇幅给出可直接使用的成稿，"
                        + "不要解释写作过程，直接给正文。";
        }
    }

    private void run() {
        String text = input.getText().toString().trim();
        if (text.length() == 0) { toast("先写一句需求吧"); return; }
        acc.setLength(0);
        output.setText("");
        generating = true;
        genBtn.setText("停止生成");
        genBtn.setBackground(Ui.round(Ui.chipBg(this), Ui.dp(this, 14)));
        genBtn.setTextColor(Ui.BRAND);

        if ("AI 生图".equals(tool) && ImageGen.hasKey(this)) {
            genImage(text);
            return;
        }
        if (!llm.hasKey(this)) {
            localDemo(text);
            return;
        }
        List<String[]> history = new ArrayList<>();
        history.add(new String[]{"user", text});
        llm.send(this, history, systemPrompt(), new Llm.Callback() {
            @Override public void onDelta(final String piece) {
                acc.append(piece);
                runOnUiThread(new Runnable() {
                    @Override public void run() { output.setText(ChatActivity.md(acc.toString())); }
                });
            }
            @Override public void onDone(String full) {
                runOnUiThread(new Runnable() {
                    @Override public void run() { finishGen(); }
                });
            }
            @Override public void onError(final String message) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        finishGen();
                        output.setText("请求失败：" + message
                                + "\n请在「设置 → 模型接口」填写 Base URL / Model / API Key 后重试。");
                    }
                });
            }
        });
    }

    /** 真出图：走 /images/generations */
    private void genImage(String text) {
        imageView.setVisibility(View.GONE);
        output.setText("正在生成图片…");
        imageGen.generate(this, text, new ImageGen.Callback() {
            @Override public void onImage(final Bitmap bmp) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        finishGen();
                        imageView.setImageBitmap(bmp);
                        imageView.setVisibility(View.VISIBLE);
                        output.setText("图片已生成（" + bmp.getWidth() + "×" + bmp.getHeight() + "）");
                        acc.setLength(0);
                        acc.append("[图片]").append(text);
                    }
                });
            }
            @Override public void onError(final String message) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        finishGen();
                        output.setText("出图失败：" + message
                                + "\n可检查：设置里的 Base URL 是否支持 /images/generations、图片模型名是否正确。");
                    }
                });
            }
        });
    }
    private void finishGen() {
        generating = false;
        genBtn.setText("开始生成");
        genBtn.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 14)));
        genBtn.setTextColor(0xFFFFFFFF);
    }

    /** 未配置接口时给一份可用的本地样例，而不是空手 */
    private void localDemo(final String text) {
        final String reply = demoFor(text);
        new Thread(new Runnable() {
            @Override public void run() {
                for (int i = 0; i < reply.length(); i += 8) {
                    final String part = reply.substring(0, Math.min(i + 8, reply.length()));
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            acc.setLength(0);
                            acc.append(part);
                            output.setText(ChatActivity.md(part));
                        }
                    });
                    try { Thread.sleep(70); } catch (Exception ignored) { }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        acc.setLength(0);
                        acc.append(reply);
                        finishGen();
                        output.setText(ChatActivity.md(reply)
                                + "\n\n（本地样例：配置模型接口后即为真实生成）");
                    }
                });
            }
        }).start();
    }

    private String demoFor(String text) {
        switch (tool) {
            case "AI 生图":
                return "中文提示词：\n" + text + "，电影感构图，柔和逆光，浅景深，细节丰富，高清画质。\n\n"
                        + "English prompt:\n" + "cinematic composition of " + text
                        + ", soft backlight, shallow depth of field, ultra detailed, 4k, 16:9";
            case "音乐生成":
                return "歌名：《" + text + "》\n风格：流行民谣 · BPM 92\n\n"
                        + "主歌1\n路灯把影子拉得很长\n脚步比昨天慢了一点\n\n"
                        + "副歌\n就这样往前走吧\n风会把答案送回来\n\n"
                        + "配器：木吉他 + 轻鼓点 + 弦乐收尾";
            case "视频生成":
                return "分镜表（总时长 30s）\n"
                        + "1｜0-5s｜特写：手中杯子，蒸汽升起｜口播：一杯的开始\n"
                        + "2｜5-12s｜中景：注水、萃取｜字幕：水温 92℃\n"
                        + "3｜12-22s｜俯拍：成品与桌面摆盘｜口播：慢一点，味道更清楚\n"
                        + "4｜22-30s｜全景：人物端杯离场｜字幕：今天也要慢下来";
            case "PPT 生成":
                return "PPT 大纲（10 页）\n"
                        + "P1 封面：" + text + "\nP2 目录\nP3 背景与目标（3 要点）\nP4 关键数据\n"
                        + "P5 问题拆解\nP6 方案对比\nP7 落地路径\nP8 风险与应对\nP9 里程碑\nP10 结论与下一步";
            case "智能翻译":
                return "英文：" + text + "\n（本地样例：配置模型接口后可输出真实译文与语种切换）";
            default:
                return "《" + text + "》初稿\n\n"
                        + "开场：先用一句话把大家带进场景。\n"
                        + "主体：三个要点讲清做了什么、为什么这么做、结果如何。\n"
                        + "收尾：给出一个明确的下一步动作。\n\n"
                        + "（本地样例：配置模型接口后即为针对你需求的成稿）";
        }
    }

    @Override
    protected void onDestroy() {
        llm.stop();
        super.onDestroy();
    }
}





