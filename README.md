# 语舟 (Yuzhou)

Android 原生客户端（纯 Java + framework API，无第三方依赖，手工 aapt2/javac/d8/apksigner 构建）。

- 包名：`com.yuzhou.app`　显示名：语舟
- 应用内更新：拉 version.json → 比 versionCode → 下载 → 校验 MD5 → 拉起系统安装器

## 更新托管
1. 自有服务器（主）：`http://59.110.105.227:8081/yuzhou/version.json`
2. jsDelivr CDN（备）：`https://cdn.jsdelivr.net/gh/180lisilence/yuzhou-android@main/version.json`
3. GitHub raw（备）：`https://raw.githubusercontent.com/180lisilence/yuzhou-android/main/version.json`

服务器部署：`server/install.sh` + `server/nginx-yuzhou.conf`

## 构建
- Windows：`build.ps1`（读 `version.properties` 注入版本号）
- Linux/macOS：`build.sh`（需 build-tools + platform android-35）

## 版本
- 1.6.0 (code 7)：独立包名 com.yuzhou.app，更新走自有服务器
- 1.3.0 / 1.4.0 / 1.5.0：旧包名 com.doubao.clone（品牌更名与公网通道验证）
- 1.7.0 (code 8)：自建更新服务器（8081）上线
