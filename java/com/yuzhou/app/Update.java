package com.yuzhou.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** 应用内更新：拉 version.json → 比 versionCode → 下载 → 校验 MD5 → 拉起系统安装器 */
public class Update {

    /**
     * 更新源优先级：
     * 1) GitHub Releases（不占自己服务器带宽）
     * 2) jsDelivr / raw 上的 version.json（仓库内备份）
     * 3) 自建服务器 8081（国内兜底）
     * 4) 局域网调试
     */
    public static final String[] DEFAULT_MANIFESTS = {
            "http://59.110.105.227:8081/yuzhou/version.json",
            "https://gh-proxy.com/https://api.github.com/repos/180lisilence/yuzhou-android/releases/latest",
            "https://api.github.com/repos/180lisilence/yuzhou-android/releases/latest",
            "https://cdn.jsdelivr.net/gh/180lisilence/yuzhou-android@main/version.json",
            "https://raw.githubusercontent.com/180lisilence/yuzhou-android/main/version.json",
            "http://192.168.137.1:8090/version.json"
    };

    private static final Handler UI = new Handler(Looper.getMainLooper());

    public static int localCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionCode;
        } catch (Exception e) { return 1; }
    }

    public static String localName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "1.0.0" : pi.versionName;
        } catch (Exception e) { return "1.0.0"; }
    }

    private static java.util.List<String> candidates(Context c) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        String u = Store.updateUrl(c);
        if (u != null && u.trim().length() > 0) out.add(u.trim());
        for (int i = 0; i < DEFAULT_MANIFESTS.length; i++) {
            if (!out.contains(DEFAULT_MANIFESTS[i])) out.add(DEFAULT_MANIFESTS[i]);
        }
        return out;
    }

    /** 启动时静默检查：6 小时内只查一次 */
    public static void checkSilently(final Activity act) {
        long last = Store.lastUpdateCheck(act);
        if (System.currentTimeMillis() - last < 6L * 3600 * 1000) return;
        Store.setLastUpdateCheck(act, System.currentTimeMillis());
        check(act, false);
    }

    /** 手动检查：无论有没有新版本都给反馈 */
    public static void checkManual(final Activity act) {
        check(act, true);
    }

    private static void check(final Activity act, final boolean manual) {
        if (manual) toast(act, "正在检查更新…");
        new Thread(new Runnable() {
            @Override public void run() {
                Exception lastErr = null;
                JSONObject o = null;
                for (String cand : candidates(act)) {
                    try { o = fetchManifest(cand); if (o != null) break; } catch (Exception e) { lastErr = e; }
                }
                try {
                    if (o == null) throw (lastErr != null ? lastErr : new RuntimeException("没有可用的更新源"));
                    final JSONObject oo = o;
                    final int remote = oo.optInt("versionCode", 0);
                    final String name = oo.optString("versionName", "");
                    final String url = oo.optString("url", "");
                    final long size = oo.optLong("size", 0);
                    final String md5 = oo.optString("md5", "");
                    final String notes = oo.optString("notes", "修复若干问题，提升稳定性。");
                    final boolean force = oo.optBoolean("force", false);
                    final int local = localCode(act);
                    // 灰度：channel 指定渠道，minCode 指定最低可升级版本，rollout 指定放量百分比
                    final String channel = oo.optString("channel", "");
                    final int minCode = oo.optInt("minCode", 0);
                    int ro = oo.optInt("rollout", 100);
                    int override = Store.rolloutOverride(act);
                    final int rollout = override >= 0 ? override : ro;
                    sPatch = oo.optJSONObject("patch");
                    sFullSize = oo.optLong("size", 0);

                    UI.post(new Runnable() {
                        @Override public void run() {
                            if (remote <= local) {
                                Store.clearPendingUpdate(act);
                                if (manual) toast(act, "已是最新版本 " + localName(act));
                                return;
                            }
                            if (minCode > 0 && local < minCode) {
                                if (manual) toast(act, "该版本需要先升级到 " + minCode + "，本次跳过");
                                return;
                            }
                            if (!rolloutHit(act, remote, rollout)) {
                                if (manual) toast(act, "本次灰度未覆盖到本机，稍后再试");
                                return;
                            }
                            Store.setPendingUpdate(act, remote, name);
                            if (manual) showDialog(act, remote, name, url, size, md5, notes, force, local);
                        }
                    });
                } catch (final Exception e) {
                    UI.post(new Runnable() {
                        @Override public void run() {
                            if (manual) toast(act, "检查失败：" + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    /** 拉一个更新源；如果返回的是 GitHub Release 对象，自动解析出清单 */
    /** 灰度判定：按设备标识 + 版本号做稳定分桶，同一设备结论恒定 */
    static boolean rolloutHit(Context c, int versionCode, int rollout) {
        if (rollout >= 100) return true;
        if (rollout <= 0) return false;
        try {
            String id = android.provider.Settings.Secure.getString(
                    c.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            if (id == null) id = "none";
            String seed = id + "#" + versionCode;
            int h = 0;
            for (int i = 0; i < seed.length(); i++) h = (h * 31 + seed.charAt(i)) & 0x7FFFFFFF;
            return (h % 100) < rollout;
        } catch (Throwable e) {
            return true;
        }
    }

    private static JSONObject fetchManifest(String urlStr) throws Exception {
        JSONObject o = fetch(urlStr);
        if (!o.has("assets")) return o;
        // GitHub Releases：优先用 release 里附带的 version.json，其次从 tag + apk 资产拼出来
        org.json.JSONArray assets = o.optJSONArray("assets");
        String manifestUrl = null;
        String apkUrl = null;
        long apkSize = 0;
        String apkName = null;
        for (int i = 0; assets != null && i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            String name = a.optString("name", "");
            String url = a.optString("browser_download_url", "");
            if (name.equals("version.json")) manifestUrl = url;
            else if (name.endsWith(".apk")) { apkUrl = url; apkSize = a.optLong("size", 0); apkName = name; }
        }
        if (manifestUrl != null) return fetch(manifestUrl);

        String tag = o.optString("tag_name", "");
        String body = o.optString("body", "");
        String name = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
        int code = 0;
        int dash = name.lastIndexOf('-');
        if (dash > 0) {
            try { code = Integer.parseInt(name.substring(dash + 1)); } catch (Exception ignored) { }
            name = name.substring(0, dash);
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("versionCode\\D{0,4}(\\d{1,6})").matcher(body);
        if (m.find()) code = Integer.parseInt(m.group(1));
        if (code <= 0 && apkName != null) {
            java.util.regex.Matcher m2 = java.util.regex.Pattern
                    .compile("-(\\d+)\\.apk$").matcher(apkName);
            if (m2.find()) code = Integer.parseInt(m2.group(1));
        }
        JSONObject out = new JSONObject();
        out.put("versionCode", code);
        out.put("versionName", name);
        out.put("url", apkUrl == null ? "" : apkUrl);
        out.put("size", apkSize);
        out.put("notes", body.length() > 0 ? body : "修复若干问题。");
        return out;
    }

    private static JSONObject fetch(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(urlStr);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("User-Agent", "yuzhou-updater/1.0");
            conn.setRequestProperty("Accept", "application/vnd.github+json, application/json");
            int code = conn.getResponseCode();
            if (code != 200) throw new RuntimeException("HTTP " + code);
            InputStream in = conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
            in.close();
            return new JSONObject(sb.toString());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
    private static void showDialog(final Activity act, final int remote, final String name,
                                   final String url, final long size, final String md5,
                                   String notes, final boolean force, int local) {
        AlertDialog.Builder b = new AlertDialog.Builder(act)
                .setTitle("发现新版本 " + (name.length() > 0 ? name : String.valueOf(remote)))
                .setMessage("当前版本 " + localName(act) + " → " + name
                        + "\n\n" + notes
                        + "\n\n安装包 " + (size / 1024) + " KB")
                .setPositiveButton("立即更新", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        startDownload(act, url, md5, remote);
                    }
                })
                .setNegativeButton(force ? "退出应用" : "稍后", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (force) act.finish();
                    }
                });
        if (force) b.setCancelable(false);
        b.show();
    }
    /* ---------------- 下载与安装 ---------------- */

    /** 「我的 / 设置」里的红点文案，没有新版本时返回空串 */
    public static String pendingLabel(Context c) {
        int code = Store.pendingCode(c);
        if (code > localCode(c)) {
            String n = Store.pendingName(c);
            return "发现新版本 " + (n != null && n.length() > 0 ? n : String.valueOf(code));
        }
        return "";
    }

    /** 最近一次 version.json 里的 patch 描述，供增量升级使用 */
    static org.json.JSONObject sPatch = null;
    static long sFullSize = 0;

    private static void startDownload(final Activity act, final String url,
                                      final String md5, final int versionCode) {
        if (url == null || url.length() == 0) {
            toast(act, "版本清单里没有下载地址");
            return;
        }
        File dir = new File(act.getCacheDir(), "apk");
        if (!dir.exists()) dir.mkdirs();
        final File out = new File(dir, "yuzhou-v" + versionCode + ".apk");
        final File part = new File(dir, "yuzhou-v" + versionCode + ".part");

        // 增量思路：本机已缓存过同一版且 MD5 一致，直接安装，不再重复下载
        if (out.exists() && md5 != null && md5.length() == 32) {
            try {
                if (md5.equalsIgnoreCase(md5Of(out))) {
                    toast(act, "已检测到本地缓存安装包，跳过下载直接安装");
                    install(act, out);
                    return;
                }
            } catch (Exception ignored) { }
            out.delete();
        }
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setTitle("正在更新");
        pd.setMessage("0%");
        pd.setCancelable(false);
        pd.show();

        new Thread(new Runnable() {
            @Override public void run() {
                Exception lastErr = null;
                for (String src : downloadSources(url)) {
                    try {
                        downloadOnce(pd, src, part);
                        lastErr = null;
                        break;
                    } catch (Exception e) {
                        lastErr = e;
                        if (part.exists()) part.delete();
                    }
                }
                if (lastErr == null) {
                    try {
                        if (out.exists()) out.delete();
                        if (!part.renameTo(out)) throw new RuntimeException("保存安装包失败");
                        if (md5 != null && md5.length() == 32) {
                            String actual = md5Of(out);
                            if (!md5.equalsIgnoreCase(actual)) {
                                out.delete();
                                throw new RuntimeException("安装包校验失败");
                            }
                        }
                        UI.post(new Runnable() {
                            @Override public void run() {
                                pd.dismiss();
                                Store.clearPendingUpdate(act);
                                install(act, out);
                            }
                        });
                    } catch (Exception e) {
                        lastErr = e;
                    }
                }
                if (lastErr != null) {
                    final Exception fe = lastErr;
                    UI.post(new Runnable() {
                        @Override public void run() {
                            pd.dismiss();
                            retryDialog(act, fe.getMessage(), url, md5, versionCode);
                        }
                    });
                }
            }
        }).start();
    }

    /** 增量优先：本机保有 base 版安装包时，只下几百 KB 的补丁拼出新包 */
    private static boolean tryPatch(Activity act, File out, String md5, int versionCode) {
        if (sPatch == null) return false;
        try {
            int baseCode = sPatch.optInt("baseCode", -1);
            String purl = sPatch.optString("url", "");
            String pmd5 = sPatch.optString("md5", "");
            long psize = sPatch.optLong("size", 0);
            // 自适应：补丁超过全量 70% 时不如直接下全量
            if (psize > 0 && sFullSize > 0 && psize * 100 / sFullSize > 70) return false;
            if (baseCode <= 0 || purl.length() == 0) return false;
            File base = new File(new File(act.getCacheDir(), "apk"), "yuzhou-v" + baseCode + ".apk");
            if (!base.exists()) return false;
            File pf = new File(new File(act.getCacheDir(), "apk"), "yuzhou-v" + versionCode + ".patch");
            if (pf.exists()) pf.delete();
            downloadOnce(null, purl, pf);
            if (pmd5.length() == 32) {
                String got = md5Of(pf);
                if (!pmd5.equalsIgnoreCase(got)) { pf.delete(); return false; }
            }
            File tmp = new File(out.getPath() + ".delta");
            if (tmp.exists()) tmp.delete();
            Delta.apply(base, pf, tmp);
            if (md5 != null && md5.length() == 32) {
                String actual = md5Of(tmp);
                if (!md5.equalsIgnoreCase(actual)) {
                    tmp.delete();
                    pf.delete();
                    return false;
                }
            }
            if (out.exists()) out.delete();
            boolean ok = tmp.renameTo(out);
            pf.delete();
            return ok;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 安装包可能的高 GitHub 直链，在国内网络优先走 gh-proxy 反代 */
    private static java.util.List<String> downloadSources(String url) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        String u = url.trim();
        if (u.contains("gh-proxy.com/")) {
            out.add(u);
            int inner = u.indexOf("https://", u.indexOf("gh-proxy.com/"));
            if (inner > 0) out.add(u.substring(inner));
        } else if (u.contains("github.com")) {
            out.add("https://gh-proxy.com/" + u);
            out.add(u);
        } else {
            out.add(u);
        }
        return out;
    }

    /** 从单个地址下载到 .part（支持断点续传） */
    private static void downloadOnce(ProgressDialog pd, String src, File part) throws Exception {
        HttpURLConnection conn = null;
        try {
            long already = part.exists() ? part.length() : 0;
            URL u = new URL(src);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "yuzhou-updater/1.0");
            if (already > 0) conn.setRequestProperty("Range", "bytes=" + already + "-");
            int code = conn.getResponseCode();
            boolean resumed = (code == 206);
            if (code != 200 && code != 206) throw new RuntimeException("下载失败 HTTP " + code);
            if (!resumed) already = 0;

            final long total = conn.getContentLength() + already;
            InputStream in = conn.getInputStream();
            FileOutputStream fos = new FileOutputStream(part, resumed);
            byte[] buf = new byte[8192];
            long got = already;
            int n;
            long lastTick = 0;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
                got += n;
                long now = System.currentTimeMillis();
                if (now - lastTick > 200) {
                    lastTick = now;
                    final long gotNow = got;
                    final int pct = total > 0 ? (int) (gotNow * 100 / total) : 0;
                    UI.post(new Runnable() {
                        @Override public void run() {
                            if (pd == null) return;
                            pd.setMessage(pct + "%" + (total > 0
                                    ? "（" + (gotNow / 1024) + "/" + (total / 1024) + " KB）" : ""));
                        }
                    });
                }
            }
            fos.flush();
            fos.close();
            in.close();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 下载失败：支持断点续传重试 */
    private static void retryDialog(final Activity act, final String msg, final String url,
                                    final String md5, final int versionCode) {
        new AlertDialog.Builder(act)
                .setTitle("更新失败")
                .setMessage(msg == null ? "网络异常，请稍后重试。" : msg)
                .setPositiveButton("重试", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        startDownload(act, url, md5, versionCode);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static String md5Of(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static void install(Activity act, File apk) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !act.getPackageManager().canRequestPackageInstalls()) {
                toast(act, "请允许「安装未知应用」后重试");
                Intent s = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + act.getPackageName()));
                act.startActivity(s);
                return;
            }
            String authority = "com.yuzhou.app.apk";
            Uri uri = Uri.parse("content://" + authority + "/" + apk.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
        } catch (Exception e) {
            toast(act, "无法拉起安装器：" + e.getMessage());
        }
    }

    private static void toast(Activity a, String s) {
        Toast.makeText(a, s, Toast.LENGTH_SHORT).show();
    }
}