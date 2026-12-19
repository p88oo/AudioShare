package com.picapico.audioshare;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.os.Build;
import android.util.Log;
import android.util.Rational;
import android.view.View;
import android.view.ViewGroup;

/**
 * 让界面在“电脑端 adb 拉起”时以系统浮窗（画中画 / PiP）打开，而不是全屏。
 *
 * <p>只用公开 API：不需要 root、不需要隐藏 API、不需要 shizuku。
 * 背景：Android 14+ 起 {@code ActivityOptions.setLaunchWindowingMode} 被列入 blocked
 * 隐藏 API，普通应用无法再自行请求 freeform；adb 传 {@code --windowingMode 5} 又必须由
 * shell/root 身份执行，故改用系统画中画承载“小窗”形态。
 */
public final class SmallWindow {
    private static final String TAG = "SmallWin";
    /** 小窗下中间 logo/标题块的缩放比例，避免与顶部状态文字重叠 */
    private static final float PIP_CONTENT_SCALE = 0.55f;
    /** 等首帧可见后再请求进入小窗 */
    private static final long ENTER_DELAY_MS = 500L;
    /** 每次拉起只自动进入一次，用户手动切回全屏后不再强制缩回 */
    private static final int MAX_ATTEMPTS = 1;

    private static int attempts = 0;

    private SmallWindow() {
    }

    /** 在 onResume 里调用 */
    public static void apply(Activity activity) {
        if (activity == null) return;
        // 每次回到前台都按当前小窗状态同步一次缩放，保证退出小窗后布局复原
        syncScale(activity, activity.isInPictureInPictureMode());
        if (attempts >= MAX_ATTEMPTS) return;
        if (activity.isFinishing()) return;
        attempts++;
        View decor = activity.getWindow().getDecorView();
        decor.postDelayed(() -> enter(activity), ENTER_DELAY_MS);
    }

    /** 收到新的拉起请求（onNewIntent）时，重新允许一次自动小窗 */
    public static void reset() {
        attempts = 0;
    }

    public static void enter(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        try {
            if (activity == null || activity.isFinishing()) return;
            if (activity.isInPictureInPictureMode()) return;
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                    .setAspectRatio(new Rational(1, 1))
                    .build();
            boolean ok = activity.enterPictureInPictureMode(params);
            Log.d(TAG, "enterPictureInPictureMode=" + ok);
        } catch (Throwable t) {
            Log.e(TAG, Log.getStackTraceString(t));
        }
    }

    /** 按小窗状态缩放中间的 logo/标题块，避免与顶部状态文字重叠 */
    public static void syncScale(Activity activity, boolean inPip) {
        try {
            if (activity == null) return;
            View content = activity.findViewById(android.R.id.content);
            if (!(content instanceof ViewGroup)) return;
            View root = ((ViewGroup) content).getChildAt(0);
            if (!(root instanceof ViewGroup)) return;
            // activity_main.xml 里 ConstraintLayout 的第一个子 View 即中间的 logo/标题 LinearLayout
            View center = ((ViewGroup) root).getChildAt(0);
            if (center == null) return;
            float scale = inPip ? PIP_CONTENT_SCALE : 1.0f;
            center.setScaleX(scale);
            center.setScaleY(scale);
        } catch (Throwable t) {
            Log.e(TAG, Log.getStackTraceString(t));
        }
    }
}
