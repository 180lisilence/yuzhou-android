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
        for (int i = arr.length() - 1; i >= 0; i--) {
            try {
                org.json.JSONObject o = arr.getJSONObject(i);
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

    /* ---------- 我的智能体 ---------- */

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
                av.config(name, 1, Ui.BRAND, 0xFF7E93FF);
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
        av.config("语舟", 0, Ui.BRAND, 0xFF7E93FF);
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

        // 版本历史
        TextView histTitle = Ui.text(this, "版本历史", 13, Ui.textSub(this), false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 8);
        hlp.bottomMargin = Ui.dp(this, 6);
        hlp.leftMargin = Ui.dp(this, 4);
        histTitle.setLayoutParams(hlp);
        list.addView(histTitle);

        String[][] changelog = {
                {"1.13.0", "发现页工具卡横滑 · 推荐卡留白 · 列表时间对齐 · 检查更新并入关于 · 点击涟漪与转场"},
                {"1.12.0", "去豆包化（ID/头像）· 创建图标换魔法棒 · 发现页搜索条 · 菜单图标"},
                {"1.11.1", "音乐生成 / 视频生成 / PPT 生成 · 语音通话页 · 用量统计真实数据"},
                {"1.9.0", "图片发送与大图预览 · 智能体编辑/删除 · 接口连通性测试 · 升级后更新日志 · 清缓存分级 · 退出确认"},
                {"1.8.0", "消息删除 / 重新生成 / 失败重试 · 主题跟随系统 · 更新红点与断点续传 · 崩溃日志"},
                {"1.7.0", "包名迁移为 com.yuzhou.app · 自有服务器更新通道"},
                {"1.6.0", "品牌改名为「语舟」· 更新服务器切到 8081"},
                {"1.5.0", "应用内检查更新 + 下载安装闭环"},
                {"1.4.0", "流式输出 · 停止生成 · 语音输入 · 长按菜单"},
        };
        for (String[] v : changelog) {
            LinearLayout c = card();
            LinearLayout row = Ui.row(this);
            TextView tag = Ui.text(this, "v" + v[0], 13, Ui.BRAND, true);
            row.addView(tag);
            if (("v" + v[0]).equals("v" + Update.localName(this))) {
                TextView cur = Ui.text(this, "当前", 11, Ui.textSub(this), false);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.leftMargin = Ui.dp(this, 6);
                cur.setLayoutParams(clp);
                row.addView(cur);
            }
            c.addView(row);
            TextView body = Ui.text(this, v[1], 12, Ui.textSub(this), false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 6);
            body.setLayoutParams(blp);
            c.addView(body);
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



