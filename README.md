# 早睡

个人用的 Android 应用：到点提醒睡觉，早上留下一张对齐的正面自拍，再按日期对照早睡和脸。

没有应用锁，没有账号，照片只留在应用内部。

## 功能

- 设定目标就寝时间和起床时间
- 就寝提醒可铃声、可振动，也可提前若干分钟
- 手动确认实际入睡和起床时间
- 每天一张前置自拍，拍摄时用上一张半透明叠影对齐
- 起床后另有一条拍照提醒
- 日历同时标出当天是否按时入睡、有没有自拍
- 任意两天并排或滑动对比
- 两条连续天数：按时入睡、按时拍照
- 点「更新」检查 GitHub 上的新版本并安装

第一版不做睡眠分期、皮肤打分、延时视频、社区和云账号。

## 自动更新

与 Clothes 相同：

1. 点「更新」，读取本机 `versionCode`
2. GET `https://raw.githubusercontent.com/Wiuan/sleepEarly/main/update/version.json`
3. 远端 `versionCode` 更大时提示下载
4. 优先用 JSON 里的 `apkUrl`；为空则取 `releases/latest` 的第一个 `.apk`
5. APK 下载到 `cacheDir/apk/`，经 FileProvider 拉起安装；Android 8+ 需要允许安装未知来源应用

发版时：

1. 提高 `app/build.gradle.kts` 的 `versionCode` / `versionName`
2. 打签名 APK，上传到本仓库 GitHub Releases
3. 更新 `update/version.json` 的 `versionCode`、`versionName`、`notes`、`apkUrl`

安装包不进仓库。

## 构建

- JDK 17
- Android SDK 34

```bash
./gradlew assembleDebug
```

调试包装在 `app/build/outputs/apk/debug/app-debug.apk`。
