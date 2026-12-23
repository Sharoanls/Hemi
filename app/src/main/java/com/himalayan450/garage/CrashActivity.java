package com.himalayan450.garage;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "Are you OK?", over the lock screen, with one button big enough for a glove. The counting is RideService's: closing this screen stops nothing. */
public class CrashActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView title, count, say, ok, now;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (android.os.Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> { });
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout l = Ui.column(this);
        l.setBackgroundColor(0xFF000000);
        l.setGravity(Gravity.CENTER);
        title = Ui.text(this, "Are you OK?", 40, Ui.INK, true);
        title.setGravity(Gravity.CENTER);
        count = Ui.text(this, "", 110, Ui.LIME, true);
        count.setGravity(Gravity.CENTER);
        say = Ui.text(this, "", 17, Ui.MUTE, false);
        say.setGravity(Gravity.CENTER);
        say.setPadding(0, 0, 0, Ui.dp(this, 28));
        ok = Ui.button(this, "I'm OK", 1);
        ok.setTypeface(title.getTypeface());
        ok.setTextSize(38);
        ok.setMinHeight(Ui.dp(this, 170));
        ok.setOnClickListener(v -> { RideService.go(this, RideService.OK, null); finish(); });
        now = Ui.button(this, "Send my location now", 0);
        now.setMinHeight(Ui.dp(this, 60));
        now.setOnClickListener(v -> RideService.go(this, RideService.HELP, null));
        TextView call = Ui.button(this, "Call 112", 2);
        call.setMinHeight(Ui.dp(this, 60));
        call.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))); } catch (RuntimeException ignored) { } });
        LinearLayout.LayoutParams w = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        w.bottomMargin = Ui.dp(this, 12);
        l.addView(title);
        l.addView(count);
        l.addView(say);
        l.addView(ok, w);
        l.addView(now, w);
        l.addView(call, w);
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.setBackgroundColor(0xFF000000);
        box.addView(l);
        box.setOnApplyWindowInsetsListener(new BarsInsets());
        setContentView(box);
    }

    private final Runnable draw = new Runnable() {
        @Override
        public void run() {
            RideService s = RideService.live;
            if (s == null || s.asking() == 0) { finish(); return; }
            boolean counting = s.asking() == 1;
            title.setText(s.testing() ? "Crash alert test" : counting ? "Are you OK?" : "Texting your contacts");
            count.setText(counting ? String.valueOf(s.secondsLeft()) : "");
            count.setVisibility(counting ? android.view.View.VISIBLE : android.view.View.GONE);
            say.setText(counting ? s.testing() ? "Only a test: nobody is messaged." : "When this reaches zero, your contacts get a text with your location." : s.outcome());
            ok.setText(counting ? "I'm OK" : s.testing() ? "Close" : "I'm OK, tell them");
            now.setVisibility(counting && !s.testing() ? android.view.View.VISIBLE : android.view.View.GONE);
            h.postDelayed(this, 250);
        }
    };

    @Override protected void onResume() { super.onResume(); h.post(draw); }

    @Override protected void onPause() { super.onPause(); h.removeCallbacks(draw); }

    /** Back must not look like an answer. */
    @Override
    @android.annotation.SuppressLint("GestureBackNavigation")
    public void onBackPressed() { }
}
