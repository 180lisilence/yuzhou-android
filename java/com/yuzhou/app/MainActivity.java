package com.yuzhou.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;


import java.util.ArrayList;
import java.util.List;

/** 主界面：对话 / 发现 / 创建 / 通知 / 我的 */
public class MainActivity extends BaseActivity {

    private FrameLayout content;
    private TextView title;
    private NavBarView nav;
    private LinearLayout pageChat, pageDiscover, pageCreate, pageNotice, pageMine;
    private ListView convList;
    private final List<Store.Session> data = new ArrayList<>();
    private ConvAdapter adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.pageBg(this));
        root.setPadding(0, 0, 0, Ui.navBarHeight(this));

        root.addView(buildTopBar());
        root.addView(Ui.divider(this, 1));

        content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(content);

        pageChat = buildChatPage();
        pageDiscover = buildDiscoverPage();
        pageCreate = buildCreatePage();
        pageNotice = buildNoticePage();
        pageMine = buildMinePage();
        content.addView(pageChat);
        content.addView(pageDiscover);
        content.addView(pageCreate);
        content.addView(pageNotice);
        content.addView(pageMine);
        pageDiscover.setVisibility(View.GONE);
        pageCreate.setVisibility(View.GONE);
        pageNotice.setVisibility(View.GONE);
        pageMine.setVisibility(View.GONE);

        // 悬浮胶囊导航（不贴底，留边距，圆端）
        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.HORIZONTAL);
        navWrap.setBackground(Ui.round(Ui.cardBg(this), Ui.dp(this, 30), Ui.cardLine(this), Ui.dp(this, 1)));
        Ui.elevate(navWrap, this, 12f);
        nav = new NavBarView(this);
        navWrap.addView(nav, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 54)));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.leftMargin = Ui.dp(this, 12);
        wlp.rightMargin = Ui.dp(this, 12);
        wlp.bottomMargin = Ui.dp(this, 8);
        root.addView(navWrap, wlp);
        nav.setListener(new NavBarView.OnTabClick() {
            @Override public void onTab(int index) { showPage(index); }
        });
        setContentView(root);
        Update.checkSilently(this);
        showChangelogIfNeeded();
        askNotificationPermission();
    }

    /** Android 13+ 需要用户授予通知权限，否则后台回复完成提醒发不出来 */
    private void askNotificationPermission() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
            }
        } catch (Throwable ignored) { }
    }

    /** 升级后首次启动展示更新日志，同一版本只弹一次 */
    private void showChangelogIfNeeded() {
        int code = Update.localCode(this);
        if (Store.shownChangelog(this) >= code) return;
        Store.setShownChangelog(this, code);
        String notes;
        if (code >= 22) {
            notes = "· 发现页新增「今日灵感」横幅，点一下直接把问题带进对话\n"
                    + "· 我的资料卡在素纸下改为装订线样式，菜单去掉表情换成朱砂点\n"
                    + "· 聊天页离开底部时浮出「↓ 最新」，一键回到底\n"
                    + "· 增量升级自适应：补丁过大时自动改走全量，不再劣化下载";
        } else if (code >= 21) {
            notes = "· 两套原创界面并存：设置-外观可切「墨航 / 素纸」\n"
                    + "· 素纸：左对齐大标题、置顶朱砂竖条、6dp 方角、低饱和头像\n"
                    + "· 会话导出为 Markdown / 纯文本，一键分享\n"
                    + "· 发图片支持一次多选，气泡内点开看大图\n"
                    + "· AI 回复支持标题/列表/代码块的排版渲染\n"
                    + "· 通知栏可「直接回复」，回完自动发送\n"
                    + "· 新增桌面小组件：新对话一键直达\n"
                    + "· 会话可打标签，列表里直接看到\n"
                    + "· 提示词库可自建与删除\n"
                    + "· 朗读音色四档可切（温和/标准/明快/庄重）\n"
                    + "· 增量升级（YZD1 块级差分，几十 KB 出包）\n"
                    + "· 灰度比例可本地覆盖，崩溃面板已上线";
        } else if (code >= 9) {
            notes = "· 消息长按新增「重新生成」「删除这条」\n"
                    + "· 接口失败可直接点气泡重试\n"
                    + "· 主题支持跟随系统（浅色/深色三档）\n"
                    + "· 启动静默检查更新，我的页显示「新」红点\n"
                    + "· 下载支持断点续传与失败重试\n"
                    + "· 崩溃日志可在设置页查看\n"
                    + "· 智能体支持编辑与删除\n"
                    + "· 图片可发出并点击看大图\n"
                    + "· 接口连通性可一键测试";
        } else {
            return;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("更新到 " + Update.localName(this))
                .setMessage(notes)
                .setPositiveButton("开始使用", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadSessions();
        refreshBadge();
        if (title != null) title.setText(TITLES[tab]);
    }

    private int tab = 0;
    private static final String[] TITLES = {"对话", "发现", "创建", "通知", "我的"};

    private View buildTopBar() {
        if (Ui.paper(this)) return buildTopBarPaper();
        FrameLayout header = new FrameLayout(this);
        header.setBackgroundColor(Ui.cardBg(this));
        LinearLayout left = Ui.row(this);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 44));
        llp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        llp.leftMargin = Ui.dp(this, 10);
        left.setLayoutParams(llp);
        ImageView settings = Ui.icon(this, R.drawable.ic_more, 22);
        settings.setColorFilter(Ui.textMain(this));
        settings.setContentDescription("设置");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        left.addView(settings);
        header.addView(left);

        title = Ui.text(this, "对话", 18, Ui.textMain(this), true);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.CENTER;
        title.setLayoutParams(tlp);
        header.addView(title);

        LinearLayout right = Ui.row(this);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 44));
        rlp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        rlp.rightMargin = Ui.dp(this, 12);
        right.setLayoutParams(rlp);
        ImageView search = Ui.icon(this, R.drawable.ic_search, 22);
        search.setColorFilter(Ui.textMain(this));
        search.setContentDescription("搜索");
        search.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        search.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        ImageView plus = Ui.icon(this, R.drawable.ic_plus, 22);
        plus.setColorFilter(Ui.textMain(this));
        plus.setContentDescription("新建对话");
        plus.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { newChat(); }
        });
        right.addView(search);
        right.addView(plus);
        header.addView(right);

        header.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));
        return header;
    }
    /** 素纸：左对齐大标题顶栏，无居中标题 */
    private View buildTopBarPaper() {
        FrameLayout header = new FrameLayout(this);
        header.setBackgroundColor(Ui.CHAT_BG);

        LinearLayout leftCol = Ui.column(this);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT);
        clp.gravity = Gravity.LEFT;
        clp.leftMargin = Ui.dp(this, 18);
        leftCol.setLayoutParams(clp);
        leftCol.setGravity(Gravity.CENTER_VERTICAL);
        title = Ui.text(this, TITLES[0], Ui.T_DISPLAY, Ui.textMain(this), true);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        leftCol.addView(title);
        header.addView(leftCol);

        LinearLayout right = Ui.row(this);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 44));
        rlp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        rlp.rightMargin = Ui.dp(this, 12);
        right.setLayoutParams(rlp);
        ImageView search = Ui.icon(this, R.drawable.ic_search, 22);
        search.setColorFilter(Ui.textSub(this));
        search.setContentDescription("搜索");
        search.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        search.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        ImageView plus = Ui.icon(this, R.drawable.ic_plus, 22);
        plus.setColorFilter(Ui.BRAND);
        plus.setContentDescription("新建对话");
        plus.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { newChat(); }
        });
        right.addView(search);
        right.addView(plus);
        header.addView(right);

        header.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 64)));
        return header;
    }

    /* ---------------- 通用 ---------------- */

    private void showPage(int index) {
        pageChat.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        pageDiscover.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        pageCreate.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        pageNotice.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
        pageMine.setVisibility(index == 4 ? View.VISIBLE : View.GONE);
        String[] titles = {"对话", "发现", "创建", "通知", "我的"};
        tab = index;
        title.setText(TITLES[index]);
        if (index == 3) fillNotices();
    }

    private void refreshBadge() {
        int n = Store.unreadCount(this);
        if (n > 0) nav.setContentDescription("有 " + n + " 条未读通知");
        else nav.setContentDescription("底部导航");
    }

    private void reloadSessions() {
        data.clear();
        for (Store.Session s : Store.sessions(this)) {
            if (!s.archived) data.add(s);
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void newChat() {
        Store.Session s = Store.addSession(this, "语舟", "新的对话", Ui.BRAND);
        openChat(s);
    }

    private void openChat(Store.Session s) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra("name", s.name);
        i.putExtra("sid", s.id);
        startActivity(i);
    }

    /* ---------------- 对话页 ---------------- */

    private LinearLayout buildChatPage() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Ui.pageBg(this));

        convList = new ListView(this);
        convList.setDivider(null);
        convList.setDividerHeight(0);
        convList.setSelector(new android.graphics.drawable.ColorDrawable(0x00000000));
        convList.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        convList.setClipToPadding(false);
        adapter = new ConvAdapter();
        convList.setAdapter(adapter);
        page.addView(convList, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout holder = Ui.column(this);
        holder.addView(page, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        return holder;
    }

    private class ConvAdapter extends BaseAdapter {
        @Override public int getCount() { return data.size(); }
        @Override public Object getItem(int i) { return data.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(final int pos, View convert, ViewGroup parent) {
            LinearLayout outer = Ui.column(MainActivity.this);
            outer.setPadding(Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 5),
                    Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 5));

            LinearLayout row = Ui.row(MainActivity.this);
            row.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 13),
                    Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 13));
            row.setBackground(Ui.card(MainActivity.this, 16));
            Ui.elevate(row, MainActivity.this, 1.5f);
            outer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            final Store.Session s = data.get(pos);

            if (Ui.paper(MainActivity.this) && s.pinned) {
                View strip = new View(MainActivity.this);
                strip.setBackgroundColor(Ui.BRAND);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        Ui.dp(MainActivity.this, 3), LinearLayout.LayoutParams.MATCH_PARENT);
                slp.rightMargin = Ui.dp(MainActivity.this, 11);
                strip.setLayoutParams(slp);
                row.addView(strip);
            }

            AvatarView av = new AvatarView(MainActivity.this);
            int sz = Ui.dp(MainActivity.this, 48);
            av.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            av.config(s.name, 1, s.color, Ui.alphaColor(s.color, 190));
            row.addView(av);

            LinearLayout texts = Ui.column(MainActivity.this);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = Ui.dp(MainActivity.this, 12);
            texts.setLayoutParams(tlp);

            LinearLayout nameRow = Ui.row(MainActivity.this);
            String showName = s.name;
            if (!s.pinned && dupName(s.name) > 1) {
                int idx = indexOfSameName(s);
                showName = s.name + " · " + idx;
            }
            TextView name = Ui.text(MainActivity.this, showName, 15, Ui.textMain(MainActivity.this), true);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nlp0 = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            name.setLayoutParams(nlp0);
            nameRow.addView(name);
            if (s.pinned) {
                TextView tag = Ui.text(MainActivity.this, "置顶", 10, Ui.BRAND, false);
                tag.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 26), Ui.dp(MainActivity.this, 4)));
                tag.setPadding(Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 1),
                        Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 1));
                LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                glp.leftMargin = Ui.dp(MainActivity.this, 6);
                tag.setLayoutParams(glp);
                nameRow.addView(tag);
            }
            texts.addView(nameRow);

            TextView desc = Ui.text(MainActivity.this, s.desc, 13, Ui.textSub(MainActivity.this), false);
            desc.setMaxLines(1);
            desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = Ui.dp(MainActivity.this, 5);
            desc.setLayoutParams(dlp);
            texts.addView(desc);

            String tg = Store.tag(MainActivity.this, s.id);
            if (tg.length() > 0) {
                TextView chipT = Ui.text(MainActivity.this, "# " + tg, Ui.T_CAP, Ui.BRAND, false);
                chipT.setBackground(Ui.round(Ui.alphaColor(Ui.BRAND, 18), Ui.dp(MainActivity.this, 4)));
                chipT.setPadding(Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 1),
                        Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 1));
                LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tgp.topMargin = Ui.dp(MainActivity.this, 4);
                chipT.setLayoutParams(tgp);
                texts.addView(chipT);
            }
            row.addView(texts);

            TextView time = Ui.text(MainActivity.this, s.time, 11, Ui.textHint(MainActivity.this), false);
            LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                    Ui.dp(MainActivity.this, 54), LinearLayout.LayoutParams.WRAP_CONTENT);
            timeLp.leftMargin = Ui.dp(MainActivity.this, 8);
            time.setLayoutParams(timeLp);
            time.setGravity(Gravity.RIGHT | Gravity.TOP);
            time.setMaxLines(1);
            row.addView(time);

            Ui.ripple(row, MainActivity.this, 16);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openChat(s); }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { sessionMenu(s); return true; }
            });
            return outer;
        }
    }

    private int dupName(String name) {
        int n = 0;
        for (Store.Session s : data) if (s.name.equals(name)) n++;
        return n;
    }

    private int indexOfSameName(Store.Session target) {
        int n = 0;
        for (Store.Session s : data) {
            if (s.name.equals(target.name)) {
                n++;
                if (s == target) return n;
            }
        }
        return 1;
    }

    private void sessionMenu(final Store.Session s) {
        String[] items = {s.pinned ? "取消置顶" : "置顶", "上移", "下移", "重命名",
                "设置标签", "清空消息", "归档", "删除会话"};
        new AlertDialog.Builder(this).setItems(items, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int which) {
                if (which == 0) {
                    Store.togglePin(MainActivity.this, s.id);
                    reloadSessions();
                } else if (which == 1) {
                    Store.moveSession(MainActivity.this, s.id, -1);
                    reloadSessions();
                } else if (which == 2) {
                    Store.moveSession(MainActivity.this, s.id, 1);
                    reloadSessions();
                } else if (which == 3) {
                    renameDialog(s);
                } else if (which == 4) {
                    tagDialog(s);
                } else if (which == 5) {
                    Store.saveMessages(MainActivity.this, s.id, new ArrayList<Store.Msg>());
                    toast("已清空消息");
                    reloadSessions();
                } else if (which == 6) {
                    Store.setArchived(MainActivity.this, s.id, true);
                    toast("已归档，可在「我的 - 会话归档」查看");
                    reloadSessions();
                } else {
                    confirmDelete(s);
                }
            }
        }).show();
    }

    private void renameDialog(final Store.Session s) {
        final EditText et = new EditText(this);
        et.setText(s.name);
        et.setSelection(s.name.length());
        new AlertDialog.Builder(this)
                .setTitle("重命名会话")
                .setView(et)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String v = et.getText().toString().trim();
                        if (v.length() > 0) {
                            Store.updateSession(MainActivity.this, s.id, v, null);
                            reloadSessions();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void tagDialog(final Store.Session s) {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setText(Store.tag(this, s.id));
        et.setHint("例如：工作 / 学习 / 灵感");
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("会话标签")
                .setView(et)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Store.setTag(MainActivity.this, s.id, et.getText().toString().trim());
                        reloadSessions();
                    }
                })
                .setNeutralButton("清除", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Store.setTag(MainActivity.this, s.id, "");
                        reloadSessions();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmDelete(final Store.Session s) {
        new AlertDialog.Builder(this)
                .setTitle("删除会话")
                .setMessage("删除后，该会话的消息将不可恢复。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Store.deleteSession(MainActivity.this, s.id);
                        reloadSessions();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
    /* ---------------- 发现页 ---------------- */

    private LinearLayout buildDiscoverPage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.pageBg(this));
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 24));

        // 顶部搜索条
        LinearLayout searchBar = Ui.row(this);
        searchBar.setBackground(Ui.card(this, 22));
        Ui.elevate(searchBar, this, 1f);
        searchBar.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView searchIcon = Ui.icon(this, R.drawable.ic_search, 16);
        searchBar.addView(searchIcon);
        TextView searchHint = Ui.text(this, "搜索智能体 / 工具 / 记录", 13, Ui.textHint(this), false);
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        shlp.leftMargin = Ui.dp(this, 8);
        searchHint.setLayoutParams(shlp);
        searchBar.addView(searchHint);
        searchBar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        page.addView(searchBar);

        // 今日灵感横幅：墨航渐变 / 素纸朱砂色带
        LinearLayout banner = Ui.column(this);
        if (Ui.paper(this)) {
            banner.setBackground(Ui.round(Ui.BRAND, Ui.dp(this, 2)));
        } else {
            banner.setBackground(Ui.gradient(Ui.BRAND_DEEP, Ui.BRAND, Ui.dp(this, 16)));
        }
        Ui.elevate(banner, this, 2f);
        banner.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams banlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        banlp.topMargin = Ui.dp(this, 12);
        banner.setLayoutParams(banlp);
        banner.addView(Ui.text(this, Ui.paper(this) ? "今日灵感" : "今日灵感 · 换一种问法",
                Ui.T_TITLE, 0xFFFFFFFF, true));
        TextView banSub = Ui.text(this, "试试让 AI 用三个比喻解释你手头最难的一件事", Ui.T_SUB, 0xD9FFFFFF, false);
        banSub.setLayoutParams(margTop(5));
        banner.addView(banSub);
        banner.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(MainActivity.this, ChatActivity.class);
                it.putExtra("name", "语舟");
                it.putExtra("sid", "s1");
                it.putExtra("prompt", "用三个不同的比喻解释「我手头最难的一件事」，然后告诉我哪个比喻最贴切");
                startActivity(it);
            }
        });
        page.addView(banner);

        TextView toolsTitle = Ui.text(this, "创作工具", 16, Ui.textMain(this), true);
        toolsTitle.setLayoutParams(margTop(16));
        page.addView(toolsTitle);

        String[] tools = {"AI 生图", "帮我写作", "音乐生成", "翻译"};
        String[] toolDesc = {"一句话出图", "文案/报告/脚本", "哼一句就能唱", "中英日韩互译"};
        String[] toolColor = {"#FF8FA0", "#7EA2FF", "#B48CFF", "#5FD3A6"};
        android.widget.HorizontalScrollView toolScroll = new android.widget.HorizontalScrollView(this);
        toolScroll.setHorizontalScrollBarEnabled(false);
        toolScroll.setLayoutParams(margTop(10));
        LinearLayout grid = Ui.row(this);
        grid.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
        for (int idx = 0; idx < tools.length; idx++) {
            final int fi = idx;
            LinearLayout card = Ui.column(this);
            card.setBackground(Ui.card(this, 16));
            Ui.elevate(card, this, 2f);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 132),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 10);
            card.setLayoutParams(lp);

            View dot = new View(this);
            int c1 = android.graphics.Color.parseColor(toolColor[idx]);
            dot.setBackground(Ui.gradient(c1, Ui.alphaColor(c1, 60), Ui.dp(this, 19)));
            dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
            card.addView(dot);

            TextView t = Ui.text(this, tools[idx], 15, Ui.textMain(this), true);
            t.setLayoutParams(margTop(11));
            card.addView(t);

            TextView d = Ui.text(this, toolDesc[idx], 12, Ui.textSub(this), false);
            d.setLayoutParams(margTop(4));
            card.addView(d);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openTool(tools[fi]); }
            });
            grid.addView(card);
        }
        toolScroll.addView(grid);
        page.addView(toolScroll);

        LinearLayout recHead = Ui.row(this);
        recHead.setLayoutParams(margTop(22));
        TextView sec2 = Ui.text(this, "为你推荐", 16, Ui.textMain(this), true);
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sec2.setLayoutParams(s2lp);
        recHead.addView(sec2);
        TextView shuffle = Ui.text(this, "换一批 ⟳", 12, Ui.BRAND, false);
        shuffle.setBackground(Ui.card(this, 12));
        shuffle.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        recHead.addView(shuffle);
        page.addView(recHead);

        final LinearLayout recBox = Ui.column(this);
        page.addView(recBox);
        fillRecommend(recBox);
        shuffle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                recBatch = (recBatch + 1) % AGENT_BATCHES.length;
                recBox.removeAllViews();
                fillRecommend(recBox);
            }
        });

        scroll.addView(page);
        LinearLayout holder = Ui.column(this);
        holder.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        return holder;
    }

    /** 推荐分三批轮换 */
    private static final String[][] AGENT_BATCHES = {
            {"英语学习助手|今天一起练口语", "超爱聊天的小宁|陪你聊到半夜",
             "全能写作助手|文案报告一把抓", "每日星座|看今天的运势",
             "情感建议|恋爱问题来找我", "AI 图片生成|描述一句话就出图"},
            {"代码助手|看懂每一行在做什么", "翻译官|中英日韩随时切",
             "读书搭子|陪你读一本好书", "健身教练|今天练哪块肌肉",
             "职场顾问|汇报与沟通怎么讲", "旅行规划|行程一步步排"},
            {"塔罗占卜|看看今天适合做什么", "学习规划|把目标拆成日程",
             "面试模拟|一问一答练一遍", "理财记账|教你把钱理清",
             "诗词大会|陪你对一句诗", "冷笑话大王|随时丢个包袱"},
    };
    private int recBatch = 0;

    private void fillRecommend(LinearLayout box) {
        String[] batch = AGENT_BATCHES[recBatch];
        for (int i = 0; i < batch.length; i += 2) {
            LinearLayout row = Ui.row(this);
            row.setLayoutParams(margTop(10));
            for (int k = 0; k < 2; k++) {
                final int idx = i + k;
                final String[] split = batch[idx].split("\\|");
                final String agentName = split[0];
                LinearLayout card = Ui.column(this);
                card.setBackground(Ui.card(this, 16));
                Ui.elevate(card, this, 1.5f);
                card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
                card.setMinimumHeight(Ui.dp(this, 104));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = Ui.dp(this, k == 0 ? 10 : 0);
                card.setLayoutParams(lp);

                LinearLayout head = Ui.row(this);
                AvatarView av = new AvatarView(this);
                int s = Ui.dp(this, 38);
                av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
                av.config(agentName, 1, 0xFF4F6BFF, Ui.MINT);
                head.addView(av);
                TextView name = Ui.text(this, agentName, 13, Ui.textMain(this), true);
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                nlp.leftMargin = Ui.dp(this, 10);
                nlp.rightMargin = Ui.dp(this, 2);
                name.setLayoutParams(nlp);
                head.addView(name);
                card.addView(head);

                TextView d = Ui.text(this, split.length > 1 ? split[1] : "", 11, Ui.textSub(this), false);
                d.setLayoutParams(margTop(10));
                card.addView(d);

                Ui.ripple(card, this, 16);
                card.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Intent it = new Intent(MainActivity.this, AgentDetailActivity.class);
                        it.putExtra("name", agentName);
                        startActivity(it);
                    }
                });
                row.addView(card);
            }
            box.addView(row);
        }
    }    private void openTool(String tool) {
        if ("AI 生图".equals(tool) || "帮我写作".equals(tool) || "翻译".equals(tool)
                || "智能翻译".equals(tool)) {
            Intent i = new Intent(this, ChatActivity.class);
            if ("AI 生图".equals(tool)) {
                i.putExtra("name", "AI 图片生成");
                i.putExtra("sid", "s_img");
                i.putExtra("prompt", "画一张图：");
            } else if ("帮我写作".equals(tool)) {
                i.putExtra("name", "全能写作助手");
                i.putExtra("sid", "s_txt");
                i.putExtra("prompt", "帮我写：");
            } else {
                i.putExtra("name", "翻译助手");
                i.putExtra("sid", "s_tr");
                i.putExtra("prompt", "请翻译：");
            }
            startActivity(i);
            return;
        }
        // 音乐生成 / 视频生成 / PPT 生成 等：统一的创作工具页，真调接口并保存到创作记录
        Intent i = new Intent(this, ToolActivity.class);
        i.putExtra("tool", tool);
        startActivity(i);
    }

    /* ---------------- 创建页 ---------------- */

    private LinearLayout buildCreatePage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.pageBg(this));
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 24));

        page.addView(Ui.text(this, "开始创作", 16, Ui.textMain(this), true));

        String[] names = {"AI 生图", "帮我写作", "视频生成", "音乐生成", "智能翻译", "PPT 生成"};
        String[] descs = {"一句话生成图片", "文案 / 报告 / 脚本", "文字变视频", "哼一句就能唱", "中英日韩互译", "大纲自动排版"};
        String[] colors = {"#FF8FA0", "#7EA2FF", "#B48CFF", "#5FD3A6", "#FFAE5C", "#5EC8FF"};
        for (int i = 0; i < names.length; i += 2) {
            LinearLayout row = Ui.row(this);
            row.setLayoutParams(margTop(12));
            for (int k = 0; k < 2; k++) {
                final int idx = i + k;
                LinearLayout card = Ui.column(this);
                card.setBackground(Ui.card(this, 16));
                Ui.elevate(card, this, 1.5f);
                card.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = Ui.dp(this, k == 0 ? 10 : 0);
                card.setLayoutParams(lp);

                View dot = new View(this);
                int cc = android.graphics.Color.parseColor(colors[idx]);
                dot.setBackground(Ui.gradient(cc, Ui.alphaColor(cc, 60), Ui.dp(this, 13)));
                dot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
                card.addView(dot);

                TextView t = Ui.text(this, names[idx], 15, Ui.textMain(this), true);
                t.setLayoutParams(margTop(12));
                card.addView(t);

                TextView d = Ui.text(this, descs[idx], 12, Ui.textSub(this), false);
                d.setLayoutParams(margTop(4));
                card.addView(d);

                card.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { openTool(names[idx]); }
                });
                row.addView(card);
            }
            page.addView(row);
        }

        LinearLayout mine = Ui.row(this);
        mine.setBackground(Ui.card(this, 16));
        Ui.elevate(mine, this, 2f);
        mine.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 16);
        mine.setLayoutParams(mlp);
        LinearLayout col = Ui.column(this);
        col.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(Ui.text(this, "自建智能体", 15, Ui.textMain(this), true));
        TextView sub = Ui.text(this, "设定名称和人设，马上拥有专属助手", 12, Ui.textSub(this), false);
        sub.setLayoutParams(margTop(4));
        col.addView(sub);
        mine.addView(col);
        mine.addView(Ui.text(this, "›", 18, Ui.textHint(this), false));
        mine.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AgentEditorActivity.class));
            }
        });
        page.addView(mine);

        TextView all = Ui.text(this, "查看全部创作工具 ›", 13, Ui.BRAND, false);
        all.setGravity(Gravity.CENTER);
        all.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPage(1); }
        });
        all.setLayoutParams(margTop(18));
        page.addView(all);

        scroll.addView(page);
        LinearLayout wrap = Ui.column(this);
        wrap.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        return wrap;
    }
    /* ---------------- 通知页 ---------------- */

    private LinearLayout noticeList;

    private LinearLayout buildNoticePage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.pageBg(this));
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 24));

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.text(this, "全部消息", 15, Ui.textMain(this), true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(t);
        TextView read = Ui.text(this, "全部已读", 12, Ui.BRAND, false);
        read.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.markNoticesRead(MainActivity.this);
                fillNotices();
                refreshBadge();
                toast("已全部标记为已读");
            }
        });
        head.addView(read);
        page.addView(head);

        noticeList = Ui.column(this);
        noticeList.setLayoutParams(margTop(6));
        page.addView(noticeList);

        scroll.addView(page);
        LinearLayout wrap = Ui.column(this);
        wrap.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        fillNotices();
        return wrap;
    }

    private void fillNotices() {
        if (noticeList == null) return;
        noticeList.removeAllViews();
        List<Store.Notice> list = Store.notices(this);
        for (int i = 0; i < list.size(); i++) {
            final Store.Notice n = list.get(i);
            LinearLayout card = Ui.row(this);
            card.setBackground(Ui.card(this, 14));
            Ui.elevate(card, this, 1f);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
            card.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 8);
            card.setLayoutParams(clp);

            View dot = new View(this);
            dot.setBackground(Ui.round(n.read ? Ui.textHint(this) : Ui.BRAND, Ui.dp(this, 4)));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 8), Ui.dp(this, 8));
            dlp.topMargin = Ui.dp(this, 6);
            dlp.rightMargin = Ui.dp(this, 10);
            dot.setLayoutParams(dlp);
            card.addView(dot);

            LinearLayout col = Ui.column(this);
            col.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(Ui.text(this, n.title, 14, Ui.textMain(this), true));
            TextView body = Ui.text(this, n.body, 12, Ui.textSub(this), false);
            body.setLayoutParams(margTop(4));
            col.addView(body);
            card.addView(col);

            TextView tm = Ui.text(this, n.time, 11, Ui.textHint(this), false);
            card.addView(tm);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle(n.title)
                            .setMessage(n.body)
                            .setPositiveButton("知道了", null)
                            .show();
                }
            });
            noticeList.addView(card);
        }
        if (list.isEmpty()) {
            TextView e = Ui.text(this, "暂无通知", 12, Ui.textHint(this), false);
            e.setGravity(Gravity.CENTER);
            e.setLayoutParams(margTop(30));
            noticeList.addView(e);
        }
    }

    /* ---------------- 我的页 ---------------- */

    /** 换头像：一次选字 + 选色，立即生效 */
    private void changeAvatar() {
        final String[] texts = {"语", "舟", "Y", "AI", "☁️"};
        new AlertDialog.Builder(this)
                .setTitle("选择头像文字")
                .setItems(texts, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Store.setAvatarText(MainActivity.this, texts[which]);
                        pickAvatarColor();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickAvatarColor() {
        final String[] names = {"蓝紫", "青绿", "橙粉", "深灰"};
        final int[] colors = {0xFF4F6BFF, 0xFF37B98C, 0xFFE58A63, 0xFF5B6472};
        new AlertDialog.Builder(this)
                .setTitle("选择头像颜色")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Store.setAvatarColor(MainActivity.this, colors[which]);
                        toast("头像已更新，重新进入我的页生效");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }    private LinearLayout buildMinePage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.pageBg(this));
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 24));

        LinearLayout profile = Ui.row(this);
        if (Ui.paper(this)) {
            profile.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 3), Ui.CARD_LINE, Ui.dp(this, 1)));
            profile.setPadding(0, Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20));
        } else {
            profile.setBackground(Ui.gradient(Ui.dark(this) ? 0xFF10201D : 0xFF12312C,
                    Ui.cardBg(this), Ui.dp(this, 18)));
            Ui.elevate(profile, this, 3f);
            profile.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20));
        }
        profile.setGravity(Gravity.CENTER_VERTICAL);
        if (Ui.paper(this)) {
            View bind = new View(this);
            bind.setBackgroundColor(Ui.BRAND);
            LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                    Ui.dp(this, 3), LinearLayout.LayoutParams.MATCH_PARENT);
            blp2.rightMargin = Ui.dp(this, 13);
            bind.setLayoutParams(blp2);
            profile.addView(bind);
        }

        AvatarView av = new AvatarView(this);
        int s = Ui.dp(this, 56);
        av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        av.config(Store.avatarText(this), 1, Store.avatarColor(this), Ui.MINT);
        profile.addView(av);

        LinearLayout info = Ui.column(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = Ui.dp(this, 14);
        info.setLayoutParams(ilp);
        info.addView(Ui.text(this, "语舟用户 8823", 17, Ui.textMain(this), true));
        TextView uid = Ui.text(this, "ID: yuzhou_8823 · 已登录", 12, Ui.textSub(this), false);
        uid.setLayoutParams(margTop(5));
        info.addView(uid);
        profile.addView(info);
        profile.addView(Ui.text(this, "›", 20, Ui.textHint(this), false));
        profile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(MainActivity.this, PagesActivity.class);
                it.putExtra("mode", "account");
                startActivity(it);
            }
        });
        av.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeAvatar(); }
        });
        page.addView(profile);

        LinearLayout stats = Ui.row(this);
        stats.setBackground(Ui.card(this, 14));
        Ui.elevate(stats, this, 1f);
        stats.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 10);
        stats.setLayoutParams(slp);
        String[][] st = {{"会话", String.valueOf(Store.sessions(this).size())},
                {"收藏", String.valueOf(Store.favorites(this).length())},
                {"智能体", String.valueOf(Store.agents(this).length())}};
        for (int i = 0; i < st.length; i++) {
            if (i > 0) {
                View line = new View(this);
                LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                        Ui.dp(this, 1), Ui.dp(this, 26));
                line.setLayoutParams(vlp);
                line.setBackgroundColor(Ui.cardLine(this));
                stats.addView(line);
            }
            LinearLayout cell = Ui.column(this);
            cell.setGravity(Gravity.CENTER);
            cell.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            cell.addView(Ui.text(this, st[i][1], 18, Ui.textMain(this), true));
            TextView lab = Ui.text(this, st[i][0], 11, Ui.textSub(this), false);
            lab.setLayoutParams(margTop(2));
            cell.addView(lab);
            stats.addView(cell);
        }
        page.addView(stats);

        String[] items = {"⭐️  我的收藏", "🤖  我的智能体", "📝  创作记录", "✨  提示词库", "📊  用量统计",
                "🗂  会话归档", "🔐  账号与安全", "⚙️  设置", "❓  帮助与反馈", "ℹ️  关于语舟"};
        String[] modes = {"favorites", "agents", "records", "prompts", "usage", "archive", "account", null, "help", "about"};
        LinearLayout group = Ui.column(this);
        group.setBackground(Ui.card(this, 14));
        Ui.elevate(group, this, 1f);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 10);
        group.setLayoutParams(glp);
        for (int i = 0; i < items.length; i++) {
            final String mode = modes[i];
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
            row.setGravity(Gravity.CENTER_VERTICAL);
            String label = items[i];
            if (Ui.paper(this)) {
                int sp = label.indexOf("  ");
                if (sp > 0) label = label.substring(sp).trim();
                View dot2 = new View(this);
                dot2.setBackgroundColor(Ui.BRAND);
                LinearLayout.LayoutParams dlp2 = new LinearLayout.LayoutParams(
                        Ui.dp(this, 5), Ui.dp(this, 5));
                dlp2.rightMargin = Ui.dp(this, 10);
                dot2.setLayoutParams(dlp2);
                row.addView(dot2);
            }
            row.addView(Ui.text(this, label, 15, Ui.textMain(this), false));
            if ("检查更新".equals(items[i])) {
                String p = Update.pendingLabel(this);
                if (p.length() > 0) {
                    TextView dot = Ui.text(this, "新", 10, 0xFFFFFFFF, true);
                    dot.setGravity(Gravity.CENTER);
                    dot.setBackground(Ui.round(0xFFE0555A, Ui.dp(this, 8)));
                    LinearLayout.LayoutParams dotlp = new LinearLayout.LayoutParams(
                            Ui.dp(this, 16), Ui.dp(this, 16));
                    dotlp.leftMargin = Ui.dp(this, 8);
                    dot.setLayoutParams(dotlp);
                    row.addView(dot);
                }
            }
            View flex = new View(this);
            row.addView(flex, new LinearLayout.LayoutParams(0, 1, 1f));
            row.addView(Ui.text(this, "›", 18, Ui.textHint(this), false));
            Ui.ripple(row, MainActivity.this, 14);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if ("update".equals(mode)) {
                        Update.checkManual(MainActivity.this);
                    } else if (mode == null) {
                        startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                    } else {
                        Intent it = new Intent(MainActivity.this, PagesActivity.class);
                        it.putExtra("mode", mode);
                        startActivity(it);
                    }
                }
            });
            group.addView(row);
            if (i < items.length - 1) {
                LinearLayout divWrap = Ui.column(this);
                divWrap.setPadding(Ui.dp(this, 16), 0, 0, 0);
                divWrap.addView(Ui.divider(this, 1));
                group.addView(divWrap);
            }
        }
        page.addView(group);

        TextView logout = Ui.text(this, "退出登录", 15, 0xFFE0555A, false);
        logout.setGravity(Gravity.CENTER);
        logout.setBackground(Ui.card(this, 14));
        LinearLayout.LayoutParams lolp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 50));
        lolp.topMargin = Ui.dp(this, 12);
        logout.setLayoutParams(lolp);
        logout.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new android.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle("退出登录")
                        .setMessage("退出后本地对话记录仍会保留，下次登录可继续查看。")
                        .setPositiveButton("退出", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                getSharedPreferences("doubao", MODE_PRIVATE).edit()
                                        .putBoolean("logged", false).apply();
                                startActivity(new Intent(MainActivity.this, LoginActivity.class));
                                finish();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        page.addView(logout);

        scroll.addView(page);
        LinearLayout holder = Ui.column(this);
        holder.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        return holder;
    }

    private LinearLayout.LayoutParams margTop(int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, dp);
        return lp;
    }

}







