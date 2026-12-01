package com.yuzhou.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 智能体详情页：简介 + 标签 + 示例问题 + 开始对话 */
public class AgentDetailActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String n0 = getIntent().getStringExtra("name");
        final String name = n0 == null ? "语舟" : n0;


        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));
        root.addView(backBar("智能体详情"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));

        // 头部卡片
        LinearLayout head = Ui.column(this);
        head.setBackground(Ui.gradient(0xFFE4EBFF, Ui.cardBg(this), Ui.dp(this, 18)));
        Ui.elevate(head, this, 2f);
        head.setPadding(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20));
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        AvatarView av = new AvatarView(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78));
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        av.setLayoutParams(alp);
        av.config(name, 0, Ui.BRAND, 0xFF7E93FF);
        head.addView(av);

        TextView title = Ui.text(this, name, 20, Ui.textMain(this), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 12);
        title.setLayoutParams(tlp);
        head.addView(title);

        TextView intro = Ui.text(this, introOf(name), 12, Ui.textSub(this), false);
        intro.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = Ui.dp(this, 8);
        intro.setLayoutParams(ilp);
        head.addView(intro);

        LinearLayout tags = Ui.row(this);
        tags.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 12);
        tags.setLayoutParams(glp);
        for (String t : tagsOf(name)) {
            TextView chip = Ui.text(this, t, 11, Ui.BRAND, false);
            chip.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 24), Ui.dp(this, 10)));
            chip.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 6);
            chip.setLayoutParams(lp);
            tags.addView(chip);
        }
        head.addView(tags);
        page.addView(head);

        // 使用数据 + 进入最近对话
        int sessCount = 0;
        int msgCount = 0;
        String lastSid = null;
        String lastName = null;
        for (Store.Session s : Store.sessions(this)) {
            if (name.equals(s.name)) {
                sessCount++;
                int m = Store.messages(this, s.id).size();
                msgCount += m;
                if (m > 0) { lastSid = s.id; lastName = s.name; }
            }
        }
        LinearLayout stat = Ui.row(this);
        stat.setBackground(Ui.card(this, 12));
        Ui.elevate(stat, this, 1f);
        stat.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout.LayoutParams statlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statlp.topMargin = Ui.dp(this, 10);
        stat.setLayoutParams(statlp);
        stat.addView(Ui.text(this, "对话 " + sessCount + " 次", 12, Ui.textSub(this), false));
        TextView dot1 = Ui.text(this, "·", 12, Ui.textHint(this), false);
        dot1.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        stat.addView(dot1);
        stat.addView(Ui.text(this, "消息 " + msgCount + " 条", 12, Ui.textSub(this), false));
        TextView dot2 = Ui.text(this, "·", 12, Ui.textHint(this), false);
        dot2.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        stat.addView(dot2);
        stat.addView(Ui.text(this, Store.isAgentFav(this, name) ? "已收藏" : "未收藏",
                12, Ui.textSub(this), false));
        page.addView(stat);

        // 示例问题
        TextView sec = Ui.text(this, "可以这样问", 14, Ui.textMain(this), true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 18);
        sec.setLayoutParams(slp);
        page.addView(sec);

        for (final String q : examplesOf(name)) {
            LinearLayout card = Ui.row(this);
            card.setBackground(Ui.card(this, 14));
            Ui.elevate(card, this, 1f);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 8);
            card.setLayoutParams(clp);
            TextView t = Ui.text(this, q, 13, Ui.textMain(this), false);
            t.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(t);
            card.addView(Ui.text(this, "›", 15, Ui.textHint(this), false));
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openChat(name, q); }
            });
            page.addView(card);
        }

        // 开始对话
        LinearLayout start = Ui.column(this);
        start.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 14)));
        Ui.elevate(start, this, 3f);
        start.setGravity(Gravity.CENTER);
        start.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.topMargin = Ui.dp(this, 20);
        start.setLayoutParams(stlp);
        start.addView(Ui.text(this, "开始对话", 15, 0xFFFFFFFF, true));
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openChat(name, null); }
        });
        page.addView(start);

        if (lastSid != null) {
            final String lsid = lastSid;
            final String lname = lastName;
            LinearLayout cont = Ui.row(this);
            cont.setBackground(Ui.card(this, 14));
            Ui.elevate(cont, this, 1f);
            cont.setGravity(Gravity.CENTER);
            cont.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
            LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp2.topMargin = Ui.dp(this, 10);
            cont.setLayoutParams(clp2);
            cont.addView(Ui.text(this, "继续上次对话 ›", 13, Ui.BRAND, true));
            cont.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(AgentDetailActivity.this, ChatActivity.class);
                    i.putExtra("name", lname);
                    i.putExtra("sid", lsid);
                    startActivity(i);
                }
            });
            page.addView(cont);
        }

        // 收藏这个智能体
        final boolean faved = Store.isAgentFav(this, name);
        LinearLayout fav = Ui.row(this);
        fav.setBackground(Ui.card(this, 14));
        Ui.elevate(fav, this, 1f);
        fav.setGravity(Gravity.CENTER);
        fav.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(this, 10);
        fav.setLayoutParams(flp);
        final TextView favLabel = Ui.text(this, faved ? "★  已收藏" : "☆  收藏这个智能体",
                13, Ui.BRAND, true);
        fav.addView(favLabel);
        fav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.toggleAgentFav(AgentDetailActivity.this, name);
                boolean now = Store.isAgentFav(AgentDetailActivity.this, name);
                favLabel.setText(now ? "★  已收藏" : "☆  收藏这个智能体");
                toast(now ? "已收藏" : "已取消收藏");
            }
        });
        page.addView(fav);

        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private void openChat(String name, String prompt) {
        Store.Session s = Store.addSession(this, name, "来自智能体广场", Ui.BRAND);
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra("name", name);
        i.putExtra("sid", s.id);
        if (prompt != null) i.putExtra("prompt", prompt);
        startActivity(i);
    }

    private String introOf(String name) {
        if ("语舟".equals(name)) return "你的 AI 朋友，聊天、写作、翻译、问答都能帮上忙。";
        if (name.contains("英语")) return "陪你练口语、改作文、讲语法，全天在线。";
        if (name.contains("写作")) return "文案、报告、脚本一把抓，按你的语气来写。";
        if (name.contains("星座")) return "每天更新运势，说点你想听的也说得准。";
        if (name.contains("情感")) return "恋爱问题、聊天回复、吵架和好，都能聊。";
        if (name.contains("图片")) return "一句话生成图片，支持风格化与二次编辑。";
        return "一个有性格的智能体，随时可以开聊。";
    }

    private String[] tagsOf(String name) {
        if (name.contains("图片")) return new String[]{"文生图", "创作"};
        if (name.contains("英语")) return new String[]{"英语", "口语", "批改"};
        if (name.contains("写作")) return new String[]{"文案", "报告", "脚本"};
        return new String[]{"聊天", "创作", "问答"};
    }

    private String[] examplesOf(String name) {
        if (name.contains("英语")) return new String[]{
                "帮我改一下这段英文邮件", "用英文跟我聊三句今天做了什么", "explain 虚拟语气 举例"};
        if (name.contains("写作")) return new String[]{
                "写一段小红书种草文案，产品是保温杯", "帮我写周报，本周做了三件事…", "给新产品写 100 字介绍"};
        if (name.contains("星座")) return new String[]{
                "看看我今天的运势", "最近适合换工作吗", "和天秤座相处要注意什么"};
        if (name.contains("情感")) return new String[]{
                "对方突然不回消息了，我该怎么回应", "如何自然地开启话题", "帮我分析这段聊天记录"};
        if (name.contains("图片")) return new String[]{
                "一只戴墨镜的橘猫，赛博朋克风格", "极简风咖啡海报，标题写“早安”"};
        return new String[]{
                "帮我写一段产品介绍", "把这句话翻译成英文：今天天气很好", "讲讲第一次世界大战的起因"};
    }
}


