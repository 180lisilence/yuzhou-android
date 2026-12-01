# 语舟 · Yuzhou

一个仿豆包的原生 Android 客户端。纯原生 View 手绘，不依赖 Gradle / AndroidX，用 aapt2 + javac + d8 + apksigner 的脚本式构建，单 APK 约 192 KB。

- 包名：`com.yuzhou.app`
- 当前版本：`1.26.0` / `versionCode 30`
- 最低版本：Android 8.0（API 26），目标 API 35
- 官网：https://180lisilence.github.io/yuzhou-android/
- 版本索引：https://180lisilence.github.io/yuzhou-android/releases.html
- 安装包：https://github.com/180lisilence/yuzhou-android/releases

## 功能

- 对话：流式回复、Markdown 片段渲染（标题 / 列表 / 代码块）、思考过程折叠、消息复制 / 朗读 / 收藏 / 引用 / 重答
- 首页：问候卡 + 引导胶囊、顶部会话与消息搜索栏、会话列表按 置顶 / 今天 / 昨天 / 本周 / 更早 分组
- 会话：左滑删除、置顶、标签、导出 Markdown / 纯文本、会话内搜索
- 发现 / 创作 / 通知 / 我的：灵感流、提示词库、桌面小组件、崩溃日志本地查看
- 外观：墨航（默认深色）/ 素纸 / 豆包三套主题，启动页墨色星轨 + 圆形图标
- 更新：内置更新器，多源清单（Pages → Releases latest → 代理 → jsDelivr → raw → 自建），支持全量与块级增量

## 构建

```powershell
cd doubao-clone
.\build.ps1
```

依赖：`D:\TOOL\jdk\bin`（javac）、`D:\TOOL\Android\Sdk\platforms\android-35\android.jar`、`D:\TOOL\Android\Sdk\build-tools\35.0.0`（aapt2 / d8 / zipalign / apksigner）。
版本号写在 `version.properties`（`versionCode` / `versionName`），构建脚本会读入并写进 APK 的清单与「我的」页。
产物：`doubao-clone\doubao-clone\doubao-clone.apk`。

## 源码结构

```
doubao-clone/doubao-clone/
  java/com/yuzhou/app/       26 个 java 源文件，约 390 KB
    MainActivity.java        首页：问候卡、会话列表与分组、侧栏
    ChatActivity.java        对话页：流式渲染、思考折叠、输入栏、会话菜单
    Llm.java                 模型调用与流式解析（含 reasoning_content）
    Store.java               本地存储：会话、消息、设置、统计
    Update.java              更新器：多源清单、校验、增量
    SearchActivity.java      全局搜索
    PagesActivity.java       关于 / 更新日志 / 站点入口
    Ui.java                  主题、圆角、渐变、控件工厂
  res/                       图标（WebP）、自适应图标、启动图、布局与值
  AndroidManifest.xml
```

## 工具脚本（tools/）

- `to_webp.py` 图标与启动图批量转 WebP（Pillow）
- `make_adaptive.py` 生成 432×432 自适应图标前景层
- `make_releases_page.py` 生成 `site/releases.html` 版本索引页
- `patch_batch_b.py` / `patch_batch_c.py` 本轮界面与功能补丁（思考折叠、搜索栏、会话搜索、时间分组）
- `prune_and_notes.ps1` 走 GitHub Contents API 清理重复包、补 Release 说明

## 发版

1. 改 `version.properties`
2. `build.ps1` 出包
3. 复制 `release\1_com.yuzhou.app_<code>_<ver>.apk` 与同名 `.json`，SFTP 推到 `/www/wwwroot/updater/inbox/`
4. 更新 `site/version.json`（size / md5 / code / url）与 `site/index.html`
5. PowerShell `Invoke-RestMethod` 推 `docs/` 与根目录，建 `v<ver>` Release 并上传 `yuzhou-<ver>.apk`

## 版本线

1.3.0 → 1.25.0 已发布（1.4.0–1.9.0 未发布），1.26.0 为当前版本：包体 318 KB → 192 KB（WebP + 自适应图标）、首页搜索栏、会话时间分组、会话内搜索、思考过程折叠。
