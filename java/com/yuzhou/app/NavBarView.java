package com.yuzhou.app;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 底部五栏导航：对话 / 发现 / 创建 / 通知 / 我的 */
public class NavBarView extends LinearLayout {

    public interface OnTabClick { void onTab(int index); }

    private static final int[] ICONS = {
            R.drawable.ic_nav_chat, R.drawable.ic_nav_discover, R.drawable.ic_nav_create,
            R.drawable.ic_nav_notice, R.drawable.ic_nav_me
    };
    private static final String[] LABELS = {"对话", "发现", "创建", "通知", "我的"};

    private final ImageView[] icons = new ImageView[5];
    private final TextView[] labels = new TextView[5];
    private final LinearLayout[] items = new LinearLayout[5];
    private int current = 0;
    private OnTabClick listener;

    public NavBarView(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setBackgroundColor(0x00000000);
        build();
    }

    private void build() {
        Context c = getContext();
        for (int i = 0; i < 5; i++) {
            LinearLayout item = Ui.column(c);
            item.setGravity(Gravity.CENTER);
            LayoutParams lp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
            item.setLayoutParams(lp);
            item.setBackgroundColor(0x00000000);

            ImageView iv = new ImageView(c);
            iv.setImageResource(ICONS[i]);
            int s = Ui.dp(c, 23);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(s, s);
            ilp.topMargin = Ui.dp(c, 8);
            iv.setLayoutParams(ilp);

            TextView tv = Ui.text(c, LABELS[i], 11, Ui.textSub(c), false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(c, 3);
            tv.setLayoutParams(tlp);

            icons[i] = iv;
            labels[i] = tv;
            items[i] = item;

            item.addView(iv);
            item.addView(tv);
            item.setPadding(Ui.dp(c, 2), Ui.dp(c, 2), Ui.dp(c, 2), Ui.dp(c, 2));

            Ui.ripple(item, c, 12);
            final int idx = i;
            item.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    setCurrent(idx);
                    if (listener != null) listener.onTab(idx);
                }
            });

            addView(item);
        }
        setCurrent(0);
    }

    public void setListener(OnTabClick l) { this.listener = l; }

    public void setCurrent(int index) {
        current = index;
        for (int i = 0; i < 5; i++) {
            boolean active = i == index;
            labels[i].setTextColor(active ? Ui.BRAND : Ui.textSub(getContext()));
            labels[i].setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            icons[i].setAlpha(active ? 1f : 0.55f);
            icons[i].setColorFilter(active ? Ui.BRAND : Ui.textSub(getContext()));
            if (items[i] != null) {
                items[i].setBackground(active
                        ? Ui.round(Ui.alphaColor(Ui.BRAND, 34), Ui.dp(getContext(), 19))
                        : null);
            }
        }
    }
}

