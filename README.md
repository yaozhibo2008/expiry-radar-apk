# 到期雷达 · Android APK

一个纯本地、不联网的安卓到期提醒工具。每项到期日可单独设闹钟，到点系统自己弹通知，像闹钟一样——APK 进程被杀也能准时提醒。无任何账号、无服务器、无备案。

## 功能

- 添加/编辑/删除到期项（名称、分类、到期日、备注）
- 每项单独设闹钟：提前 N 天 + 指定时刻（时/分）
- 列表显示剩余天数，到期项一眼可见
- 系统级精确闹钟（AlarmManager），低电耗/进程被杀也能弹
- 开机自启恢复闹钟，应用更新后自动恢复
- 数据只存手机本地，不联网、不上传

## 一、编译出 APK（GitHub Actions 云端免费编译）

本机不用装 Java / Android Studio。用 GitHub 云端编：

1. 在 GitHub 新建一个仓库（比如 `expiry-radar-apk`），**不要**勾选初始化 README
2. 把本目录所有文件（含隐藏的 `.github` 文件夹）上传到该仓库
   - 网页上传：把这个文件夹里的文件全选拖进去；`.github` 文件夹要单独进到里面把 `build-apk.yml` 放进去
   - 或者用命令：
     ```bash
     cd 本目录
     git init
     git add -A
     git commit -m "first"
     git remote add origin https://github.com/你的用户名/expiry-radar-apk.git
     git push -u origin main
     ```
3. 推送后打开仓库页面 → **Actions** 标签，会看到一个 `Build Expiry Radar APK` 的任务在跑
4. 构建完成（约 3-5 分钟）后，两种方式拿 APK：
   - **Releases** 页面（推荐）：有 `到期雷达 v1.0.x`，下面挂着 `app-debug.apk`，点击下载
   - Actions 那次运行页面底部 Artifacts：`expiry-radar-apk`，下载解压
5. 把 `app-debug.apk` 传到手机，点击安装（会提示"未知来源"，允许即可）

> 以后改了代码重新 push，Actions 会自动重新构建出新 APK。

## 二、首次打开要授权的两个权限

装好打开 App，会弹出两个系统授权，都要**允许**：

1. **精确闹钟权限**（Android 12+）：允许「到期雷达」设置闹钟和提醒
   - 如果没弹，去 设置 → 应用 → 到期雷达 → 闹钟和提醒 → 允许
2. **通知权限**（Android 13+）：允许发送通知

## 三、OPPO / vivo 保活设置（关键！否则闹钟可能被拦）

国产 ROM 后台管得严，按下面设置一次，闹钟就能准时弹：

- **允许自启动**：设置 → 应用管理 → 到期雷达 → 允许开机自启动
- **关掉电池优化**：设置 → 电池 → 应用耗电管理 → 到期雷达 → 允许后台高耗电 / 不优化
- **后台运行**：允许后台活动
- 从多任务界面把这个 App **锁定**（下拉卡片点锁图标）

设置完就不用管了，闹钟到点系统自己唤醒弹通知，不需要 App 开着。

## 四、使用

- 点「+ 新增到期项」填信息
- 到期日点按钮选日期
- 「提前天数」填 7 就是提前 7 天提醒；「时/分」填提醒时刻（比如 9:00）
- 勾选「为这一项单独设闹钟」，保存后这一项到点就会弹通知
- 点条目编辑，长按条目删除
- 右上角会显示每项剩余天数

## 技术说明

- 纯 Java + 原生 Android API，无第三方 SDK，无联网权限
- `AlarmManager.setExactAndAllowWhileIdle`：精确闹钟，低电耗模式可用
- `SharedPreferences + JSON`：本地存储
- `BootReceiver`：开机/更新后恢复全部闹钟
- minSdk 23（Android 6.0）/ targetSdk 34
- Gradle 8.7 + AGP 8.5 + JDK 17（云端已配好）
