package com.picapico.audioshare;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

/**
 * 小窗（HyperOS / MIUI 迷你小窗 = Android freeform）下的布局适配。
 *
 * <p>进入小窗的模式由发起方决定：电脑端在 am start 时使用
 * {@code --windowingMode 5}（需要 shell 身份，即 adb），应用自身无需 root、
 * 也无需隐藏 API。应用在这里只负责按当前窗口形态调整内容。
 */
public final class SmallWindow {
    private static final String TAG = "SmallWin";
    /** 小窗下中间 logo/标题块的缩放比例，避免与顶部状态文字重叠 */
    private static final float SMALL_CONTENT_SCALE = 0.55f;

    private SmallWindow() {
    }

    public static void log(String msg) {
        Log.d(TAG, String.valueOf(msg));
    }

    /** 当前是否处于 freeform（小窗）形态 */
    public static boolean isSmall(Activity activity) {
        try {
            if (activity == null) return false;
            return activity.getResources().getConfiguration().toString().contains("freeform");
        } catch (Throwable t) {
            log(Log.getStackTraceString(t));
            return false;
        }
    }

    /** 小窗里缩放中间的 logo/标题块，回到全屏则复原 */
    public static void syncScale(Activity activity) {
        try {
            if (activity == null) return;
            float scale = isSmall(activity) ? SMALL_CONTENT_SCALE : 1.0f;
            View content = activity.findViewById(android.R.id.content);
            if (!(content instanceof ViewGroup)) return;
            View root = ((ViewGroup) content).getChildAt(0);
            if (!(root instanceof ViewGroup)) return;
            // activity_main.xml 里 ConstraintLayout 的第一个子 View 即中间的 logo/标题 LinearLayout
            View center = ((ViewGroup) root).getChildAt(0);
            if (center == null) return;
            center.setScaleX(scale);
            center.setScaleY(scale);
        } catch (Throwable t) {
            log(Log.getStackTraceString(t));
        }
    }

    public static void apply(Activity activity) {
        syncScale(activity);
    }

    public static void reset() {
    }
}
