package com.yuzhou.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 聊天页：历史持久化 / 流式模型 / 停止生成 / 长按菜单 / 朗读 / 语音输入 / 图片输入 */
public class ChatActivity extends BaseActivity {

    private LinearLayout messages;
    private ScrollView scroll;
    private EditText input;
    private TextView sendBtn;
    private String agentName = "语舟";
    private String sid = "s1";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Llm llm = new Llm();
    private TextToSpeech tts;
    private boolean generating = false;
    private boolean resumed = false;
    private TextView typingView;
    private Runnable typingTick;

    private static final int REQ_VOICE = 1001;
    private static final int REQ_IMAGE = 1002;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        agentName = getIntent().getStringExtra("name");
        if (agentName == null) agentName = "语舟";
        sid = getIntent().getStringExtra("sid");
        if (sid == null) sid = "s1";

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));

        root.addView(buildHeader());
        root.addView(buildMessages(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buildQuickChips());
        root.addView(buildInputBar());

        // 「回到最新」浮标：离开底部时出现
        final android.widget.FrameLayout outer = new android.widget.FrameLayout(this);
        outer.addView(root, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        final TextView jump = Ui.text(this, "↓ 最新", 11, Ui.BRAND, true);
        jump.setBackground(Ui.round(Ui.cardBg(this), Ui.dp(this, 14), Ui.cardLine(this), Ui.dp(this, 1)));
        jump.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        android.widget.FrameLayout.LayoutParams jlp = new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
        jlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        jlp.bottomMargin = Ui.dp(this, 132);
        jump.setLayoutParams(jlp);
        jump.setVisibility(View.GONE);
        jump.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { scrollBottom(); }
        });
        outer.addView(jump);

        setContentView(outer);
        loadHistory();

        scroll.getViewTreeObserver().addOnScrollChangedListener(
                new android.view.ViewTreeObserver.OnScrollChangedListener() {
                    @Override public void onScrollChanged() {
                        int gap = scroll.getChildAt(0) == null ? 0
                                : scroll.getChildAt(0).getBottom()
                                  - (scroll.getHeight() + scroll.getScrollY());
                        jump.setVisibility(gap > Ui.dp(ChatActivity.this, 60) ? View.VISIBLE : View.GONE);
                    }
                });

        String prompt = getIntent().getStringExtra("prompt");
        if (prompt != null && prompt.length() > 0) {
            input.setText(prompt);
            input.setSelection(prompt.length());
        }

        // 通知栏「直接回复」带进来的文本：进来即发
        String pending = Store.pendingReply(this);
        if (pending.length() > 0) {
            Store.setPendingReply(this, "");
            input.setText(pending);
            input.setSelection(input.getText().length());
            send();
        }

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) { }
        });
    }

    private void loadHistory() {
        List<Store.Msg> list = Store.messages(this, sid);
        if (list.isEmpty()) {
            if ("语舟".equals(agentName)) {
                addAiMessage("你好，我是你的 AI 朋友语舟！希望我能帮到你。\n你可以试着问我：\n· 宇宙是怎么诞生的？\n· 介绍一下第一次世界大战\n· 推荐几本值得读的书", false);
            } else {
                addAiMessage("你好，我是" + agentName + "，很高兴见到你！\n你可以直接把问题发给我，我来帮你。", false);
            }
            return;
        }
        for (Store.Msg m : list) {
            if ("user".equals(m.role)) {
                if (m.text != null && m.text.startsWith("[图片]")) {
                    addUserImage(m.text.substring(4), false);
                } else {
                    addUserMessage(m.text, false);
                }
            } else {
                addAiMessage(m.text, false);
            }
        }
    }
    /* ---------------- 顶部 ---------------- */

    private View buildHeader() {
        LinearLayout header = Ui.row(this);
        header.setBackgroundColor(Ui.cardBg(this));
        header.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        Ui.elevate(header, this, 2f);

        ImageView back = Ui.icon(this, R.drawable.ic_back, 22);
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        back.setContentDescription("返回");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        header.addView(back);

        FrameLayout avWrap = new FrameLayout(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36));
        alp.leftMargin = Ui.dp(this, 4);
        avWrap.setLayoutParams(alp);
        AvatarView av = new AvatarView(this);
        av.setLayoutParams(new FrameLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        av.config(agentName, 0, Ui.BRAND, Ui.MINT);
        avWrap.addView(av);
        header.addView(avWrap);

        LinearLayout names = Ui.column(this);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = Ui.dp(this, 9);
        names.setLayoutParams(nlp);
        names.addView(Ui.text(this, agentName, 15, Ui.textMain(this), true));
        TextView sub = Ui.text(this, "内容由 AI 生成", 11, Ui.textHint(this), false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 2);
        sub.setLayoutParams(slp);
        names.addView(sub);
        header.addView(names);

        ImageView more = Ui.icon(this, R.drawable.ic_more, 21);
        more.setColorFilter(Ui.textSub(this));
        more.setContentDescription("更多");
        more.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));
        more.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sessionMore(); }
        });
        header.addView(more);

        ImageView phone = Ui.icon(this, R.drawable.ic_phone, 21);
        phone.setContentDescription("语音通话");
        phone.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));
        header.addView(phone);
        ImageView speaker = Ui.icon(this, R.drawable.ic_speaker, 21);
        speaker.setContentDescription("朗读对话");
        speaker.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));
        header.addView(speaker);

        phone.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(ChatActivity.this, CallActivity.class);
                it.putExtra("name", agentName);
                startActivity(it);
            }
        });
        speaker.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { readLast(); }
        });
        return header;
    }

    /* ---------------- 消息区 ---------------- */

    private View buildMessages() {
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.pageBg(this));
        messages = Ui.column(this);
        messages.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 16));
        if (Store.searchOn(this)) {
            TextView badge = Ui.text(this, "⟡ 联网搜索已开启，回答会标注来源", 11, Ui.BRAND, false);
            badge.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 22), Ui.dp(this, 4)));
            badge.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.gravity = Gravity.CENTER_HORIZONTAL;
            blp.bottomMargin = Ui.dp(this, 4);
            badge.setLayoutParams(blp);
            messages.addView(badge);
        }
        scroll.addView(messages);
        return scroll;
    }

    private View buildQuickChips() {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setBackgroundColor(Ui.pageBg(this));
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 8));
        final String[] chips = {"快速", "帮我写作", "打电话", "AI 创作", "同声传译"};
        final String[] seeds = {"帮我总结一下今天的新闻", "帮我写一段产品介绍文案",
                "", "帮我写一首关于秋天的短诗", "帮我把这句话翻译成英文：今天天气很好"};
        for (int i = 0; i < chips.length; i++) {
            TextView chip = Ui.text(this, chips[i], 12, Ui.textMain(this), false);
            chip.setBackground(Ui.card(this, 15));
            chip.setPadding(Ui.dp(this, 13), Ui.dp(this, 7), Ui.dp(this, 13), Ui.dp(this, 7));
            Ui.elevate(chip, this, 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            chip.setLayoutParams(lp);
            final int idx = i;
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx == 2) {
                        Intent it = new Intent(ChatActivity.this, CallActivity.class);
                        it.putExtra("name", agentName);
                        startActivity(it);
                        return;
                    }
                    String seed = seeds[idx];
                    if (seed.length() > 0) {
                        input.setText(seed);
                        input.setSelection(seed.length());
                    } else {
                        toast("该功能为演示占位");
                    }
                }
            });
            row.addView(chip);
        }
        hsv.addView(row);
        return hsv;
    }
    private View buildInputBar() {
        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Ui.cardBg(this));
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        Ui.elevate(bar, this, 4f);

        LinearLayout pill = Ui.row(this);
        GradientDrawable pillBg = Ui.round(Ui.chipBg(this), Ui.dp(this, 22));
        pillBg.setStroke(Ui.dp(this, 1), Ui.cardLine(this));
        pill.setBackground(pillBg);
        pill.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
        pill.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f));

        ImageView cam = Ui.icon(this, R.drawable.ic_camera, 20);
        cam.setContentDescription("发图片");
        cam.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 40)));
        cam.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickImage(); }
        });
        pill.addView(cam);

        input = new EditText(this);
        input.setHint("发消息或按住说话…");
        input.setHintTextColor(Ui.textHint(this));
        input.setTextSize(14);
        input.setTextColor(Ui.textMain(this));
        input.setBackground(null);
        input.setSingleLine(false);
        input.setMaxLines(4);
        input.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 6), 0);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.gravity = Gravity.CENTER_VERTICAL;
        input.setLayoutParams(ilp);
        pill.addView(input);

        ImageView mic = Ui.icon(this, R.drawable.ic_mic, 20);
        mic.setContentDescription("语音输入");
        mic.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 40)));
        mic.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startVoice(); }
        });
        pill.addView(mic);
        bar.addView(pill);

        sendBtn = Ui.text(this, "↑", 18, 0xFFFFFFFF, true);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setBackground(Ui.round(Ui.disabledBg(this), Ui.dp(this, 22)));
        Ui.elevate(sendBtn, this, 2f);
        sendBtn.setContentDescription("发送");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        slp.leftMargin = Ui.dp(this, 9);
        sendBtn.setLayoutParams(slp);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (generating) stopGenerating();
                else send();
            }
        });
        bar.addView(sendBtn);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { refreshSendStyle(); }
        });
        return bar;
    }

    private void refreshSendStyle() {
        boolean has = input.getText().toString().trim().length() > 0;
        if (generating) {
            sendBtn.setText("■");
            sendBtn.setTextColor(Ui.BRAND);
            sendBtn.setBackground(Ui.round(Ui.chipBg(this), Ui.dp(this, 22)));
            return;
        }
        sendBtn.setText("↑");
        sendBtn.setTextColor(0xFFFFFFFF);
        sendBtn.setBackground(Ui.round(has ? Ui.BRAND : Ui.disabledBg(this), Ui.dp(this, 22)));
    }

    /* ---------------- 语音 / 图片 ---------------- */

    private void startVoice() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "请说话，我转成文字");
            startActivityForResult(i, REQ_VOICE);
        } catch (Exception e) {
            toast("本机没有可用的语音识别服务");
        }
    }

    private void pickImage() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(i, "选择图片"), REQ_IMAGE);
        } catch (Exception e) {
            toast("无法打开相册");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == REQ_VOICE) {
            ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (list != null && !list.isEmpty()) {
                input.setText(list.get(0));
                input.setSelection(input.getText().length());
            }
        } else if (req == REQ_IMAGE) {
            android.content.ClipData cp = data.getClipData();
            if (cp != null && cp.getItemCount() > 1) {
                for (int i = 0; i < cp.getItemCount(); i++) sendImage(cp.getItemAt(i).getUri());
            } else if (data.getData() != null) {
                sendImage(data.getData());
            }
        }
    }

    /** 把相册图片拷到本地缓存并作为气泡发出，点击可看大图 */
    private void sendImage(android.net.Uri uri) {
        if (uri == null) return;
        try {
            java.io.InputStream in = getContentResolver().openInputStream(uri);
            final java.io.File dir = new java.io.File(getCacheDir(), "img");
            if (!dir.exists()) dir.mkdirs();
            final java.io.File f = new java.io.File(dir, "img_" + System.currentTimeMillis() + ".jpg");
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            out.close();
            in.close();
            addUserImage(f.getAbsolutePath(), true);
            toast("图片已发送（当前接口为纯文本模型，图片保存在本地会话）");
        } catch (Exception e) {
            toast("读取图片失败：" + e.getMessage());
        }
    }

    private void addUserImage(String path, boolean persist) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);

        final java.io.File f = new java.io.File(path);
        android.widget.ImageView iv = new android.widget.ImageView(this);
        int size = Ui.dp(this, 160);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(size, size);
        iv.setLayoutParams(ilp);
        iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.round(Ui.chipBg(this), Ui.dp(this, 12)));
        try {
            android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(path);
            if (bm != null) {
                iv.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(bm, size, size, true));
            }
        } catch (Throwable ignored) { }
        iv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { previewImage(path); }
        });
        row.addView(iv);
        messages.addView(row);
        if (persist) Store.addMessage(this, sid, "user", "[图片]" + path);
        scrollBottom();
    }

    private void previewImage(String path) {
        android.widget.ImageView big = new android.widget.ImageView(this);
        big.setAdjustViewBounds(true);
        big.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        big.setImageBitmap(android.graphics.BitmapFactory.decodeFile(path));
        new AlertDialog.Builder(this)
                .setTitle("图片预览")
                .setView(big)
                .setPositiveButton("关闭", null)
                .show();
    }
    /* ---------------- 发送 / 流式 ---------------- */

    private void send() {
        String text = input.getText().toString().trim();
        if (text.length() == 0) return;
        input.setText("");
        hideIme();
        addUserMessage(text, true);

        List<Store.Msg> all = Store.messages(this, sid);
        List<String[]> history = new ArrayList<>();
        for (Store.Msg m : all) {
            history.add(new String[]{"user".equals(m.role) ? "user" : "assistant", m.text});
        }

        final TextView bubble = addAiPlaceholder();
        generating = true;
        refreshSendStyle();

        if (!llm.hasKey(this)) {
            demoReply(text, bubble);
            return;
        }
        streamInto(bubble, history);
    }

    /** 真实模型流式输出，失败时气泡上可直接点「重试」 */
    private void streamInto(final TextView bubble, List<String[]> history) {
        final StringBuilder acc = new StringBuilder();
        llm.send(this, history, "你是" + agentName + "，用中文口语化回答，简洁有条理。",
                new Llm.Callback() {
            @Override public void onDelta(String piece) {
                acc.append(piece);
                bubble.setText(md(acc.toString()));
            }
            @Override public void onDone(String full) {
                generating = false;
                stopTyping();
                if (acc.length() > 0) Store.addMessage(ChatActivity.this, sid, "ai", acc.toString());
                scrollBottom();
                refreshSendStyle();
                if (Store.readAloud(ChatActivity.this)) speak(acc.toString());
                if (acc.length() > 0 && !resumed) Notifier.replyDone(ChatActivity.this, agentName, acc.toString());
            }
            @Override public void onError(String message) {
                generating = false;
                stopTyping();
                bubble.setText("请求失败：" + message + "\n请到「设置」检查接口地址、模型和 Key。\n点击此处重试");
                bubble.setTextColor(0xFFE0555A);
                bubble.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        List<Store.Msg> all = Store.messages(ChatActivity.this, sid);
                        List<String[]> h = new ArrayList<>();
                        for (Store.Msg m : all) {
                            h.add(new String[]{"user".equals(m.role) ? "user" : "assistant", m.text});
                        }
                        if (h.isEmpty()) { toast("没有可重试的消息"); return; }
                        rebuildMessages(all);
                        TextView nb = addAiPlaceholder();
                        generating = true;
                        refreshSendStyle();
                        streamInto(nb, h);
                    }
                });
                refreshSendStyle();
            }
        });
    }

    private void stopGenerating() {
        llm.stop();
        generating = false;
        stopTyping();
        if (input.length() == 0) refreshSendStyle();
        else refreshSendStyle();
        toast("已停止生成");
    }

    private void demoReply(String text, TextView bubble) {
        String reply = demoAnswer(text);
        final StringBuilder acc = new StringBuilder();
        final int step = 6;
        final Runnable[] r = new Runnable[1];
        r[0] = new Runnable() {
            @Override public void run() {
                if (!generating) return;
                int n = Math.min(acc.length() + step, reply.length());
                acc.append(reply.substring(acc.length(), n));
                bubble.setText(md(acc.toString()));
                scrollBottom();
                if (n >= reply.length()) {
                    generating = false;
                    stopTyping();
                    Store.addMessage(ChatActivity.this, sid, "ai", reply);
                    refreshSendStyle();
                    if (Store.readAloud(ChatActivity.this)) speak(reply);
                    if (!resumed) Notifier.replyDone(ChatActivity.this, agentName, reply);
                    return;
                }
                ui.postDelayed(r[0], 90);
            }
        };
        typingTick = r[0];
        ui.post(r[0]);
    }
    private String demoAnswer(String q) {
        String q2 = q.toLowerCase(Locale.CHINA);
        if (q.contains("翻译") || q2.contains("translate")) {
            return "可以，把要翻译的中文或英文发给我，我按语气来翻。\n例：今天天气很好 → The weather is lovely today.";
        }
        if (q.contains("写") || q.contains("文案") || q.contains("周报")) {
            return "给你一版初稿：\n\n1. 开头点题，一句话说明做了什么；\n2. 中间用三个要点把过程讲清楚；\n3. 结尾给出下一步计划。\n\n告诉我具体产品、对象和语气，我再按你的风格改一版。";
        }
        if (q.contains("书")) return "推荐三本：《人类简史》讲大历史，《活着》讲人的韧性，《代码大全》讲工程习惯。先挑一本读 30 页再决定要不要继续。";
        if (q.contains("宇宙")) return "主流说法是大爆炸：约 138 亿年前，空间从极高温高密状态开始膨胀，逐步形成基本粒子、原子、恒星与星系。\n\n这只是最被支持的模型，宇宙之前有没有“之前”，目前还没有定论。";
        if (q.contains("一战") || q.contains("第一次世界大战")) return "起因可归为四点：\n· 列强争霸与殖民矛盾\n· 军备竞赛与同盟体系\n· 民族主义与巴尔干火药桶\n· 萨拉热窝事件成为导火索\n\n1914 年开战，1918 年以同盟国失败结束。";
        if (q.contains("新闻")) return "当前未接入联网搜索，先把要闻标题或链接发我，我帮你提炼成三条要点。";
        if (q.contains("诗")) return "《秋意》\n风从街角来，卷走最后一片黄叶。\n路灯亮起的瞬间，影子比昨天更长了一点。";
        if (q.length() > 0 && q.length() <= 12) return "关于「" + q + "」，我先给一个简版答案：核心在于先明确目标，再拆成可执行的两三步。\n\n你可以补充一点背景，我再展开说明。";
        return "我收到了这条内容。\n\n当前是本地演示模式：到「设置」填写接口地址、模型和 API Key 后，就会走真实模型的流式回答。\n先告诉我你想解决的具体问题，我可以帮你梳理思路。";
    }
    /* ---------------- 气泡渲染 ---------------- */

    private int maxBubbleWidth() {
        int w = getResources().getDisplayMetrics().widthPixels;
        return (int) (w * 0.74f);
    }

    private void addUserMessage(String text, boolean persist) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);

        TextView bubble = Ui.text(this, text, 14, 0xFFFFFFFF, false);
        bubble.setLineSpacing(Ui.dp(this, 3), 1f);
        bubble.setMaxWidth(maxBubbleWidth());
        bubble.setBackground(Ui.gradientCorners(Ui.MINT, Ui.BRAND, Ui.dp(this, 16),
                Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16)));
        Ui.elevate(bubble, this, 2f);
        bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        attachMenu(bubble, text, row, "user");
        row.addView(bubble);
        messages.addView(row);

        if (persist) {
            Store.addMessage(this, sid, "user", text);
        }
        scrollBottom();
    }

    private TextView addAiPlaceholder() {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);
        row.setGravity(Gravity.TOP);

        AvatarView av = new AvatarView(this);
        av.config(agentName, 0, Ui.BRAND, Ui.MINT);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        alp.rightMargin = Ui.dp(this, 8);
        av.setLayoutParams(alp);
        row.addView(av);

        TextView bubble = Ui.text(this, " ", 14, Ui.textMain(this), false);
        bubble.setLineSpacing(Ui.dp(this, 3), 1f);
        bubble.setMaxWidth(maxBubbleWidth() - Ui.dp(this, 38));
        bubble.setBackground(Ui.cardCorners(this, 6, 16, 16, 16));
        Ui.elevate(bubble, this, 2f);
        bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        row.addView(bubble);
        messages.addView(row);
        typingView = bubble;
        scrollBottom();
        return bubble;
    }

    private void addAiMessage(String text, boolean persist) {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);
        row.setGravity(Gravity.TOP);

        AvatarView av = new AvatarView(this);
        av.config(agentName, 0, Ui.BRAND, Ui.MINT);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        alp.rightMargin = Ui.dp(this, 8);
        av.setLayoutParams(alp);
        row.addView(av);

        TextView bubble = Ui.text(this, "", 14, Ui.textMain(this), false);
        bubble.setText(md(text));
        bubble.setLineSpacing(Ui.dp(this, 3), 1f);
        bubble.setMaxWidth(maxBubbleWidth() - Ui.dp(this, 38));
        bubble.setBackground(Ui.cardCorners(this, 6, 16, 16, 16));
        Ui.elevate(bubble, this, 2f);
        bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        attachMenu(bubble, text, row, "ai");
        row.addView(bubble);
        messages.addView(row);

        if (persist) Store.addMessage(this, sid, "ai", text);
        scrollBottom();
    }

    private void attachMenu(final TextView bubble, final String raw,
                            final LinearLayout row, final String role) {
        bubble.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                String[] items = {"复制", "收藏", "朗读", "引用回复", "分享", "重新生成", "删除这条", "多选删除…"};
                new AlertDialog.Builder(ChatActivity.this)
                        .setItems(items, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                if (which == 0) {
                                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                                    cm.setPrimaryClip(ClipData.newPlainText("yuzhou", raw));
                                    toast("已复制");
                                } else if (which == 1) {
                                    Store.addFavorite(ChatActivity.this, raw);
                                    toast("已收藏，可在「我的-收藏」查看");
                                } else if (which == 2) {
                                    speak(raw);
                                } else if (which == 3) {
                                    quote(raw);
                                } else if (which == 4) {
                                    share(raw);
                                } else if (which == 5) {
                                    regenerate(raw, role);
                                } else if (which == 6) {
                                    Store.deleteMessage(ChatActivity.this, sid, role, raw);
                                    messages.removeView(row);
                                    toast("已删除这条");
                                } else if (which == 7) {
                                    showMultiSelect();
                                }
                            }
                        }).show();
                return true;
            }
        });
    }

    /** 多选批量删除 */
    private void showMultiSelect() {
        final List<Store.Msg> all = Store.messages(this, sid);
        if (all.isEmpty()) { toast("没有可以删除的消息"); return; }
        String[] labels = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            Store.Msg m = all.get(i);
            String body = m.text == null ? "" : m.text.replace("\n", " ");
            if (body.length() > 28) body = body.substring(0, 28) + "…";
            labels[i] = ("user".equals(m.role) ? "我：" : "AI：") + body;
        }
        final boolean[] checked = new boolean[all.size()];
        new AlertDialog.Builder(this)
                .setTitle("多选删除")
                .setMultiChoiceItems(labels, checked,
                        new android.content.DialogInterface.OnMultiChoiceClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which, boolean isChecked) {
                                checked[which] = isChecked;
                            }
                        })
                .setPositiveButton("删除选中", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        List<Store.Msg> keep = new ArrayList<>();
                        int removed = 0;
                        for (int i = 0; i < all.size(); i++) {
                            if (checked[i]) removed++;
                            else keep.add(all.get(i));
                        }
                        if (removed == 0) { toast("没有选中任何消息"); return; }
                        Store.saveMessages(ChatActivity.this, sid, keep);
                        rebuildMessages(keep);
                        toast("已删除 " + removed + " 条");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 重新生成：以该条 AI 回复之前的上下文重跑一次 */
    private void regenerate(String raw, String role) {
        if (generating) { toast("请先停止当前生成"); return; }
        List<Store.Msg> all = Store.messages(this, sid);
        for (int i = all.size() - 1; i >= 0; i--) {
            if ("ai".equals(all.get(i).role) && all.get(i).text.equals(raw)) {
                all.remove(i);
                break;
            }
        }
        Store.saveMessages(this, sid, all);
        rebuildMessages(all);
        if (all.isEmpty()) return;
        List<String[]> history = new ArrayList<>();
        for (Store.Msg m : all) {
            history.add(new String[]{"user".equals(m.role) ? "user" : "assistant", m.text});
        }
        final TextView bubble = addAiPlaceholder();
        generating = true;
        refreshSendStyle();
        if (!llm.hasKey(this)) {
            demoReply(lastUserText(all), bubble);
        } else {
            streamInto(bubble, history);
        }
    }

    private String lastUserText(List<Store.Msg> all) {
        for (int i = all.size() - 1; i >= 0; i--) {
            if ("user".equals(all.get(i).role)) return all.get(i).text;
        }
        return "";
    }

    /** 清空消息区并按给定列表重建 */
    private void rebuildMessages(List<Store.Msg> all) {
        messages.removeAllViews();
        for (Store.Msg m : all) {
            if ("user".equals(m.role)) {
                if (m.text != null && m.text.startsWith("[图片]")) addUserImage(m.text.substring(4), false);
                else addUserMessage(m.text, false);
            } else {
                addAiMessage(m.text, false);
            }
        }
        scrollBottom();
    }

    private void scrollBottom() {
        scroll.post(new Runnable() {
            @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); }
        });
    }

    /* ---------------- Markdown 轻渲染 ---------------- */

    /* ---------------- 会话更多：导出 / 清空 ---------------- */

    private void sessionMore() {
        String[] items = {"导出 Markdown", "导出纯文本", "清空本会话"};
        new AlertDialog.Builder(this).setItems(items, new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface d, int w) {
                if (w == 0) export(true);
                else if (w == 1) export(false);
                else clearConversation();
            }
        }).show();
    }

    /** 把整段对话落到文件并分享出去（无存储权限依赖，走分享 Intent） */
    private void export(boolean markdown) {
        List<Store.Msg> all = Store.messages(this, sid);
        if (all.isEmpty()) { toast("本会话还没有消息"); return; }
        StringBuilder sb = new StringBuilder();
        if (markdown) sb.append("# ").append(agentName).append("\n\n");
        for (Store.Msg m : all) {
            if ("user".equals(m.role)) {
                if (markdown) sb.append("**我**\n\n");
                sb.append(m.text);
            } else {
                if (markdown) sb.append("\n**").append(agentName).append("**\n\n");
                else sb.append(agentName).append("：");
                sb.append(m.text);
            }
            sb.append("\n\n");
        }
        String ext = markdown ? ".md" : ".txt";
        String safe = agentName.replaceAll("[\\\\/:*?\"<>|]", "_");
        try {
            java.io.File dir = getExternalFilesDir("export");
            if (dir == null) dir = new java.io.File(getFilesDir(), "export");
            if (!dir.exists()) dir.mkdirs();
            java.io.File f = new java.io.File(dir, safe + "-" + System.currentTimeMillis() + ext);
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.flush();
            fos.close();
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType(markdown ? "text/markdown" : "text/plain");
            share.putExtra(Intent.EXTRA_STREAM, android.net.Uri.fromFile(f));
            share.putExtra(Intent.EXTRA_TEXT, sb.length() > 2000 ? sb.substring(0, 2000) : sb.toString());
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "导出对话"));
            toast("已导出：" + f.getName());
        } catch (Throwable t) {
            toast("导出失败：" + t.getMessage());
        }
    }

    private void clearConversation() {
        new AlertDialog.Builder(this).setTitle("清空本会话")
                .setMessage("会删除这条会话里的全部消息，不可恢复。")
                .setPositiveButton("清空", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        Store.clearMessages(ChatActivity.this, sid);
                        messages.removeAllViews();
                        loadHistory();
                        toast("已清空");
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    static SpannableStringBuilder md(String s) {
        SpannableStringBuilder sb = new SpannableStringBuilder(s);
        // 代码块 ``` ... ``` → 等宽字体 + 浅底色
        int k2 = 0;
        while (true) {
            int a = sb.toString().indexOf("```", k2);
            if (a < 0) break;
            int b = sb.toString().indexOf("```", a + 3);
            if (b < 0) break;
            sb.setSpan(new android.text.style.TypefaceSpan("monospace"), a, b + 3, 0);
            sb.setSpan(new BackgroundColorSpan(0x14303A54), a, b + 3, 0);
            k2 = b + 3;
        }
        int i = 0;
        while (true) {
            int a = sb.toString().indexOf("**", i);
            if (a < 0) break;
            int b = sb.toString().indexOf("**", a + 2);
            if (b < 0) break;
            sb.setSpan(new StyleSpan(Typeface.BOLD), a, b + 2, 0);
            i = b + 2;
        }
        int k = 0;
        // 行级样式：标题加粗放大、无序列表加项目符号
        String str = sb.toString();
        int ls = 0;
        while (ls < str.length()) {
            int nl = str.indexOf('\n', ls);
            if (nl < 0) nl = str.length();
            String line = str.substring(ls, nl).trim();
            if (line.startsWith("### ")) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), ls, nl, 0);
                sb.setSpan(new android.text.style.RelativeSizeSpan(1.06f), ls, nl, 0);
            } else if (line.startsWith("## ") || line.startsWith("# ")) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), ls, nl, 0);
                sb.setSpan(new android.text.style.RelativeSizeSpan(1.15f), ls, nl, 0);
            } else if (line.startsWith("- ") || line.startsWith("* ")) {
                sb.setSpan(new android.text.style.BulletSpan(22), ls, nl, 0);
            }
            ls = nl + 1;
        }
        while (true) {
            int a = sb.toString().indexOf("`", k);
            if (a < 0) break;
            int b = sb.toString().indexOf("`", a + 1);
            if (b < 0) break;
            sb.setSpan(new BackgroundColorSpan(0x1A4F6BFF), a, b + 1, 0);
            k = b + 1;
        }
        return sb;
    }

    /* ---------------- 朗读 / 工具 ---------------- */

    private void readLast() {
        List<Store.Msg> list = Store.messages(this, sid);
        for (int i = list.size() - 1; i >= 0; i--) {
            if ("ai".equals(list.get(i).role)) { speak(list.get(i).text); return; }
        }
        toast("还没有可以朗读的回复");
    }

    private void speak(String text) {
        if (tts == null) { toast("朗读引擎未就绪"); return; }
        tts.setLanguage(Locale.CHINA);
        tts.setPitch(Store.voicePitch(this));
        tts.setSpeechRate(Store.voiceRate(this));
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        toast("开始朗读");
    }

    /** 引用回复：把被引用内容带进输入框 */
    private void quote(String text) {
        String s = text == null ? "" : text.replace("\n", " ").trim();
        if (s.length() > 80) s = s.substring(0, 80) + "…";
        input.setText(">" + s + "\n");
        input.setSelection(input.getText().length());
        input.requestFocus();
        if (input instanceof EditText) {
            input.postDelayed(new Runnable() {
                @Override public void run() {
                    InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    im.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 150);
        }
        toast("已引用，可直接输入你的问题");
    }

    /** 分享 / 转发 */
    private void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        try {
            startActivity(Intent.createChooser(i, "分享到"));
        } catch (Throwable e) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("yuzhou", text));
            toast("没有可分享的应用，已复制到剪贴板");
        }
    }

    private void hideIme() {
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        im.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    private void stopTyping() {
        if (typingTick != null) ui.removeCallbacks(typingTick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        Notifier.clear(this);
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        llm.stop();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}