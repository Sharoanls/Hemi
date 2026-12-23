package com.himalayan450.garage;

import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

/** Pads a view by the system bars, the camera's cut and the keyboard. */
public class BarsInsets implements View.OnApplyWindowInsetsListener {
    @Override
    @SuppressWarnings("deprecation") // Android 10 has only the old names
    public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        }
        v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
        return in.consumeSystemWindowInsets();
    }
}
