package com.yuzhou.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

/** 通用功能页：收藏 / 创作记录 / 我的智能体 / 通知 / 帮助 / 关于 / 用量 / 反馈 */
public class PagesActivity extends BaseActivity {

    private LinearLayout list;
    private String mode = "about";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "about";

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));
        root.addView(backBar(title()));

        ScrollView scroll = new ScrollView(this);
        list = Ui.column(this);
        list.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 30));
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        fill();
    }

    private String title() {
        switch (mode) {
            case "favorites": return "我的收藏";
            case "records": return "创作记录";
            case "agents": return "我的智能体";
            case "notices": return "通知";
            case "help": return "帮助中心";
            case "usage": return "用量与额度";
            case "feedback": return "意见反馈";
            case "archive": return "会话归档";
            case "account": return "账号与安全";
            case "prompts": return "提示词库";
            case "install": return "安装与更新";
            default: return "关于语舟";
        }
    }

    private void fill() {
        if ("favorites".equals(mode)) fillFavorites();
        else if ("records".equals(mode)) fillRecords();
        else if ("agents".equals(mode)) fillAgents();
        else if ("notices".equals(mode)) fillNotices();
        else if ("help".equals(mode)) fillHelp();
        else if ("usage".equals(mode)) fillUsage();
        else if ("feedback".equals(mode)) fillFeedback();
        else if ("archive".equals(mode)) fillArchive();
        else if ("account".equals(mode)) fillAccount();
        else if ("prompts".equals(mode)) fillPrompts();
        else if ("install".equals(mode)) fillInstall();
        else fillAbout();
    }

    /* ---------- 收藏 ---------- */

    private void fillFavorites() {
        JSONArray arr = Store.favorites(this);
        if (arr.length() == 0) { empty("还没有收藏，长按消息即可收藏"); return; }
        for (int i = arr.length() - 1; i >= 0; i--) {
            final int idx = i;
            final String text = arr.optString(i);
            LinearLayout card = card();
            TextView t = Ui.text(this, text, 13, Ui.textMain(this), false);
            card.addView(t);
            TextView meta = Ui.text(this, "点击复制 · 长按删除", 11, Ui.textHint(this), false);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = Ui.dp(this, 8);
            meta.setLayoutParams(mlp);
            card.addView(meta);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("fav", text));
                    toast("已复制到剪贴板");
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    Store.removeFavorite(PagesActivity.this, idx);
                    toast("已删除收藏");
                    list.removeAllViews();
                    fillFavorites();
                    return true;
                }
            });
            list.addView(card);
        }
    }

    /* ---------- 创作记录 ---------- */

    private void fillRecords() {
        JSONArray arr = Store.records(this);
        if (arr.length() == 0) { empty("还没有创作记录，去「创建」里试试 AI 生图 / 帮我写作"); return; }
        String curGroup = null;
        for (int i = arr.length() - 1; i >= 0; i--) {
            try {
                org.json.JSONObject o = arr.getJSONObject(i);
                String grp = toolOf(o.optString("title"));
                if (curGroup == null || !curGroup.equals(grp)) {
                    curGroup = grp;
                    int cnt = 0;
                    for (int k = 0; k < arr.length(); k++) {
                        try { if (grp.equals(toolOf(arr.getJSONObject(k).optString("title")))) cnt++; }
                        catch (Exception ignored) { }
                    }
                    TextView gh = Ui.text(this, grp + " · " + cnt + " 条", 12, Ui.textHint(this), false);
                    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    glp.topMargin = Ui.dp(this, 12);
                    glp.bottomMargin = Ui.dp(this, 6);
                    glp.leftMargin = Ui.dp(this, 4);
                    gh.setLayoutParams(glp);
                    list.addView(gh);
                }
                LinearLayout card = card();
                TextView t = Ui.text(this, o.optString("title"), 14, Ui.textMain(this), true);
                card.addView(t);
                TextView body = Ui.text(this, o.optString("body"), 12, Ui.textSub(this), false);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                blp.topMargin = Ui.dp(this, 6);
                body.setLayoutParams(blp);
                card.addView(body);
                TextView time = Ui.text(this, o.optString("time"), 11, Ui.textHint(this), false);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = Ui.dp(this, 6);
                time.setLayoutParams(tlp);
                card.addView(time);

                final String title = o.optString("title");
                final String bodyText = o.optString("body");
                LinearLayout ops = Ui.row(this);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                olp.topMargin = Ui.dp(this, 10);
                ops.setLayoutParams(olp);
                TextView again = Ui.text(this, "再生成一遍", 12, Ui.BRAND, true);
                again.setPadding(0, Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4));
                again.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        // 把原提示词带回创作工具页，直接重跑
                        String tool = "帮我写作";
                        String prompt = title;
                        int sep = title.indexOf("：");
                        if (sep > 0) {
                            tool = title.substring(0, sep);
                            prompt = title.substring(sep + 1);
                        }
                        Intent it = new Intent(PagesActivity.this, ToolActivity.class);
                        it.putExtra("tool", tool);
                        it.putExtra("prompt", prompt);
                        startActivity(it);
                    }
                });
                ops.addView(again);
                TextView copy = Ui.text(this, "复制正文", 12, Ui.textSub(this), false);
                copy.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
                copy.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("record", bodyText));
                        toast("已复制正文");
                    }
                });
                ops.addView(copy);
                card.addView(ops);
                list.addView(card);
            } catch (Exception ignored) { }
        }
    }

    /* ---------- 安装与更新 ---------- */

    private void fillInstall() {
        LinearLayout c1 = card();
        c1.addView(Ui.text(this, "为什么最后一步要你点一下", 14, Ui.textMain(this), true));
        TextView d1 = Ui.text(this, "系统安装器（尤其荣耀/华为/小米）在装非应用商店的包时，会强制弹一次"
                + "「是否安装」确认，这一步属于系统权限范围，应用无法代按。", 12, Ui.textSub(this), false);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.topMargin = Ui.dp(this, 6);
        d1.setLayoutParams(lp1);
        c1.addView(d1);
        list.addView(c1);

        String[][] steps = {
                {"1", "确保「允许安装未知应用」已开启", "点下方按钮跳到系统设置，为语舟打开这一项"},
                {"2", "下载完成后点「安装」", "安装器会显示「外部来源应用」，点右上角继续"},
                {"3", "确认指纹或密码", "这一步只有你本人能做，也无法被脚本代替"},
                {"4", "装完直接打开", "数据会保留，会话与收藏不受影响"},
        };
        for (String[] s : steps) {
            LinearLayout c = card();
            LinearLayout row = Ui.row(this);
            TextView num = Ui.text(this, s[0], 13, 0xFFFFFFFF, true);
            num.setGravity(Gravity.CENTER);
            num.setBackground(Ui.round(Ui.BRAND, Ui.dp(this, 11)));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
            nlp.rightMargin = Ui.dp(this, 10);
            num.setLayoutParams(nlp);
            row.addView(num);
            row.addView(Ui.text(this, s[1], 14, Ui.textMain(this), true));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            row.setLayoutParams(rlp);
            c.addView(row);
            TextView b = Ui.text(this, s[2], 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 6);
            blp.leftMargin = Ui.dp(this, 32);
            b.setLayoutParams(blp);
            c.addView(b);
            list.addView(c);
        }

        LinearLayout btn1 = card();
        btn1.setGravity(Gravity.CENTER);
        btn1.addView(Ui.text(this, "打开安装权限设置", 13, Ui.BRAND, true));
        btn1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                    i.setData(android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Throwable e) {
                    toast("请在 系统设置 → 应用 → 语舟 → 允许安装未知应用 里手动开启");
                }
            }
        });
        list.addView(btn1);

        LinearLayout btn2 = card();
        btn2.setGravity(Gravity.CENTER);
        btn2.addView(Ui.text(this, "检查更新", 13, Ui.BRAND, true));
        btn2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Update.checkManual(PagesActivity.this); }
        });
        list.addView(btn2);

        LinearLayout info = card();
        info.addView(Ui.text(this, "当前版本", 12, Ui.textSub(this), false));
        info.addView(Ui.text(this, Update.localName(this) + "（code " + Update.localCode(this) + "）",
                14, Ui.textMain(this), true));
        list.addView(info);
    }

    /* ---------- 提示词库 ---------- */

    private void newPromptDialog() {
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("标题，例如：翻译语气调整");
        et.setSingleLine(true);
        box.addView(et);
        final android.widget.EditText eb = new android.widget.EditText(this);
        eb.setHint("提示词正文");
        eb.setMinLines(3);
        eb.setGravity(android.view.Gravity.TOP);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 8);
        eb.setLayoutParams(blp);
        box.addView(eb);
        new android.app.AlertDialog.Builder(this)
                .setTitle("新建提示词")
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        String t = et.getText().toString().trim();
                        String b = eb.getText().toString().trim();
                        if (t.length() == 0 || b.length() == 0) { toast("标题和正文都要填"); return; }
                        Store.addPrompt(PagesActivity.this, t, b);
                        recreate();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
    private void fillPrompts() {
        TextView tip = Ui.text(this, "点卡片复制提示词，喜欢的长按收藏", 12, Ui.textHint(this), false);
        tip.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 10));
        list.addView(tip);

        TextView add = Ui.text(this, "＋ 新建提示词", 12, Ui.BRAND, true);
        add.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 22), Ui.dp(this, 14)));
        add.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = Ui.dp(this, 4);
        alp.bottomMargin = Ui.dp(this, 8);
        add.setLayoutParams(alp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { newPromptDialog(); }
        });
        list.addView(add);

        // 我自己加的提示词
        final org.json.JSONArray mine = Store.prompts(this);
        if (mine.length() > 0) {
            TextView h = Ui.text(this, "我的提示词", 12, Ui.textHint(this), false);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = Ui.dp(this, 6);
            hlp.bottomMargin = Ui.dp(this, 6);
            hlp.leftMargin = Ui.dp(this, 4);
            h.setLayoutParams(hlp);
            list.addView(h);
            for (int i = 0; i < mine.length(); i++) {
                try {
                    final org.json.JSONObject o = mine.getJSONObject(i);
                    final int idx = i;
                    final String title = o.optString("title", "未命名");
                    final String body = o.optString("body", "");
                    LinearLayout card = card();
                    card.addView(Ui.text(this, title, 14, Ui.textMain(this), true));
                    TextView bc = Ui.text(this, body, 12, Ui.textSub(this), false);
                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    blp.topMargin = Ui.dp(this, 6);
                    bc.setLayoutParams(blp);
                    card.addView(bc);
                    card.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("prompt", body));
                            toast("已复制提示词");
                        }
                    });
                    card.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override public boolean onLongClick(View v) {
                            new android.app.AlertDialog.Builder(PagesActivity.this)
                                    .setTitle("删除「" + title + "」？")
                                    .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                                        @Override public void onClick(android.content.DialogInterface d, int w) {
                                            Store.deletePrompt(PagesActivity.this, idx);
                                            recreate();
                                        }
                                    })
                                    .setNegativeButton("取消", null).show();
                            return true;
                        }
                    });
                    list.addView(card);
                } catch (Exception ignored) { }
            }
        }

        String[][] data = {
                {"✍️ 写作", "公众号开头", "写一段公众号文章开头，主题是「{主题}」，200 字内，语气轻松，有一个让人想读下去的钩子"},
                {"✍️ 写作", "小红书种草", "写一篇小红书笔记，产品是{产品}，包含 3 个使用场景、1 个真实缺点，结尾带 5 个话题标签"},
                {"✍️ 写作", "周报生成", "把下面这些碎片信息整理成一份周报：{要点}。要求分「本周完成 / 数据表现 / 下周计划」，每项 2 句"},
                {"📚 学习", "概念讲清", "用高中生能懂的话讲清「{概念}」，先给 1 个生活类比，再给公式/定义，最后出 1 道自测题"},
                {"📚 学习", "英语陪练", "你是我的英语口语搭子，用英文和我聊「{话题}」，每句不超过 12 个单词，我说错时用括号纠正我"},
                {"💼 工作", "邮件回复", "客户发来这样一封邮件：{原文}。帮我写一封回复，态度专业但不卑微，先解决对方三个问题"},
                {"💼 工作", "会议纪要", "把这段会议录音转写整理成纪要：{文字}。输出「结论 / 待办（负责人 + 截止）/ 风险」三部分"},
                {"💻 编程", "代码解释", "逐行解释这段代码做了什么：{代码}。指出可能的坑，并给出更稳妥的写法"},
                {"💻 编程", "报错排查", "报错信息：{报错}。环境：{环境}。按可能性从高到低给排查步骤，每步给一条可执行命令"},
                {"🎨 生图", "写实人像", "一位{年龄}的{性别}在{场景}，自然光，35mm 镜头，浅景深，皮肤质感真实，背景轻微虚化"},
                {"🎨 生图", "电商主图", "{产品}放在{材质}台面上，柔光箱打光，纯白背景，构图居中，产品占画面 70%，高清细节"},
                {"🧠 思考", "反向论证", "我打算做「{决策}」。请先列出反对这个决定的 5 条最强理由，再给出一条能验证它们的低成本实验"},
        };
        String curCat = null;
        for (final String[] d : data) {
            if (curCat == null || !curCat.equals(d[0])) {
                curCat = d[0];
                TextView h = Ui.text(this, d[0], 12, Ui.textHint(this), false);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hlp.topMargin = Ui.dp(this, 12);
                hlp.bottomMargin = Ui.dp(this, 6);
                hlp.leftMargin = Ui.dp(this, 4);
                h.setLayoutParams(hlp);
                list.addView(h);
            }
            LinearLayout card = card();
            card.addView(Ui.text(this, d[1], 14, Ui.textMain(this), true));
            TextView body = Ui.text(this, d[2], 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 6);
            body.setLayoutParams(blp);
            card.addView(body);
            TextView op = Ui.text(this, "点击复制", 11, Ui.BRAND, false);
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            olp.topMargin = Ui.dp(this, 8);
            op.setLayoutParams(olp);
            card.addView(op);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("prompt", d[2]));
                    toast("已复制提示词");
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    Store.addFavorite(PagesActivity.this, d[2]);
                    toast("已收藏到「我的收藏」");
                    return true;
                }
            });
            list.addView(card);
        }
    }

    /* ---------- 我的智能体 ---------- */

    /** 记录标题里的工具名（全角冒号前） */
    private String toolOf(String title) {
        if (title == null) return "其他";
        int sep = title.indexOf("：");
        return sep > 0 ? title.substring(0, sep) : "其他";
    }

    private void fillAgents() {
        LinearLayout add = card();
        TextView addT = Ui.text(this, "＋ 创建我的智能体", 14, Ui.BRAND, true);
        add.setGravity(Gravity.CENTER);
        add.addView(addT);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(PagesActivity.this, AgentEditorActivity.class));
            }
        });
        list.addView(add);

        JSONArray arr = Store.agents(this);
        if (arr.length() == 0) { empty("还没有自建智能体"); return; }
        for (int i = 0; i < arr.length(); i++) {
            try {
                org.json.JSONObject o = arr.getJSONObject(i);
                final int idx = i;
                final String name = o.optString("name");
                final String persona0 = o.optString("persona");
                LinearLayout card = card();
                LinearLayout row = Ui.row(this);
                AvatarView av = new AvatarView(this);
                av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
                av.config(name, 1, Ui.BRAND, Ui.MINT);
                row.addView(av);
                TextView t = Ui.text(this, name, 14, Ui.textMain(this), true);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = Ui.dp(this, 10);
                t.setLayoutParams(tlp);
                row.addView(t);
                TextView go = Ui.text(this, "对话 ›", 12, Ui.BRAND, false);
                row.addView(go);
                card.addView(row);
                TextView persona = Ui.text(this, o.optString("persona"), 11, Ui.textSub(this), false);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                plp.topMargin = Ui.dp(this, 8);
                persona.setMaxLines(2);
                persona.setLayoutParams(plp);
                card.addView(persona);
                card.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Store.Session s = Store.addSession(PagesActivity.this, name, "自建智能体", Ui.BRAND);
                        Intent i = new Intent(PagesActivity.this, ChatActivity.class);
                        i.putExtra("name", name);
                        i.putExtra("sid", s.id);
                        startActivity(i);
                    }
                });
                card.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) {
                        String[] ops = {"编辑名称与人设", "删除这个智能体"};
                        new android.app.AlertDialog.Builder(PagesActivity.this)
                                .setItems(ops, new android.content.DialogInterface.OnClickListener() {
                                    @Override public void onClick(android.content.DialogInterface d, int w) {
                                        if (w == 0) editAgentDialog(idx, name, persona0);
                                        else confirmDeleteAgent(idx, name);
                                    }
                                }).show();
                        return true;
                    }
                });
                list.addView(card);
            } catch (Exception ignored) { }
        }
    }

    /* ---------- 通知 ---------- */

    /** 编辑智能体：名称 + 人设，一个对话框里两行输入 */
    private void editAgentDialog(final int idx, final String name, final String persona) {
        LinearLayout box = Ui.column(this);
        int p = Ui.dp(this, 18);
        box.setPadding(p, Ui.dp(this, 8), p, 0);

        final EditText nameInput = new EditText(this);
        nameInput.setText(name);
        nameInput.setTextColor(Ui.textMain(this));
        nameInput.setHintTextColor(Ui.textHint(this));
        nameInput.setTextSize(14);
        nameInput.setSingleLine(true);
        box.addView(nameInput);

        final EditText personaInput = new EditText(this);
        personaInput.setText(persona);
        personaInput.setTextColor(Ui.textMain(this));
        personaInput.setHintTextColor(Ui.textHint(this));
        personaInput.setTextSize(13);
        personaInput.setMinLines(3);
        personaInput.setGravity(Gravity.TOP);
        box.addView(personaInput);

        new android.app.AlertDialog.Builder(this)
                .setTitle("编辑智能体")
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        String n = nameInput.getText().toString().trim();
                        String per = personaInput.getText().toString().trim();
                        if (n.length() == 0) { toast("名称不能为空"); return; }
                        Store.updateAgent(PagesActivity.this, idx, n, per);
                        toast("已保存");
                        list.removeAllViews();
                        fillAgents();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmDeleteAgent(final int idx, final String name) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("删除智能体")
                .setMessage("确定删除「" + name + "」吗？已存在的会话不会被删除。")
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        Store.deleteAgent(PagesActivity.this, idx);
                        toast("已删除");
                        list.removeAllViews();
                        fillAgents();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void fillNotices() {
        TextView mark = Ui.text(this, "全部标记为已读", 12, Ui.BRAND, false);
        mark.setGravity(Gravity.RIGHT);
        mark.setPadding(0, 0, Ui.dp(this, 6), Ui.dp(this, 6));
        mark.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.markNoticesRead(PagesActivity.this);
                toast("已全部标记为已读");
                recreate();
            }
        });
        list.addView(mark);

        for (Store.Notice n : Store.notices(this)) {
            LinearLayout card = card();
            LinearLayout row = Ui.row(this);
            View dot = new View(this);
            dot.setBackground(Ui.round(n.read ? 0xFFD8DCE6 : Ui.BRAND, Ui.dp(this, 5)));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 10), Ui.dp(this, 10));
            dlp.rightMargin = Ui.dp(this, 8);
            dot.setLayoutParams(dlp);
            row.addView(dot);
            TextView t = Ui.text(this, n.title, 14, Ui.textMain(this), true);
            row.addView(t);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            row.setLayoutParams(rlp);
            card.addView(row);
            TextView body = Ui.text(this, n.body, 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 6);
            body.setLayoutParams(blp);
            card.addView(body);
            TextView time = Ui.text(this, n.time, 11, Ui.textHint(this), false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(this, 6);
            time.setLayoutParams(tlp);
            card.addView(time);
            list.addView(card);
        }
    }

    /* ---------- 帮助 / 关于 / 用量 ---------- */

    private void fillHelp() {
        String[][] qa = {
                {"怎么换成真模型？", "打开「我的 → 设置 → 模型接口」，填 Base URL、Model、API Key（任意 OpenAI 兼容服务），回聊天页即可流式输出。"},
                {"没有网络能用吗？", "可以，未配置接口时使用本地预设回复，界面与交互全部可用。"},
                {"消息会丢吗？", "会话与消息存在本机 SharedPreferences，卸载或清缓存会清空。"},
                {"怎么导出内容？", "长按消息可复制；收藏的内容在「我的收藏」里可再次复制。"},
                {"深色模式在哪里开？", "设置页第一项，切换后立即生效。"},
        };
        for (String[] pair : qa) {
            LinearLayout card = card();
            TextView q = Ui.text(this, pair[0], 14, Ui.textMain(this), true);
            card.addView(q);
            TextView a = Ui.text(this, pair[1], 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Ui.dp(this, 6);
            a.setLayoutParams(alp);
            card.addView(a);
            list.addView(card);
        }
    }

    private void fillUsage() {
        int tokens = Store.usedTokens(this);
        LinearLayout card = card();
        card.addView(Ui.text(this, "本月已用", 13, Ui.textSub(this), false));
        TextView big = Ui.text(this, String.valueOf(tokens), 26, Ui.textMain(this), true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 6);
        big.setLayoutParams(blp);
        card.addView(big);
        TextView unit = Ui.text(this, "字符（本地估算）· 额度 100,000", 11, Ui.textHint(this), false);
        card.addView(unit);
        list.addView(card);

        // 本地真实统计
        java.util.List<Store.Session> sessions = Store.sessions(this);
        int msgs = 0;
        for (Store.Session s : sessions) msgs += Store.messages(this, s.id).size();
        int favs = Store.favorites(this).length();
        int agents = Store.agents(this).length();
        int records = Store.records(this).length();

        LinearLayout stat = card();
        stat.addView(Ui.text(this, "本地数据", 13, Ui.textSub(this), false));
        String[][] rows = {
                {"会话", String.valueOf(sessions.size())},
                {"消息", String.valueOf(msgs)},
                {"收藏", String.valueOf(favs)},
                {"智能体", String.valueOf(agents)},
                {"创作记录", String.valueOf(records)},
        };
        for (String[] r : rows) {
            LinearLayout line = Ui.row(this);
            line.setPadding(0, Ui.dp(this, 8), 0, 0);
            TextView k = Ui.text(this, r[0], 13, Ui.textMain(this), false);
            k.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            line.addView(k);
            line.addView(Ui.text(this, r[1], 13, Ui.textSub(this), false));
            stat.addView(line);
        }
        list.addView(stat);

        LinearLayout card2 = card();
        card2.addView(Ui.text(this, "当前套餐", 13, Ui.textSub(this), false));
        card2.addView(Ui.text(this, "本地版 · 无会员与内购", 15, Ui.textMain(this), true));
        list.addView(card2);

        LinearLayout card3 = card();
        card3.setGravity(Gravity.CENTER);
        TextView reset = Ui.text(this, "重置用量统计", 13, Ui.BRAND, true);
        card3.addView(reset);
        card3.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSharedPreferences("yuzhou", MODE_PRIVATE).edit().putInt("usedTokens", 0).apply();
                toast("用量统计已清零");
                recreate();
            }
        });
        list.addView(card3);
    }

    /* ---------- 会话归档 ---------- */

    private void fillArchive() {
        java.util.List<Store.Session> arr = Store.archivedSessions(this);
        if (arr.isEmpty()) { empty("没有归档的会话。在对话列表长按会话即可归档。"); return; }
        for (final Store.Session s : arr) {
            LinearLayout card = card();
            LinearLayout row = Ui.row(this);
            AvatarView av = new AvatarView(this);
            av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
            av.config(s.name, 1, s.color, Ui.alphaColor(s.color, 190));
            row.addView(av);
            LinearLayout col = Ui.column(this);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = Ui.dp(this, 10);
            col.setLayoutParams(clp);
            col.addView(Ui.text(this, s.name, 14, Ui.textMain(this), true));
            col.addView(Ui.text(this, s.desc, 12, Ui.textSub(this), false));
            row.addView(col);
            card.addView(row);
            TextView back = Ui.text(this, "恢复会话", 12, Ui.BRAND, true);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 8);
            back.setLayoutParams(blp);
            back.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Store.setArchived(PagesActivity.this, s.id, false);
                    toast("已恢复");
                    list.removeAllViews();
                    fillArchive();
                }
            });
            card.addView(back);
            list.addView(card);
        }
    }

    /* ---------- 账号与安全 ---------- */

    private void fillAccount() {
        LinearLayout card = card();
        card.addView(Ui.text(this, "账号", 13, Ui.textSub(this), false));
        card.addView(Ui.text(this, "语舟用户 8823", 15, Ui.textMain(this), true));
        TextView id = Ui.text(this, "ID: yuzhou_8823 · 本机登录", 12, Ui.textSub(this), false);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = Ui.dp(this, 6);
        id.setLayoutParams(ilp);
        card.addView(id);
        list.addView(card);

        LinearLayout sec = card();
        sec.addView(Ui.text(this, "安全", 13, Ui.textSub(this), false));
        String[] tips = {"消息与收藏只保存在本机，不上传服务器",
                "接口 Key 保存在本机配置，可用「清除 Key」随时删除",
                "安装包校验 MD5 后才安装，拒绝被篡改的包"};
        for (String t : tips) {
            TextView tv = Ui.text(this, "· " + t, 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 6);
            tv.setLayoutParams(lp);
            sec.addView(tv);
        }
        list.addView(sec);

        LinearLayout ops = card();
        ops.setGravity(Gravity.CENTER);
        TextView clearKey = Ui.text(this, "清除接口 Key", 13, Ui.BRAND, true);
        ops.addView(clearKey);
        ops.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new android.app.AlertDialog.Builder(PagesActivity.this)
                        .setTitle("清除接口 Key")
                        .setMessage("清除后需要重新填写才能使用在线对话，本地记录不受影响。")
                        .setPositiveButton("清除", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                Store.setApiKey(PagesActivity.this, "");
                                toast("已清除接口 Key");
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        list.addView(ops);

        LinearLayout logout = card();
        logout.setGravity(Gravity.CENTER);
        TextView out = Ui.text(this, "退出登录", 13, 0xFFE0555A, true);
        logout.addView(out);
        logout.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new android.app.AlertDialog.Builder(PagesActivity.this)
                        .setTitle("退出登录")
                        .setMessage("退出后回到登录页；本机聊天记录会保留。")
                        .setPositiveButton("退出", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                android.content.SharedPreferences sp =
                                        getSharedPreferences("doubao.store", MODE_PRIVATE);
                                sp.edit().putBoolean("loggedIn", false).apply();
                                startActivity(new Intent(PagesActivity.this, LoginActivity.class));
                                finish();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        list.addView(logout);

        LinearLayout exp = card();
        exp.setGravity(Gravity.CENTER);
        exp.addView(Ui.text(this, "导出本地数据（JSON）", 13, Ui.BRAND, true));
        exp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportData(); }
        });
        list.addView(exp);

        LinearLayout imp = card();
        imp.setGravity(Gravity.CENTER);
        imp.addView(Ui.text(this, "从导出文件恢复", 13, Ui.textSub(this), true));
        imp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { importData(); }
        });
        list.addView(imp);
    }

    /** 读 yuzhou-export.json，恢复会话/收藏/智能体/记录（不清空现有） */
    private void importData() {
        java.io.File dir = getExternalFilesDir(null);
        if (dir == null) dir = getFilesDir();
        java.io.File f = new java.io.File(dir, "yuzhou-export.json");
        if (!f.exists()) { toast("没找到导出文件：yuzhou-export.json"); return; }
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.io.FileInputStream fis = new java.io.FileInputStream(f);
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
            fis.close();
            final org.json.JSONObject root = new org.json.JSONObject(bos.toString("UTF-8"));
            new android.app.AlertDialog.Builder(this)
                    .setTitle("从导出文件恢复")
                    .setMessage("将把文件里的会话、收藏、智能体、创作记录合并进本机（现有数据不会被删除）。")
                    .setPositiveButton("开始恢复", new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            int a = Store.importData(PagesActivity.this, root);
                            toast("恢复完成：新增 " + a + " 条目");
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Exception e) {
            toast("恢复失败：" + e.getMessage());
        }
    }

    /** 把会话、收藏、智能体、创作记录导出成 JSON 文件并调起分享 */
    private void exportData() {
        try {
            org.json.JSONObject root = new org.json.JSONObject();
            root.put("exportedAt", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    java.util.Locale.CHINA).format(new java.util.Date()));
            root.put("version", Update.localName(this));
            org.json.JSONArray ss = new org.json.JSONArray();
            for (Store.Session s : Store.sessions(this)) {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("id", s.id);
                o.put("name", s.name);
                o.put("desc", s.desc);
                o.put("archived", s.archived);
                org.json.JSONArray msgs = new org.json.JSONArray();
                for (Store.Msg m : Store.messages(this, s.id)) {
                    org.json.JSONObject mo = new org.json.JSONObject();
                    mo.put("role", m.role);
                    mo.put("text", m.text);
                    msgs.put(mo);
                }
                o.put("messages", msgs);
                ss.put(o);
            }
            root.put("sessions", ss);
            root.put("favorites", Store.favorites(this));
            root.put("agents", Store.agents(this));
            root.put("records", Store.records(this));

            String json = root.toString(2);
            java.io.File dir = getExternalFilesDir(null);
            if (dir == null) dir = getFilesDir();
            java.io.File f = new java.io.File(dir, "yuzhou-export.json");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(json.getBytes("UTF-8"));
            fos.close();
            toast("已导出到 " + f.getAbsolutePath());
        } catch (Exception e) {
            toast("导出失败：" + e.getMessage());
        }
    }
    private void fillAbout() {
        LinearLayout card = card();
        AvatarView av = new AvatarView(this);
        av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));
        av.config("语舟", 0, Ui.BRAND, Ui.MINT);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                Ui.dp(this, 64), Ui.dp(this, 64));
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        av.setLayoutParams(alp);
        card.addView(av);
        TextView name = Ui.text(this, "语舟", 16, Ui.textMain(this), true);
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 10);
        name.setLayoutParams(nlp);
        card.addView(name);
        TextView ver = Ui.text(this, "版本 " + Update.localName(this)
                + "（code " + Update.localCode(this) + "）", 12, Ui.textSub(this), false);
        ver.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(ver);
        TextView ver2 = Ui.text(this, "原生 Android · 单包 100KB 级 · 本地存储不上传", 11, Ui.textHint(this), false);
        ver2.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams v2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        v2lp.topMargin = Ui.dp(this, 4);
        ver2.setLayoutParams(v2lp);
        card.addView(ver2);

        // 检查更新并入关于页
        TextView upd = Ui.text(this, "检查更新", 13, Ui.BRAND, true);
        upd.setGravity(Gravity.CENTER);
        upd.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(upd);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Update.checkManual(PagesActivity.this); }
        });
        list.addView(card);

        String[][] rows = {
                {"用户协议", "演示版：仅用于界面与交互学习"},
                {"隐私政策", "本应用不采集通讯录/位置；数据默认留在本机"},
                {"开源许可", "Android framework API + 自绘矢量图标"},
        };
        for (String[] r : rows) {
            LinearLayout c = card();
            c.addView(Ui.text(this, r[0], 14, Ui.textMain(this), true));
            c.addView(Ui.text(this, r[1], 12, Ui.textSub(this), false));
            list.addView(c);
        }

    }

    /* ---------- 反馈 ---------- */

    private void fillFeedback() {
        LinearLayout card = card();
        card.addView(Ui.text(this, "问题描述", 13, Ui.textSub(this), false));
        final EditText e = new EditText(this);
        e.setHint("说说遇到什么问题、希望加什么功能…");
        e.setHintTextColor(Ui.textHint(this));
        e.setTextColor(Ui.textMain(this));
        e.setMinLines(4);
        e.setGravity(Gravity.TOP);
        e.setBackground(null);
        e.setTextSize(13);
        card.addView(e);
        list.addView(card);

        final EditText contact = new EditText(this);
        contact.setHint("联系方式（选填）");
        contact.setHintTextColor(Ui.textHint(this));
        contact.setTextColor(Ui.textMain(this));
        contact.setSingleLine(true);
        contact.setInputType(InputType.TYPE_CLASS_TEXT);
        contact.setBackground(null);
        contact.setTextSize(13);
        LinearLayout card2 = card();
        card2.addView(contact);
        list.addView(card2);

        LinearLayout submit = card();
        submit.setGravity(Gravity.CENTER);
        TextView st = Ui.text(this, "提交反馈", 14, 0xFFFFFFFF, true);
        submit.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 14)));
        submit.addView(st);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String text = e.getText().toString().trim();
                if (text.length() < 5) { toast("描述太短了，再多写几句吧"); return; }
                Store.addRecord(PagesActivity.this, "反馈：" + text.substring(0, Math.min(14, text.length())), text);
                toast("已提交，感谢反馈（本地保存）");
                finish();
            }
        });
        list.addView(submit);
    }

    /* ---------- 复用 ---------- */

    private LinearLayout card() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.card(this, 14));
        Ui.elevate(c, this, 1f);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 10);
        c.setLayoutParams(lp);
        return c;
    }

    private void empty(String text) {
        TextView t = Ui.text(this, text, 13, Ui.textHint(this), false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 40), 0, 0);
        list.addView(t);
    }
}



