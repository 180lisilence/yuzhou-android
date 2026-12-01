package com.yuzhou.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 极简本地数据层：会话 / 消息 / 收藏 / 自建智能体 / 通知 / 设置，全部落 SharedPreferences */
public class Store {

    public static class Session {
        public String id, name, desc, time;
        public boolean pinned, custom, archived;
        public int color;
    }

    public static class Msg {
        public String role, text, time;
    }

    public static class Notice {
        public String title, body, time;
        public boolean read;
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("doubao.store", Context.MODE_PRIVATE);
    }

    /* ---------- 会话 ---------- */

    /** 归档 / 取消归档 */
    public static void setArchived(Context c, String id, boolean v) {
        List<Session> all = sessions(c);
        for (Session s : all) if (s.id.equals(id)) s.archived = v;
        save(c, all);
    }

    public static List<Session> archivedSessions(Context c) {
        List<Session> out = new ArrayList<>();
        for (Session s : sessions(c)) if (s.archived) out.add(s);
        return out;
    }

    /** 头像字与主色（我的页可换） */
    public static String avatarText(Context c) { return p(c).getString("avatarText", "语"); }
    public static void setAvatarText(Context c, String v) { p(c).edit().putString("avatarText", v).apply(); }
    public static int avatarColor(Context c) { return p(c).getInt("avatarColor", 0xFF10B6A0); }
    public static void setAvatarColor(Context c, int v) { p(c).edit().putInt("avatarColor", v).apply(); }

    /** 智能体收藏（存名称列表） */
    public static JSONArray agentFavs(Context c) {
        try { return new JSONArray(p(c).getString("agentFavs", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    public static boolean isAgentFav(Context c, String name) {
        JSONArray a = agentFavs(c);
        for (int i = 0; i < a.length(); i++) if (name.equals(a.optString(i))) return true;
        return false;
    }

    public static void toggleAgentFav(Context c, String name) {
        JSONArray a = agentFavs(c);
        JSONArray out = new JSONArray();
        boolean found = false;
        for (int i = 0; i < a.length(); i++) {
            if (name.equals(a.optString(i))) { found = true; continue; }
            out.put(a.optString(i));
        }
        if (!found) out.put(name);
        p(c).edit().putString("agentFavs", out.toString()).apply();
    }
    public static List<Session> sessions(Context c) {
        List<Session> out = new ArrayList<>();
        String raw = p(c).getString("sessions", null);
        if (raw == null) {
            seed(c);
            raw = p(c).getString("sessions", "[]");
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Session s = new Session();
                s.id = o.optString("id");
                s.name = o.optString("name");
                if ("豆包".equals(s.name)) s.name = "语舟"; // 老数据品牌迁移
                s.desc = o.optString("desc");
                s.time = o.optString("time", "刚刚");
                s.pinned = o.optBoolean("pinned");
                s.custom = o.optBoolean("custom");
                s.archived = o.optBoolean("archived");
                s.color = o.optInt("color", 0xFF10B6A0);
                if (s.color == 0xFF4F6BFF || s.color == 0xFF3350F0) s.color = 0xFF10B6A0; // 旧蓝迁到青瓷
                out.add(s);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    private static void save(Context c, List<Session> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Session s : list) {
                JSONObject o = new JSONObject();
                o.put("id", s.id);
                o.put("name", s.name);
                o.put("desc", s.desc);
                o.put("time", s.time);
                o.put("pinned", s.pinned);
                o.put("custom", s.custom);
                o.put("archived", s.archived);
                o.put("color", s.color);
                arr.put(o);
            }
        } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("sessions", arr.toString()).apply();
    }

    private static void seed(Context c) {
        String[][] base = {
                {"语舟", "你好，我是你的 AI 朋友语舟！希望我能…", "#4F6BFF"},
                {"英语学习助手", "Hello, I'm your English learning assistan…", "#3F985F"},
                {"超爱聊天的小宁", "你好，我是小宁，很高兴认识你。你可…", "#B07CC6"},
                {"全能写作助手", "你好，请需要什么类型的文案创作？你…", "#E9A23B"},
                {"每日星座", "欢迎，寻找天体引导的人。我是每日星…", "#2F6FB5"},
                {"情感建议", "嗨，我在这里提供恋爱建议。分享你的…", "#E0555A"},
        };
        List<Session> list = new ArrayList<>();
        for (int i = 0; i < base.length; i++) {
            Session s = new Session();
            s.id = "s" + (i + 1);
            s.name = base[i][0];
            s.desc = base[i][1];
            s.time = i < 2 ? "刚刚" : "前天";
            s.color = android.graphics.Color.parseColor(base[i][2]);
            s.pinned = i == 0;
            list.add(s);
        }
        save(c, list);
    }

    public static Session addSession(Context c, String name, String desc, int color) {
        List<Session> list = sessions(c);
        Session s = new Session();
        s.id = "s" + System.currentTimeMillis();
        s.name = name;
        s.desc = desc;
        s.time = "刚刚";
        s.color = color;
        list.add(0, s);
        save(c, list);
        return s;
    }

    public static void updateSession(Context c, String id, String name, String desc) {
        List<Session> list = sessions(c);
        for (Session s : list) {
            if (s.id.equals(id)) {
                if (name != null) s.name = name;
                if (desc != null) s.desc = desc;
            }
        }
        save(c, list);
    }

    public static void togglePin(Context c, String id) {
        List<Session> list = sessions(c);
        for (Session s : list) if (s.id.equals(id)) s.pinned = !s.pinned;
        save(c, list);
    }

    /** 手动上下移动会话（delta = -1 上移 / +1 下移） */
    public static void moveSession(Context c, String id, int delta) {
        List<Session> list = sessions(c);
        int idx = -1;
        for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(id)) { idx = i; break; }
        if (idx < 0) return;
        int to = idx + delta;
        if (to < 0 || to >= list.size()) return;
        Session s = list.remove(idx);
        list.add(to, s);
        save(c, list);
    }

    public static void deleteSession(Context c, String id) {
        List<Session> list = sessions(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) { list.remove(i); break; }
        }
        save(c, list);
        p(c).edit().remove("msgs_" + id).apply();
    }

    public static void touchSession(Context c, String id, String preview) {
        List<Session> list = sessions(c);
        for (Session s : list) {
            if (s.id.equals(id)) { s.desc = preview; s.time = "刚刚"; }
        }
        save(c, list);
    }

    /* ---------- 消息 ---------- */

    public static List<Msg> messages(Context c, String sid) {
        List<Msg> out = new ArrayList<>();
        String raw = p(c).getString("msgs_" + sid, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Msg m = new Msg();
                m.role = o.optString("role", "ai");
                m.text = o.optString("text");
                m.time = o.optString("time");
                out.add(m);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public static void addMessage(Context c, String sid, String role, String text) {
        List<Msg> list = messages(c, sid);
        Msg m = new Msg();
        m.role = role;
        m.text = text;
        m.time = String.valueOf(System.currentTimeMillis());
        list.add(m);
        saveMessages(c, sid, list);
        touchSession(c, sid, text.replace("\n", " ").length() > 18
                ? text.replace("\n", " ").substring(0, 18) + "…"
                : text.replace("\n", " "));
    }

    /** 删除某条已保存的消息（从末尾往前找唯一匹配，避免误删） */
    public static boolean deleteMessage(Context c, String sid, String role, String text) {
        List<Msg> list = messages(c, sid);
        for (int i = list.size() - 1; i >= 0; i--) {
            Msg m = list.get(i);
            if (m.role.equals(role) && m.text.equals(text)) {
                list.remove(i);
                saveMessages(c, sid, list);
                return true;
            }
        }
        return false;
    }

    public static void saveMessages(Context c, String sid, List<Msg> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Msg m : list) {
                JSONObject o = new JSONObject();
                o.put("role", m.role);
                o.put("text", m.text);
                o.put("time", m.time);
                arr.put(o);
            }
        } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("msgs_" + sid, arr.toString()).apply();
    }

    /* ---------- 收藏 ---------- */

    public static void addFavorite(Context c, String text) {
        JSONArray old = favorites(c);
        try { old.put(text); } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("favorites", old.toString()).apply();
    }

    public static JSONArray favorites(Context c) {
        try { return new JSONArray(p(c).getString("favorites", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    public static void removeFavorite(Context c, int index) {
        JSONArray arr = favorites(c);
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            if (i != index) out.put(arr.optString(i));
        }
        p(c).edit().putString("favorites", out.toString()).apply();
    }

    /* ---------- 自建智能体 ---------- */

    public static void addAgent(Context c, String name, String persona) {
        JSONArray arr = agents(c);
        try {
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("persona", persona);
            arr.put(o);
        } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("agents", arr.toString()).apply();
    }

    public static JSONArray agents(Context c) {
        try { return new JSONArray(p(c).getString("agents", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    public static void updateAgent(Context c, int index, String name, String persona) {
        JSONArray arr = agents(c);
        try {
            org.json.JSONObject o = arr.getJSONObject(index);
            o.put("name", name);
            o.put("persona", persona);
        } catch (Exception e) { return; }
        p(c).edit().putString("agents", arr.toString()).apply();
    }

    public static void deleteAgent(Context c, int index) {
        JSONArray arr = agents(c);
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            if (i != index) { try { out.put(arr.getJSONObject(i)); } catch (Exception ignored) { } }
        }
        p(c).edit().putString("agents", out.toString()).apply();
    }

    /** 清空所有会话消息，保留会话列表与设置 */
    public static void clearAllMessages(Context c) {
        List<Session> list = sessions(c);
        android.content.SharedPreferences.Editor e = p(c).edit();
        for (Session s : list) e.remove("msgs_" + s.id);
        e.apply();
    }

    /* ---------- 通知 ---------- */

    public static List<Notice> notices(Context c) {
        List<Notice> out = new ArrayList<>();
        String raw = p(c).getString("notices", null);
        if (raw == null) {
            String[][] base = {
                    {"你的对话已同步", "登录后对话记录会在多端保持一致。", "刚刚", "0"},
                    {"新功能上线：AI 生图", "现在可以一句话生成图片，去试试吧。", "昨天", "1"},
                    {"本周使用报告", "你本周和语舟聊了 37 轮，最常问的是写作。", "3 天前", "1"},
            };
            JSONArray arr = new JSONArray();
            for (String[] b : base) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("title", b[0]); o.put("body", b[1]);
                    o.put("time", b[2]); o.put("read", "1".equals(b[3]));
                    arr.put(o);
                } catch (Exception e) { e.printStackTrace(); }
            }
            p(c).edit().putString("notices", arr.toString()).apply();
            raw = arr.toString();
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Notice n = new Notice();
                n.title = o.optString("title");
                n.body = o.optString("body");
                n.time = o.optString("time");
                n.read = o.optBoolean("read");
                out.add(n);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public static int unreadCount(Context c) {
        int n = 0;
        for (Notice x : notices(c)) if (!x.read) n++;
        return n;
    }

    public static void markNoticesRead(Context c) {
        JSONArray arr = new JSONArray();
        try {
            for (Notice x : notices(c)) {
                JSONObject o = new JSONObject();
                o.put("title", x.title); o.put("body", x.body);
                o.put("time", x.time); o.put("read", true);
                arr.put(o);
            }
        } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("notices", arr.toString()).apply();
    }

    /* ---------- 设置 ---------- */

    /* ---------- 主题：0 跟随系统 / 1 浅色 / 2 深色 ---------- */

    public static int themeMode(Context c) {
        int mode = p(c).getInt("themeMode", -1);
        if (mode < 0) {
            mode = p(c).getBoolean("dark", true) ? 2 : 0; // 墨航默认深色
        }
        return mode;
    }

    public static void setThemeMode(Context c, int v) {
        p(c).edit().putInt("themeMode", v).putBoolean("dark", v == 2).apply();
    }

    public static boolean dark(Context c) { return themeMode(c) == 2; }
    public static void setDark(Context c, boolean v) { setThemeMode(c, v ? 2 : 1); }

    /** 界面风格：0 墨航（深冷）/ 1 素纸（浅暖） */
    public static int style(Context c) { return p(c).getInt("uiStyle", 0); }
    public static void setStyle(Context c, int v) { p(c).edit().putInt("uiStyle", v).apply(); }

    public static int fontScale(Context c) { return p(c).getInt("fontScale", 100); }
    public static void setFontScale(Context c, int v) { p(c).edit().putInt("fontScale", v).apply(); }

    public static boolean searchOn(Context c) { return p(c).getBoolean("webSearch", false); }
    public static void setSearchOn(Context c, boolean v) { p(c).edit().putBoolean("webSearch", v).apply(); }

    public static boolean readAloud(Context c) { return p(c).getBoolean("readAloud", false); }
    public static void setReadAloud(Context c, boolean v) { p(c).edit().putBoolean("readAloud", v).apply(); }

    public static boolean analytics(Context c) { return p(c).getBoolean("analytics", true); }
    public static void setAnalytics(Context c, boolean v) { p(c).edit().putBoolean("analytics", v).apply(); }

    public static String apiKey(Context c) { return p(c).getString("apiKey", ""); }
    public static void setApiKey(Context c, String v) { p(c).edit().putString("apiKey", v).apply(); }

    public static String baseUrl(Context c) { return p(c).getString("baseUrl", "https://api.deepseek.com/v1"); }
    public static void setBaseUrl(Context c, String v) { p(c).edit().putString("baseUrl", v).apply(); }

    public static String model(Context c) { return p(c).getString("model", "deepseek-chat"); }
    public static void setModel(Context c, String v) { p(c).edit().putString("model", v).apply(); }

    public static int usedTokens(Context c) { return p(c).getInt("usedTokens", 0); }
    public static void addTokens(Context c, int n) {
        p(c).edit().putInt("usedTokens", usedTokens(c) + n).apply();
    }

    /* ---------- 创作记录 ---------- */

    public static void addRecord(Context c, String title, String body) {
        JSONArray arr;
        try { arr = new JSONArray(p(c).getString("records", "[]")); }
        catch (Exception e) { arr = new JSONArray(); }
        try {
            JSONObject o = new JSONObject();
            o.put("title", title);
            o.put("body", body);
            o.put("time", new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA)
                    .format(new java.util.Date()));
            arr.put(o);
        } catch (Exception e) { e.printStackTrace(); }
        p(c).edit().putString("records", arr.toString()).apply();
    }

    public static JSONArray records(Context c) {
        try { return new JSONArray(p(c).getString("records", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    /* ---------- 更新 ---------- */

    public static String updateUrl(Context c) { return p(c).getString("updateUrl", ""); }
    public static void setUpdateUrl(Context c, String v) { p(c).edit().putString("updateUrl", v).apply(); }

    public static long lastUpdateCheck(Context c) { return p(c).getLong("lastUpdateCheck", 0L); }
    public static void setLastUpdateCheck(Context c, long v) { p(c).edit().putLong("lastUpdateCheck", v).apply(); }

    /** 静默检查发现的新版本，落盘后在「我的 / 设置」显示红点 */
    public static void setPendingUpdate(Context c, int code, String name) {
        p(c).edit().putInt("pendingCode", code).putString("pendingName", name).apply();
    }

    public static int pendingCode(Context c) { return p(c).getInt("pendingCode", 0); }
    public static String pendingName(Context c) { return p(c).getString("pendingName", ""); }

    public static void clearPendingUpdate(Context c) {
        p(c).edit().remove("pendingCode").remove("pendingName").apply();
    }

    /** 上次展示更新日志的版本号，用于升级后首启弹窗 */
    public static int shownChangelog(Context c) { return p(c).getInt("shownChangelog", 0); }
    public static void setShownChangelog(Context c, int v) { p(c).edit().putInt("shownChangelog", v).apply(); }

    /* ---------- 崩溃日志 ---------- */
    public static void addCrash(Context c, String body) {
        String old = p(c).getString("crashLog", "");
        String all = body + "\n\n" + old;
        if (all.length() > 8000) all = all.substring(0, 8000);
        p(c).edit().putString("crashLog", all).apply();
    }

    public static String crashLog(Context c) { return p(c).getString("crashLog", ""); }
    public static void clearCrash(Context c) { p(c).edit().remove("crashLog").apply(); }

    /* ---------- 从导出 JSON 合并恢复 ---------- */

    /** 合并导出的 sessions / favorites / agents / records，返回新增条目数 */
    public static int importData(Context c, org.json.JSONObject root) {
        int added = 0;
        try {
            JSONArray ss = root.optJSONArray("sessions");
            List<Session> list = sessions(c);
            for (int i = 0; ss != null && i < ss.length(); i++) {
                org.json.JSONObject o = ss.getJSONObject(i);
                String name = o.optString("name");
                if (name.length() == 0) continue;
                Session s = new Session();
                s.id = "i" + System.currentTimeMillis() + i;
                s.name = name;
                s.desc = o.optString("desc", "导入的会话");
                s.time = "刚刚";
                s.archived = o.optBoolean("archived");
                s.color = 0xFF10B6A0;
                list.add(0, s);
                JSONArray msgs = o.optJSONArray("messages");
                List<Msg> cur = new ArrayList<>();
                for (int k = 0; msgs != null && k < msgs.length(); k++) {
                    org.json.JSONObject mo = msgs.getJSONObject(k);
                    Msg m = new Msg();
                    m.role = mo.optString("role", "ai");
                    m.text = mo.optString("text");
                    cur.add(m);
                    added++;
                }
                saveMessages(c, s.id, cur);
                added++;
            }
            save(c, list);

            JSONArray favs = root.optJSONArray("favorites");
            JSONArray myFavs = favorites(c);
            for (int i = 0; favs != null && i < favs.length(); i++) {
                String t = favs.optString(i);
                if (t.length() == 0) continue;
                boolean dup = false;
                for (int k = 0; k < myFavs.length(); k++) if (t.equals(myFavs.optString(k))) dup = true;
                if (!dup) { myFavs.put(t); added++; }
            }
            p(c).edit().putString("favorites", myFavs.toString()).apply();

            JSONArray ags = root.optJSONArray("agents");
            if (ags != null && ags.length() > 0) {
                JSONArray mine = agents(c);
                for (int i = 0; i < ags.length(); i++) {
                    org.json.JSONObject o = ags.getJSONObject(i);
                    mine.put(o);
                    added++;
                }
                p(c).edit().putString("agents", mine.toString()).apply();
            }

            JSONArray recs = root.optJSONArray("records");
            if (recs != null && recs.length() > 0) {
                JSONArray mine;
                try { mine = new JSONArray(p(c).getString("records", "[]")); }
                catch (Exception e) { mine = new JSONArray(); }
                for (int i = 0; i < recs.length(); i++) { mine.put(recs.getJSONObject(i)); added++; }
                p(c).edit().putString("records", mine.toString()).apply();
            }
        } catch (Exception e) { e.printStackTrace(); }
        return added;
    }

    /* ---------- 1.18.0 新增：清空会话 / 音色 / 提示词库 / 会话标签 ---------- */

    public static void clearMessages(Context c, String sid) {
        p(c).edit().remove("msgs_" + sid).apply();
    }

    /** 0=温和 1=标准 2=明快 3=庄重 */
    public static int voice(Context c) { return p(c).getInt("voice", 1); }
    public static void setVoice(Context c, int v) { p(c).edit().putInt("voice", v).apply(); }

    public static float voicePitch(Context c) {
        int v = voice(c);
        if (v == 0) return 0.92f;
        if (v == 2) return 1.10f;
        if (v == 3) return 0.84f;
        return 1.0f;
    }

    public static float voiceRate(Context c) {
        int v = voice(c);
        if (v == 0) return 0.92f;
        if (v == 2) return 1.14f;
        if (v == 3) return 0.94f;
        return 1.0f;
    }

    /** 用户自建提示词：{title, body} 数组 */
    public static org.json.JSONArray prompts(Context c) {
        try {
            return new org.json.JSONArray(p(c).getString("userPrompts", "[]"));
        } catch (Exception e) {
            return new org.json.JSONArray();
        }
    }

    public static int addPrompt(Context c, String title, String body) {
        org.json.JSONArray arr = prompts(c);
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("title", title);
            o.put("body", body);
            arr.put(o);
        } catch (Exception e) { return 0; }
        p(c).edit().putString("userPrompts", arr.toString()).apply();
        return 1;
    }

    public static void deletePrompt(Context c, int index) {
        org.json.JSONArray arr = prompts(c);
        org.json.JSONArray next = new org.json.JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            if (i == index) continue;
            try { next.put(arr.getJSONObject(i)); } catch (Exception ignored) { }
        }
        p(c).edit().putString("userPrompts", next.toString()).apply();
    }

    /** 会话标签：一个短词，可选 */
    public static String tag(Context c, String sid) {
        return p(c).getString("tag_" + sid, "");
    }
    public static void setTag(Context c, String sid, String v) {
        p(c).edit().putString("tag_" + sid, v == null ? "" : v).apply();
    }

    /** 联网搜索是否对当前请求生效（UI 角标用） */
    public static boolean webBadge(Context c) {
        return searchOn(c);
    }

    /** 灰度覆盖：-1 表示跟随服务端 rollout */
    public static int rolloutOverride(Context c) { return p(c).getInt("rolloutOverride", -1); }
    public static void setRolloutOverride(Context c, int v) { p(c).edit().putInt("rolloutOverride", v).apply(); }

    /** 通知栏直接回复的待发送文本 */
    public static String pendingReply(Context c) { return p(c).getString("pendingReply", ""); }
    public static void setPendingReply(Context c, String v) {
        p(c).edit().putString("pendingReply", v == null ? "" : v).apply();
    }
}

