package com.himalayan450.garage;

import com.reau.app.R;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers so the widget pop-ups match the app's dark look. */
final class Ui {
    static final int INK = 0xFFF7F3EE, MUTE = 0xFFD9D0C7, DIM = 0xFFA89E94, LIME = 0xFFFF6B00, RED = 0xFFFF4D5E;

    private Ui() { }

    static int dp(Activity a, float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics())); }

    static LinearLayout column(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(a, 22);
        l.setPadding(p, p, p, dp(a, 16));
        return l;
    }

    static TextView text(Activity a, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        // The app's own two typefaces: the tall one for headings and numbers, the plain one for reading.
        try { t.setTypeface(a.getResources().getFont(bold && sp >= 20 ? R.font.big_shoulders_900 : bold ? R.font.geist_700 : R.font.geist_400)); }
        catch (android.content.res.Resources.NotFoundException e) { if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); }
        return t;
    }

    static TextView label(Activity a, String s) {
        TextView t = text(a, s, 13, MUTE, false);
        t.setPadding(0, dp(a, 14), 0, dp(a, 6));
        return t;
    }

    static EditText field(Activity a, String hint, boolean decimal) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setTextColor(INK);
        e.setHintTextColor(DIM);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        e.setSingleLine(true);
        e.setInputType(decimal ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL : InputType.TYPE_CLASS_NUMBER);
        e.setBackgroundResource(R.drawable.w_field);
        int p = dp(a, 14);
        e.setPadding(p, dp(a, 12), p, dp(a, 12));
        e.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    static EditText textField(Activity a, String hint) {
        EditText e = field(a, hint, false);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        return e;
    }

    static TextView button(Activity a, String s, int kind) {
        TextView b = text(a, s, 15, kind == 1 ? 0xFF140800 : kind == 2 ? 0xFFFFB0B8 : INK, true);
        b.setGravity(Gravity.CENTER);
        int p = dp(a, 18);
        b.setPadding(p, 0, p, 0);
        b.setMinHeight(dp(a, 48));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(a, 24));
        g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        g.setColors(kind == 1 ? new int[]{0xFFFF8A30, 0xFFFF6200} : kind == 2 ? new int[]{0x4DFF4D5E, 0x26FF4D5E} : new int[]{0x33FFFFFF, 0x17FFFFFF});
        g.setStroke(dp(a, 1), kind == 1 ? 0x80FFD9B8 : kind == 2 ? 0x99FF7884 : 0x47FFFFFF);
        b.setBackground(g);
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    static LinearLayout row(Activity a) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(a, 20), 0, 0);
        return r;
    }

    static LinearLayout.LayoutParams gap(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(a, 8);
        return lp;
    }

    static void tint(android.widget.CompoundButton b) { b.setButtonTintList(ColorStateList.valueOf(LIME)); b.setTextColor(INK); }
}
