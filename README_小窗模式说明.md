# 小窗（PiP 浮窗）打开说明

电脑端用 adb 拉起 App 时，让手机端以**系统浮窗**呈现，而不是全屏。

调用方无需改动，保持原命令：

```bash
adb shell am start -W -n com.picapico.audioshare/.MainActivity
```

## 为什么不用 freeform（MIUI 小窗）

- `ActivityOptions.setLaunchWindowingMode()` 在 Android 14+ 被列为 blocked 隐藏 API，普通应用调用会抛 `NoSuchMethodError`；
- `am start --windowingMode 5` 只能由 shell/root 身份执行，普通应用自己 spawn `am` 会被 `assertPackageMatchesCallingUid` 拒绝（`package=com.android.shell does not belong to uid=`）。

因此改用**系统画中画**承载“小窗”形态：完全公开 API，不需要 root、不需要 shizuku、不需要隐藏 API。

## 实现

| 文件 | 改动 |
|---|---|
| `SmallWindow.java`（新增） | `apply()` 在 `onResume` 里延迟 500ms 调 `enterPictureInPictureMode()`；`reset()` 在 `onNewIntent` 里重置；`syncScale()` 按小窗状态缩放内容 |
| `MainActivity.java` | 新增 `onResume` / `onNewIntent` / `onPictureInPictureModeChanged` 三个回调 |
| `AndroidManifest.xml` | Activity 增加 `android:supportsPictureInPicture="true"`、`android:resizeableActivity="true"` 与 `configChanges` |
| `activity_main.xml` | `managerText` 改为 `width=0dp + weight=1 + singleLine + ellipsize=end`，小窗下地址不会被右侧“未连接”压住 |

行为细节：

- 冷启动 → 首帧后 500ms 缩成浮窗（比例 1:1）；
- 已在浮窗时电脑端再次拉起 → 保持浮窗，不回全屏；
- 点浮窗内的“全屏”按钮 → 恢复正常全屏，本次会话不再自动缩回；
- 小窗下把中间 logo/标题块缩放到 0.55，避免与顶部状态栏文字重叠。

## 验证（Xiaomi Pad 8 Pro / Android 17 / HyperOS）

```
adb shell am start -W -n com.picapico.audioshare/.MainActivity
adb shell dumpsys activity activities | grep audioshare
# * Task{...} ... mode=pinned ...
```

`mode=pinned` 即已进入浮窗；窗口实测 831x831 px。

## 16 KB 对齐

本仓库 `android/flac/libs` 下的 `libflacJNI.so` 已按 16 KB 对齐（LOAD 段 `align 0x4000`），打包时用：

```bash
zipalign -P 16 -f 4 in.apk out.apk
```

安装后不再出现“Android 应用兼容性 / 16KB 对齐”提示。

## 构建

```bash
cd android
./gradlew :app:assembleRelease
```
