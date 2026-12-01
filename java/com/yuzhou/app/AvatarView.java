package com.yuzhou.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** 自绘头像：语舟脸 / 首字母 / 彩色渐变底 */
public class AvatarView extends View {

    private Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String seed = "";
    private int style = 0; // 0=face 1=initial 2=plain
    private int color1 = 0xFF4D6BFE, color2 = Ui.MINT;

    public AvatarView(Context c) { super(c); }

    public AvatarView(Context c, AttributeSet a) { super(c, a); }

    public void config(String seed, int style, int c1, int c2) {
        this.seed = seed == null ? "" : seed;
        this.style = style;
        this.color1 = c1;
        this.color2 = c2;
        invalidate();
    }

    /** 素纸：压低饱和度，避免彩色头像抢戏 */
    private static int paperTone(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = hsv[1] * 0.30f;
        hsv[2] = Math.min(1f, hsv[2] * 0.70f + 0.12f);
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f;
        float cx = w / 2f, cy = h / 2f;

        int c1 = color1, c2 = color2;
        if (Ui.paper(getContext())) { c1 = paperTone(color1); c2 = paperTone(color2); }
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, c1, c2, Shader.TileMode.CLAMP));
        if (Ui.paper(getContext())) {
            // 素纸：方形微圆角，与整体硬朗语言一致
            float rr = Ui.dp(getContext(), 6);
            RectF box = new RectF(0, 0, w, h);
            canvas.drawRoundRect(box, rr, rr, p);
        } else {
            canvas.drawCircle(cx, cy, r, p);
        }
        p.setShader(null);

        if (style == 0) {
            // 语舟脸：两只眼睛 + 微笑
            p.setColor(Color.WHITE);
            canvas.drawCircle(cx - r * 0.28f, cy - r * 0.12f, r * 0.13f, p);
            canvas.drawCircle(cx + r * 0.28f, cy - r * 0.12f, r * 0.13f, p);
            RectF arc = new RectF(cx - r * 0.42f, cy - r * 0.02f, cx + r * 0.42f, cy + r * 0.5f);
            Path path = new Path();
            path.addArc(arc, 20, 140);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.11f);
            canvas.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
        } else {
            String s = seed.length() > 0 ? seed.substring(0, 1) : "豆";
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r * 0.95f);
            p.setFakeBoldText(true);
            canvas.drawText(s, cx, cy + r * 0.33f, p);
        }
    }
}
