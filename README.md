# 语舟 (Yuzhou)

仿豆包风格的 Android 原生客户端：纯 Java + framework API，无第三方依赖，手工 aapt2/javac/d8/apksigner 构建。

## 功能
- 对话列表 / 聊天流式回复 / 搜索 / 智能体编辑 / 深色模式 / 启动页与登录页
- 应用内自更新：拉 version.json → 比 versionCode → 下载 → 校验 MD5 → 拉起系统安装器

## 更新链路
- 清单：`https://raw.githubusercontent.com/180lisilence/yuzhou-android/main/version.json`（备用 jsDelivr CDN）
- APK：`apk/yuzhou-x.y.z.apk` 直链 raw
- 发布步骤：改 `version.properties` → `build.ps1` → 把新 apk 放 `apk/` → 写 `version.json` → commit & push

## 构建
- Windows：`build.ps1`（读 `version.properties` 注入版本号）
- Linux/macOS：`build.sh`（需 build-tools + platform android-35）

## 版本
- 1.5.0 (versionCode 6)：公网 CDN 更新通道验证
- 1.4.0 (versionCode 5)：更新通道切公网
- 1.3.0 (versionCode 4)：品牌更名 豆包 → 语舟
