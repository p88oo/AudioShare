# 小窗（freeform）启动说明

电脑端用 adb 拉起 App 时，让手机端以 **HyperOS / MIUI 的小窗（freeform）** 展开，而不是全屏，也不需要 root。

## 原理

MIUI 的小窗就是 Android 的多窗口 Freeform 方案。应用只能通过 `android:resizeableActivity="true"` 声明“支持小窗”，**真正请求 freeform 窗口模式必须由 shell 身份发起**：

- `ActivityOptions.setLaunchWindowingMode()` 在 Android 14+ 属于 blocked 隐藏 API，应用自己调用会抛 `NoSuchMethodError`；
- `am start --windowingMode 5` 由 adb 执行时属于合法调用（`com.android.shell` 的 uid 与包名匹配）；由应用自己 spawn `am` 则会被 `assertPackageMatchesCallingUid` 拒绝；
- `am task resize` 需要 `MANAGE_ACTIVITY_TASKS` 签名权限，普通应用同样拿不到。

所以小窗由**电脑端在拉起时指定窗口模式**实现，手机端零依赖、无需 root、无需 Shizuku。

## 改动

| 位置 | 内容 |
|---|---|
| `windows/Speaker.cs` | 拉起命令改为 `am start -W --windowingMode 5 -n com.picapico.audioshare/.MainActivity`（两处） |
| `android/.../SmallWindow.java`（新增） | `isSmall()` 判断配置中是否含 `freeform`；`syncScale()` 在小窗下把中间 logo/标题块缩放到 0.55，全屏复原 |
| `MainActivity.java` | `onResume` / `onNewIntent` 同步布局，新增 `onConfigurationChanged` 兜底 |
| `AndroidManifest.xml` | Activity 声明 `resizeableActivity="true"`，并加上 `configChanges`（尺寸变化不重建界面） |
| `activity_main.xml` | `managerText` 用 `0dp + weight=1 + singleLine + ellipsize=end`，小窗下地址不会压住右侧状态 |

## 验证（Xiaomi Pad 8 Pro / Android 17 / HyperOS）

```bash
adb shell am start -W --windowingMode 5 -n com.picapico.audioshare/.MainActivity
adb shell dumpsys activity activities | grep -E "Task\{.*audioshare"
# * Task{...} ... mode=freeform ...
```

- 重复拉起不会新增任务：全屏状态下被拉起时，同一任务会原地转成 freeform；
- 小窗内顶部地址、右侧状态、中间 logo、底部端口互不重叠；
- 该窗口是 freeform 的原始形态（边缘可拖动缩放），没有 MIUI 手势触发时附加的标题条装饰。

## 16 KB 对齐

`android/flac/libs` 下的 `libflacJNI.so` 已按 16 KB 对齐（LOAD 段 `align 0x4000`），打包时用：

```bash
zipalign -P 16 -f 4 in.apk out.apk
```

安装后不再出现“Android 应用兼容性 / 16KB 对齐”提示。

## 构建

```bash
cd android
./gradlew :app:assembleRelease
```
