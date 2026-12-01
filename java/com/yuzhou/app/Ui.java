package com.yuzhou.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 轻量 UI 工具：dp 换算、圆角背景、文本工厂 */
public class Ui {

    /* ---------- 字号阶梯（素纸五级 / 墨航同尺度） ---------- */
    public static final float T_DISPLAY = 22f;   // 页面主标题
    public static final float T_TITLE = 17f;     // 区块标题
    public static final float T_BODY = 15f;      // 正文 / 列表主信息
    public static final float T_SUB = 13f;       // 次级说明
    public static final float T_CAP = 11f;       // 标签 / 时间戳

    /* ---------- 两套原创色板：墨航（深冷）/ 素纸（浅暖） ---------- */
    public static final int STYLE_INK = 0;
    public static final int STYLE_PAPER = 1;

    // 非 final：由 applyStyle() 按风格写入，全站直接引用即自动跟随
    public static int BRAND = 0xFF10B6A0;
    public static int BRAND_DEEP = 0xFF0A8D7C;
    public static int MINT = 0xFF6FE3C9;
    public static int BRAND_LIGHT = 0xFF0F2C2A;
    public static int BUBBLE = 0xFF1F4A44;
    public static int TEXT_MAIN = 0xFFEDF1F5;
    public static int TEXT_SUB = 0xFF9AA5B1;
    public static int TEXT_HINT = 0xFF6B7280;
    public static int DIVIDER = 0xFF212734;
    public static int CHAT_BG = 0xFF0B0E14;
    public static int CHIP_BG = 0xFF1B212C;
    public static int CARD = 0xFF141922;
    public static int CARD_LINE = 0xFF212734;

    /** 按当前风格装载色板；每个 Activity 创建时调用一次 */
    public static void applyStyle(Context c) {
        IS_PAPER = Store.style(c) == STYLE_PAPER;
        DENSITY = c.getResources().getDisplayMetrics().density;
        if (IS_PAPER) {
            BRAND = 0xFFC8543A; BRAND_DEEP = 0xFF9E3F2C; MINT = 0xFFB07A45;
            BRAND_LIGHT = 0xFFF3E7E3; BUBBLE = 0xFF1C1B18;
            TEXT_MAIN = 0xFF1C1B18; TEXT_SUB = 0xFF8A8578; TEXT_HINT = 0xFFB3ADA0;
            DIVIDER = 0xFFE6E1D7; CHAT_BG = 0xFFF7F4EF; CHIP_BG = 0xFFF3EFE7;
            CARD = 0xFFFFFFFF; CARD_LINE = 0xFFE6E1D7;
        } else {
            BRAND = 0xFF10B6A0; BRAND_DEEP = 0xFF0A8D7C; MINT = 0xFF6FE3C9;
            BRAND_LIGHT = 0xFF0F2C2A; BUBBLE = 0xFF1F4A44;
            TEXT_MAIN = 0xFFEDF1F5; TEXT_SUB = 0xFF9AA5B1; TEXT_HINT = 0xFF6B7280;
            DIVIDER = 0xFF212734; CHAT_BG = 0xFF0B0E14; CHIP_BG = 0xFF1B212C;
            CARD = 0xFF141922; CARD_LINE = 0xFF212734;
        }
    }

    /** 素纸风格：浅底 + 6dp 硬圆角 */
    private static boolean IS_PAPER = false;
    private static float DENSITY = 3f;

    public static boolean paper(Context c) { return IS_PAPER; }

    /** 素纸把任何圆角收到 6dp，实现硬朗的印刷感 */
    private static float rad(float radiusPx) {
        return IS_PAPER ? Math.min(radiusPx, 6f * DENSITY) : radiusPx;
    }

    /** 主色渐变（左上→右下），用于按钮、用户气泡 */
    public static GradientDrawable gradient(int c1, int c2, float radiusPx) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{c1, c2});
        d.setCornerRadius(rad(radiusPx));
        return d;
    }

    /** 主色渐变 + 指定四角圆角（用户气泡用右下角小圆角） */
    public static GradientDrawable gradientCorners(int c1, int c2, float tl, float tr, float br, float bl) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{c1, c2});
        float q1 = rad(tl), q2 = rad(tr), q3 = rad(br), q4 = rad(bl);
        d.setCornerRadii(new float[]{q1, q1, q2, q2, q3, q3, q4, q4});
        return d;
    }

    /** 白卡片：圆角 + 极淡描边 + 阴影 */
    public static GradientDrawable card(Context c, float radiusDp) {
        GradientDrawable d = round(cardBg(c), dp(c, radiusDp));
        d.setStroke(dp(c, 0.5f) + 1, cardLine(c));
        return d;
    }

    /** 四角不等圆角卡片：用于非对称气泡（一角收小） */
    public static GradientDrawable cardCorners(Context c, float tl, float tr, float br, float bl) {
        GradientDrawable d = roundCorners(cardBg(c), dp(c, tl), dp(c, tr), dp(c, br), dp(c, bl));
        d.setStroke(dp(c, 0.5f) + 1, cardLine(c));
        return d;
    }

    /* ---------- 深浅色自适应配色 ---------- */

    public static boolean dark(Context c) {
        if (IS_PAPER) return false;
        int mode = Store.themeMode(c);
        if (mode == 2) return true;
        if (mode == 1) return false;
        int night = c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return night == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public static int pageBg(Context c) {
        if (IS_PAPER) return 0xFFF7F4EF;
        return dark(c) ? 0xFF0B0E14 : 0xFFF2F5F4;
    }

    public static int cardBg(Context c) {
        if (IS_PAPER) return 0xFFFFFFFF;
        return dark(c) ? 0xFF141922 : 0xFFFFFFFF;
    }

    public static int chipBg(Context c) {
        if (IS_PAPER) return 0xFFF3EFE7;
        return dark(c) ? 0xFF1B212C : 0xFFEDF1F0;
    }

    public static int cardLine(Context c) {
        if (IS_PAPER) return 0xFFE6E1D7;
        return dark(c) ? 0xFF212734 : 0xFFE1E7E5;
    }

    public static int textMain(Context c) {
        return dark(c) ? 0xFFEDF1F5 : 0xFF13211F;
    }

    public static int textSub(Context c) {
        return dark(c) ? 0xFF9AA5B1 : 0xFF6C7A78;
    }

    public static int textHint(Context c) {
        return dark(c) ? 0xFF6B7280 : 0xFFA7B3B0;
    }

    public static int disabledBg(Context c) {
        return dark(c) ? 0xFF262E3A : 0xFFD6DEDA;
    }

    /** 字号缩放：100 = 标准，按设置里 85~130 生效 */
    public static Context wrap(Context base) {
        int s = Store.fontScale(base);
        if (s == 100) return base;
        android.content.res.Configuration cfg =
                new android.content.res.Configuration();
        cfg.setTo(base.getResources().getConfiguration());
        cfg.fontScale = s / 100f;
        return base.createConfigurationContext(cfg);
    }

    /** 兼容旧调用（无实际作用，保留避免编译错误） */
    public static void applyFontScale(android.app.Activity a) { }

    public static void elevate(View v, Context c, float dpVal) {
        v.setElevation(dp(c, dpVal));
    }

    /** 点击涟漪：保留原背景，前景画一层水波 */
    public static void ripple(View v, Context c, float radiusDp) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(dp(c, radiusDp));
        android.graphics.drawable.RippleDrawable r = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(alphaColor(dark(c) ? 0xFFFFFFFF : 0xFF000000, 30)),
                null, mask);
        v.setForeground(r);
    }

    /** 统一页面转场：淡入 + 轻微上移 */
    public static void transition(android.app.Activity a, boolean back) {
        try {
            if (back) {
                a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } else {
                a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        } catch (Throwable ignored) { }
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(rad(radiusPx));
        return d;
    }

    public static GradientDrawable round(int color, float r, int strokeColor, float strokeW) {
        GradientDrawable d = round(color, r);
        d.setStroke((int) strokeW, strokeColor);
        return d;
    }

    public static GradientDrawable roundCorners(int color, float tl, float tr, float br, float bl) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        float q1 = rad(tl), q2 = rad(tr), q3 = rad(br), q4 = rad(bl);
        d.setCornerRadii(new float[]{q1, q1, q2, q2, q3, q3, q4, q4});
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static ImageView icon(Context c, int res, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        int s = dp(c, sizeDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        iv.setLayoutParams(lp);
        return iv;
    }

    public static View divider(Context c, int heightDp) {
        View v = new View(c);
        v.setBackgroundColor(DIVIDER);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static int alphaColor(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static int sp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics());
    }

    /** 系统底部导航栏高度（避免内容被压在导航栏下面） */
    public static int navBarHeight(Context c) {
        int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        if (id > 0) return c.getResources().getDimensionPixelSize(id);
        return dp(c, 48);
    }

    public static int statusBarHeight(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (id > 0) return c.getResources().getDimensionPixelSize(id);
        return dp(c, 24);
    }
}
