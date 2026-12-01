package com.yuzhou.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 搜索页：搜会话 + 搜智能体 */
public class SearchActivity extends BaseActivity {

    private LinearLayout results;
    private EditText input;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));

        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Ui.cardBg(this));
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        Ui.elevate(bar, this, 2f);

        TextView cancel = Ui.text(this, "取消", 13, Ui.textSub(this), false);
        cancel.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        LinearLayout box = Ui.row(this);
        box.setBackground(Ui.round(Ui.chipBg(this), Ui.dp(this, 18)));
        box.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f);
        blp.rightMargin = Ui.dp(this, 8);
        box.setLayoutParams(blp);

        input = new EditText(this);
        input.setHint("搜索会话、智能体");
        input.setHintTextColor(Ui.textHint(this));
        input.setTextColor(Ui.textMain(this));
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setBackground(null);
        input.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        box.addView(input);

        bar.addView(box);
        bar.addView(cancel);
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        results = Ui.column(this);
        results.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 24));
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { query(s.toString().trim()); }
        });
        query("");
    }

    private void query(String q) {
        results.removeAllViews();
        List<Store.Session> all = Store.sessions(this);
        List<Store.Session> hits = new ArrayList<>();
        for (Store.Session s : all) {
            if (q.length() == 0 || s.name.contains(q) || s.desc.contains(q)) hits.add(s);
        }
        if (hits.isEmpty() && q.length() == 0) {
            TextView t = Ui.text(this, "输入关键词开始搜索（支持消息正文）", 13, Ui.textHint(this), false);
            results.addView(t);
            return;
        }
        if (!hits.isEmpty()) {
        results.addView(head("对话（" + hits.size() + "）"));
        for (final Store.Session s : hits) {
            LinearLayout card = Ui.column(this);
            card.setBackground(Ui.card(this, 14));
            Ui.elevate(card, this, 1f);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(this, 8);
            card.setLayoutParams(lp);
            TextView nm = Ui.text(this, s.name, 14, Ui.textMain(this), true);
            nm.setText(hl(s.name, q));
            card.addView(nm);
            TextView dsc = Ui.text(this, s.desc, 12, Ui.textSub(this), false);
            dsc.setText(hl(s.desc, q));
            card.addView(dsc);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(SearchActivity.this, ChatActivity.class);
                    i.putExtra("name", s.name);
                    i.putExtra("sid", s.id);
                    startActivity(i);
                }
            });
            results.addView(card);
        }
        }

        int found = hits.size();
        // 消息正文
        if (q.length() > 0) {
            int n = 0;
            LinearLayout msgs = Ui.column(this);
            for (final Store.Session s : all) {
                List<Store.Msg> list = Store.messages(this, s.id);
                for (int i = 0; i < list.size(); i++) {
                    final Store.Msg m = list.get(i);
                    if (m.text == null || !m.text.toLowerCase().contains(q.toLowerCase())) continue;
                    if (n == 0) results.addView(head("消息"));
                    n++;
                    if (n > 40) break;
                    LinearLayout row = Ui.column(this);
                    row.setBackground(Ui.card(this, 14));
                    Ui.elevate(row, this, 1f);
                    row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = Ui.dp(this, 8);
                    row.setLayoutParams(lp);
                    TextView who = Ui.text(this, ("user".equals(m.role) ? "我" : "AI") + " · " + s.name,
                            11, Ui.textHint(this), false);
                    row.addView(who);
                    TextView body = Ui.text(this, snippet(m.text, q), 13, Ui.textMain(this), false);
                    body.setText(hl(snippet(m.text, q), q));
                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    blp.topMargin = Ui.dp(this, 4);
                    body.setLayoutParams(blp);
                    row.addView(body);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Intent i = new Intent(SearchActivity.this, ChatActivity.class);
                            i.putExtra("name", s.name);
                            i.putExtra("sid", s.id);
                            startActivity(i);
                        }
                    });
                    msgs.addView(row);
                }
            }
            if (n > 0) {
                results.addView(msgs);
                results.addView(head("共 " + n + " 条消息命中"));
                found += n;
            }
        }

        results.addView(head("智能体"));
        String[] agents = {"语舟", "英语学习助手", "全能写作助手", "每日星座", "情感建议", "AI 图片生成"};
        for (final String a : agents) {
            if (q.length() > 0 && !a.contains(q)) continue;
            LinearLayout row = Ui.row(this);
            row.setBackground(Ui.card(this, 14));
            Ui.elevate(row, this, 1f);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(this, 8);
            row.setLayoutParams(lp);
            AvatarView av = new AvatarView(this);
            av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
            av.config(a, 0, Ui.BRAND, 0xFF7E93FF);
            row.addView(av);
            TextView t = Ui.text(this, a, 14, Ui.textMain(this), false);
            t.setText(hl(a, q));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = Ui.dp(this, 10);
            t.setLayoutParams(tlp);
            row.addView(t);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(SearchActivity.this, AgentDetailActivity.class);
                    i.putExtra("name", a);
                    startActivity(i);
                }
            });
            results.addView(row);
            found++;
        }
        if (q.length() > 0 && found == 0) {
            TextView t = Ui.text(this, "没有找到「" + q + "」相关内容", 13, Ui.textHint(this), false);
            results.addView(t);
        }
    }

    /** 命中处前后截取，最多 60 字 */
    private String snippet(String text, String q) {
        if (text == null) return "";
        if (q == null || q.length() == 0) return text;
        int at = text.toLowerCase().indexOf(q.toLowerCase());
        if (at < 0) return text.length() > 60 ? text.substring(0, 60) + "…" : text;
        int from = Math.max(0, at - 16);
        int to = Math.min(text.length(), at + q.length() + 34);
        String s = text.substring(from, to).replace('\n', ' ');
        return (from > 0 ? "…" : "") + s + (to < text.length() ? "…" : "");
    }

    /** 关键词高亮 */
    private android.text.SpannableStringBuilder hl(String text, String q) {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(text == null ? "" : text);
        if (q == null || q.length() == 0) return sb;
        String lower = sb.toString().toLowerCase();
        String ql = q.toLowerCase();
        int from = 0;
        while (true) {
            int at = lower.indexOf(ql, from);
            if (at < 0) break;
            sb.setSpan(new android.text.style.BackgroundColorSpan(Ui.alphaColor(Ui.BRAND, 60)),
                    at, at + q.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                    at, at + q.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            from = at + q.length();
            if (from >= sb.length()) break;
        }
        return sb;
    }

    private TextView head(String s) {
        TextView t = Ui.text(this, s, 12, Ui.textHint(this), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        lp.bottomMargin = Ui.dp(this, 6);
        t.setLayoutParams(lp);
        return t;
    }
}

