package com.yuzhou.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 语音通话：说话 → 识别 → 模型回答 → 朗读，像打电话一样一问一答 */
public class CallActivity extends BaseActivity {

    private static final int REQ_VOICE = 2001;
    private static final int REQ_PERM = 2002;

    private String agentName = "语舟";
    private TextView status, dialogView, timeView;
    private final Llm llm = new Llm();
    private TextToSpeech tts;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private long startAt;
    private boolean running = true;
    private boolean autoLoop = true;
    private boolean waitingResult = false;
    private final List<String[]> history = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String n = getIntent().getStringExtra("name");
        if (n != null && n.length() > 0) agentName = n;

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(0xFF12141A);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 40), Ui.dp(this, 24), Ui.dp(this, 40));

        View flexTop = Ui.spacer(this, 30);
        root.addView(flexTop);

        AvatarView av = new AvatarView(this);
        int s = Ui.dp(this, 104);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        av.setLayoutParams(alp);
        av.config(agentName, 1, Ui.BRAND, 0xFF8AA6FF);
        root.addView(av);

        TextView name = Ui.text(this, agentName, 20, 0xFFFFFFFF, true);
        name.setGravity(Gravity.CENTER);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 16);
        name.setLayoutParams(nlp);
        root.addView(name);

        status = Ui.text(this, "正在接通…", 13, 0xFF9AA1AF, false);
        status.setGravity(Gravity.CENTER);
        status.setLayoutParams(nlp);
        root.addView(status);

        timeView = Ui.text(this, "00:00", 15, 0xFFFFFFFF, true);
        timeView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 8);
        timeView.setLayoutParams(tlp);
        root.addView(timeView);

        dialogView = Ui.text(this, "点「开始说话」，对着手机说一句就行。", 14, 0xFFC9CDD6, false);
        dialogView.setGravity(Gravity.CENTER);
        dialogView.setMaxLines(8);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(this, 24);
        dialogView.setLayoutParams(dlp);
        root.addView(dialogView);

        root.addView(Ui.spacer(this, 0));

        // 按钮区
        LinearLayout btns = Ui.row(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 34);
        btns.setLayoutParams(blp);
        btns.setGravity(Gravity.CENTER);

        TextView talk = Ui.text(this, "开始说话", 15, 0xFFFFFFFF, true);
        talk.setGravity(Gravity.CENTER);
        talk.setBackground(Ui.gradient(Ui.BRAND, Ui.BRAND_DEEP, Ui.dp(this, 30)));
        Ui.elevate(talk, this, 4f);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, Ui.dp(this, 58), 1f);
        talk.setLayoutParams(klp);
        talk.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listen(); }
        });
        btns.addView(talk);

        TextView hang = Ui.text(this, "挂断", 15, 0xFFFFFFFF, true);
        hang.setGravity(Gravity.CENTER);
        hang.setBackground(Ui.round(0xFFE0555A, Ui.dp(this, 30)));
        Ui.elevate(hang, this, 4f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, Ui.dp(this, 58), 1f);
        hlp.leftMargin = Ui.dp(this, 12);
        hang.setLayoutParams(hlp);
        hang.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        btns.addView(hang);
        root.addView(btns);

        final TextView auto = Ui.text(this, "自动续聊：开", 12, 0xFF9AA1AF, false);
        auto.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams al2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        al2.topMargin = Ui.dp(this, 16);
        auto.setLayoutParams(al2);
        auto.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                autoLoop = !autoLoop;
                auto.setText(autoLoop ? "自动续聊：开" : "自动续聊：关");
            }
        });
        root.addView(auto);

        View flexBottom = Ui.spacer(this, 20);
        root.addView(flexBottom);

        setContentView(root);

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int code) {
                if (code == TextToSpeech.SUCCESS) {
                    tts.setLanguage(Locale.CHINA);
                    tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                        @Override public void onStart(String id) { }
                        @Override public void onDone(String id) {
                            if (!running) return;
                            ui.post(new Runnable() {
                                @Override public void run() {
                                    status.setText("轮到你了，点「开始说话」");
                                    if (autoLoop) ui.postDelayed(new Runnable() {
                                        @Override public void run() {
                                            if (running && autoLoop) listen();
                                        }
                                    }, 600);
                                }
                            });
                        }
                        @Override public void onError(String id) { }
                    });
                    ui.postDelayed(new Runnable() {
                        @Override public void run() {
                            if (!running) return;
                            status.setText("已接通 · 点「开始说话」");
                            startAt = System.currentTimeMillis();
                            tick();
                        }
                    }, 900);
                }
            }
        });
        status.setText("正在接通…");
    }

    private void tick() {
        if (!running) return;
        long d = (System.currentTimeMillis() - startAt) / 1000;
        timeView.setText(String.format(Locale.CHINA, "%02d:%02d", d / 60, d % 60));
        ui.postDelayed(new Runnable() {
            @Override public void run() { tick(); }
        }, 1000);
    }

    /** 拉起系统语音识别 */
    private void listen() {
        if (!running) return;
        if (waitingResult) return;
        waitingResult = true;
        status.setText("正在聆听…");
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "说一句话");
            startActivityForResult(i, REQ_VOICE);
        } catch (Exception e) {
            waitingResult = false;
            status.setText("本机没有语音识别服务");
            toast("可以改用聊天页的语音输入");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_VOICE) return;
        waitingResult = false;
        if (res != RESULT_OK || data == null) {
            status.setText("没听清，点「开始说话」再说一次");
            return;
        }
        ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (list == null || list.isEmpty()) {
            status.setText("没听清，再说一次");
            return;
        }
        ask(list.get(0));
    }

    private void ask(final String text) {
        status.setText("思考中…");
        dialogView.setText("我：" + text);
        history.add(new String[]{"user", text});

        if (!llm.hasKey(this)) {
            ui.postDelayed(new Runnable() {
                @Override public void run() {
                    String reply = "我听到了：" + text + "。当前没有配置模型接口，"
                            + "到设置里填 Base URL、Model 和 API Key 后，这里就能真的对话。";
                    dialogView.setText("我：" + text + "\n\n" + agentName + "：" + reply);
                    speak(reply);
                }
            }, 600);
            return;
        }

        final StringBuilder acc = new StringBuilder();
        llm.send(this, history, "你正在和用户语音通话，用口语化短句回答，一次不超过 3 句。",
                new Llm.Callback() {
            @Override public void onDelta(final String piece) {
                acc.append(piece);
                ui.post(new Runnable() {
                    @Override public void run() {
                        dialogView.setText("我：" + text + "\n\n" + agentName + "：" + acc.toString());
                    }
                });
            }
            @Override public void onDone(String full) {
                history.add(new String[]{"assistant", acc.toString()});
                ui.post(new Runnable() {
                    @Override public void run() {
                        status.setText("已接通，点「开始说话」继续");
                        speak(acc.toString());
                    }
                });
            }
            @Override public void onError(final String message) {
                ui.post(new Runnable() {
                    @Override public void run() {
                        status.setText("出错了，点「开始说话」重试");
                        dialogView.setText("请求失败：" + message);
                    }
                });
            }
        });
    }

    private void speak(String text) {
        if (tts != null) {
            status.setText("正在回答…");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u" + System.currentTimeMillis());
        }
    }

    @Override
    protected void onDestroy() {
        running = false;
        llm.stop();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}

