# 语舟 (Yuzhou)

仿豆包风格的 Android 原生客户端：纯 Java + framework API，手工 aapt2/javac/d8/apksigner 构建，无第三方依赖。

## 功能
- 对话列表 / 聊天流式回复 / 搜索 / 智能体编辑 / 深色模式
- 应用内自更新（检查、下载、校验 MD5、交给系统安装器）

## 构建
- Windows：`build.ps1`（读取 `version.properties` 注入版本号）
- Linux/macOS：`build.sh`（需 ANDROID SDK build-tools + platform android-35）

## 版本
- 1.3.0 (versionCode 4)：品牌更名为「语舟」
