package com.doubao.clone;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 创建我的智能体：名称 + 人设提示词 */
public class AgentEditorActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));
        root.addView(backBar("创建我的智能体"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));

        page.addView(hint("给它起个名字，再写清人设；保存后可在「我的智能体」里直接开聊。"));

        LinearLayout nameCard = card();
        nameCard.addView(label("名称"));
        final EditText name = edit("比如：论文润色助手");
        nameCard.addView(name);
        page.addView(nameCard);

        LinearLayout personaCard = card();
        personaCard.addView(label("人设 / 提示词"));
        final EditText persona = edit("你是……，回答时……");
        persona.setMinLines(4);
        persona.setGravity(Gravity.TOP);
        personaCard.addView(persona);
        page.addView(personaCard);

        LinearLayout save = card();
        save.setGravity(Gravity.CENTER);
        save.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 14)));
        TextView st = Ui.text(this, "保存并开始对话", 14, 0xFFFFFFFF, true);
        save.addView(st);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String n = name.getText().toString().trim();
                String p = persona.getText().toString().trim();
                if (n.length() == 0) { toast("先起个名字"); return; }
                if (p.length() < 4) { toast("人设写详细一点更好用"); return; }
                Store.addAgent(AgentEditorActivity.this, n, p);
                Store.Session s = Store.addSession(AgentEditorActivity.this, n, "自建智能体", Ui.BRAND);
                toast("已创建：" + n);
                android.content.Intent i = new android.content.Intent(AgentEditorActivity.this, ChatActivity.class);
                i.putExtra("name", n);
                i.putExtra("sid", s.id);
                startActivity(i);
                finish();
            }
        });
        page.addView(save);

        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private TextView hint(String s) {
        return Ui.text(this, s, 12, Ui.textSub(this), false);
    }

    private TextView label(String s) {
        return Ui.text(this, s, 12, Ui.textSub(this), false);
    }

    private EditText edit(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.textHint(this));
        e.setTextColor(Ui.textMain(this));
        e.setTextSize(14);
        e.setBackground(null);
        e.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        return e;
    }

    private LinearLayout card() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.card(this, 14));
        Ui.elevate(c, this, 1f);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);
        return c;
    }
}
