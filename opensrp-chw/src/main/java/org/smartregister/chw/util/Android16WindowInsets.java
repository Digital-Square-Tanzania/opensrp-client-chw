package org.smartregister.chw.util;

import android.app.Activity;
import android.app.Application;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.smartregister.chw.R;

/** Keeps legacy activities, including library forms, inside Android 16's system bars. */
public final class Android16WindowInsets implements Application.ActivityLifecycleCallbacks {

    @Override
    public void onActivityPostCreated(Activity activity, Bundle savedInstanceState) {
        TypedArray attributes = activity.obtainStyledAttributes(new int[]{android.R.attr.windowIsFloating});
        boolean floating = attributes.getBoolean(0, false);
        attributes.recycle();
        if (floating) {
            return;
        }

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        View content = activity.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        // Include the AppCompat action bar, rather than padding only the activity's content.
        View root = content;
        while (root.getParent() instanceof View && root.getParent() != decor) {
            root = (View) root.getParent();
        }
        View statusBar = addBarBackground(decor, activity.getColor(R.color.chw_primary_dark));
        View navigationBar = addBarBackground(decor, Color.BLACK);
        activity.getWindow().setNavigationBarContrastEnforced(false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(activity.getWindow(), root);
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            int statusHeight = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            setBarLayout(statusBar, Gravity.TOP, ViewGroup.LayoutParams.MATCH_PARENT, statusHeight);
            updateNavigationBar(navigationBar, windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars()));
            applyInsets(view, windowInsets, left, top, right, bottom);
            // Existing layouts use fitsSystemWindows; consuming here avoids double padding.
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private static View addBarBackground(ViewGroup decor, int color) {
        View bar = new View(decor.getContext());
        bar.setBackgroundColor(color);
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        decor.addView(bar, new FrameLayout.LayoutParams(0, 0));
        return bar;
    }

    static void updateNavigationBar(View bar, Insets insets) {
        // Three-button navigation can move to either side in landscape.
        if (insets.left > 0) {
            setBarLayout(bar, Gravity.LEFT, insets.left, ViewGroup.LayoutParams.MATCH_PARENT);
        } else if (insets.right > 0) {
            setBarLayout(bar, Gravity.RIGHT, insets.right, ViewGroup.LayoutParams.MATCH_PARENT);
        } else {
            setBarLayout(bar, Gravity.BOTTOM, ViewGroup.LayoutParams.MATCH_PARENT, insets.bottom);
        }
    }

    private static void setBarLayout(View bar, int gravity, int width, int height) {
        FrameLayout.LayoutParams layout = (FrameLayout.LayoutParams) bar.getLayoutParams();
        if (layout.gravity != gravity || layout.width != width || layout.height != height) {
            layout.gravity = gravity;
            layout.width = width;
            layout.height = height;
            bar.setLayoutParams(layout);
        }
    }

    static void applyInsets(View view, WindowInsetsCompat windowInsets,
                            int left, int top, int right, int bottom) {
        Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
        view.setPadding(left + insets.left, top + insets.top,
                right + insets.right, bottom + insets.bottom);
    }

    @Override public void onActivityCreated(Activity activity, Bundle state) { }
    @Override public void onActivityStarted(Activity activity) { }
    @Override public void onActivityResumed(Activity activity) { }
    @Override public void onActivityPaused(Activity activity) { }
    @Override public void onActivityStopped(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
    @Override public void onActivityDestroyed(Activity activity) { }
}
