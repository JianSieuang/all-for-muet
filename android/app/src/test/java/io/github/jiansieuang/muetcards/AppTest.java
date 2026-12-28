package io.github.jiansieuang.muetcards;

import static org.junit.Assert.*;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h860dp-xxhdpi")
public class AppTest {
    static final int[][] SIZES = {{179, 204}, {164, 180}, {130, 160}, {374, 204}, {250, 160}, {374, 110}, {179, 419}, {130, 300}, {374, 419}, {250, 280}, {600, 500}};
    Context context;
    Deck deck;

    @Before public void start() { context = RuntimeEnvironment.getApplication(); deck = new Deck(context); }

    static View show(Context context, Deck deck, int w, int h) {
        float d = context.getResources().getDisplayMetrics().density;
        FrameLayout host = new FrameLayout(context);
        View v = CardWidget.card(context, deck, w, h).apply(context, host);
        host.addView(v);
        host.measure(View.MeasureSpec.makeMeasureSpec((int) (w * d), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((int) (h * d), View.MeasureSpec.EXACTLY));
        host.layout(0, 0, host.getMeasuredWidth(), host.getMeasuredHeight());
        return host;
    }

    static void save(View v, String name) throws Exception {
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
    }

    /** Text that does not fit its box, words cut in the middle, and parts squeezed out of view. */
    static void faults(View v, String where, List<String> out) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof TextView && ((TextView) v).length() > 0) {
            TextView t = (TextView) v;
            Layout l = t.getLayout();
            String s = t.getText().toString();
            if (l == null || l.getHeight() + t.getPaddingTop() + t.getPaddingBottom() > t.getHeight() + 2) out.add(where + " cut: " + s);
            else {
                for (int i = 0; i < l.getLineCount() - 1; i++) {
                    int e = l.getLineEnd(i);
                    if (e < s.length() && Character.isLetter(s.charAt(e - 1)) && s.charAt(e - 1) < 0x2E80 && s.charAt(e) < 0x2E80) out.add(where + " broken: " + s);
                }
                if (t.getId() != R.id.setname && l.getEllipsisCount(l.getLineCount() - 1) > 0) out.add(where + " dots: " + s);
            }
        }
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View c = ((ViewGroup) v).getChildAt(i);
            if (c.getVisibility() == View.VISIBLE && (c.getTop() < v.getPaddingTop() || c.getBottom() > v.getHeight() - v.getPaddingBottom() + 1 || c.getRight() > v.getWidth() - v.getPaddingRight() + 1)) out.add(where + " outside: " + (c instanceof TextView ? ((TextView) c).getText() : c.getClass().getSimpleName()));
            faults(c, where, out);
        }
    }

    @Test public void thousandWordsAreThere() {
        assertEquals(20, deck.sets.size());
        for (Deck.WordSet s : deck.sets) {
            assertEquals(50, s.words.size());
            for (Deck.Word w : s.words) assertFalse(w.word, w.word.isEmpty() || w.zh.isEmpty() || w.use.isEmpty());
        }
    }

    @Test public void otherStatesFit() throws Exception {
        List<String> out = new ArrayList<>();
        for (String state : new String[] {"first", "quiz", "done"}) {
            if (state.equals("quiz")) { deck.know(0, 0); deck.toggleQuiz(); }
            if (state.equals("done")) { deck.toggleQuiz(); while (!deck.done()) deck.know(0, deck.at()); }
            for (int[] size : SIZES) {
                View v = show(context, deck, size[0], size[1]);
                faults(v, state + size[0] + "x" + size[1], out);
                save(v, "w_" + state + "_" + size[0] + "x" + size[1]);
            }
        }
        assertEquals(out.toString(), 0, out.size());
    }

    @Test public void sizesAreReadable() {
        for (int[] size : new int[][] {{250, 280}, {374, 204}, {374, 419}, {179, 419}}) {
            View v = show(context, deck, size[0], size[1]);
            float d = context.getResources().getDisplayMetrics().density;
            StringBuilder s = new StringBuilder(size[0] + "x" + size[1]);
            for (int id : new int[] {R.id.word, R.id.mean, R.id.label, R.id.use}) {
                TextView t = v.findViewById(id);
                if (t != null) s.append("  ").append(t.getTextSize() / d).append("dp high ").append(t.getHeight() / d);
            }
            assertTrue(s.toString(), ((TextView) v.findViewById(R.id.use)).getTextSize() / d >= 12);
        }
    }

    @Test public void learningASet() {
        deck.know(0, 0);
        assertEquals(1, deck.known());
        deck.know(0, 0); // the same tap twice
        assertEquals(1, deck.known());
        assertEquals(1, deck.at());
        deck.undo();
        assertEquals(0, deck.known());
        assertEquals(0, deck.at());
        for (int i = 0; i < 50; i++) deck.know(0, deck.at());
        assertTrue(deck.done());
        deck.tap("next", 0, deck.at());
        assertEquals(1, deck.set());
        assertEquals(50, new Deck(context).known(0));
        deck.open(19);
        deck.tap("next", 19, 0);
        assertEquals(0, deck.set());
        deck.tap("restart", 0, 0);
        assertEquals(0, deck.known(0));
    }

    @Test public void aTapOnTheWidgetCounts() throws Exception {
        assertTrue(show(context, deck, 374, 419).findViewById(R.id.yes).hasOnClickListeners());
        Intent tap = Shadows.shadowOf(CardWidget.tap(context, deck, "know")).getSavedIntent();
        assertFalse(context.getPackageManager().queryBroadcastReceivers(tap, 0).isEmpty());
        assertEquals(TapReceiver.class.getName(), tap.getComponent().getClassName());
        new TapReceiver().onReceive(context, tap);
        assertEquals(1, new Deck(context).known());
    }

    @Test public void onlyOurOwnNewerVersionsAreOffered() {
        SharedPreferences p = context.getSharedPreferences("updates", 0);
        String own = "{\"versionCode\":3,\"versionName\":\"1.2\",\"notes\":\"n\",\"url\":\"https://github.com/JianSieuang/all-for-muet/releases/x.apk\"}";
        Updates.Version v = Updates.read(own);
        assertNull(Updates.read(own.replace("JianSieuang", "someone")));
        assertNull(Updates.read("<html>"));
        long now = 1_800_000_000_000L;
        assertTrue(Updates.dueToTell(p, v, 2, now));
        assertFalse(Updates.dueToTell(p, v, 3, now));
        p.edit().putInt("laterCode", 3).putLong("laterAt", now).commit();
        assertFalse(Updates.dueToTell(p, v, 2, now + 3600_000L));
        assertTrue(Updates.dueToTell(p, v, 2, now + 4 * 86_400_000L));
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        AlertDialog d = Updates.tell(a, p, v);
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        Intent opened = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(v.url, opened.getDataString());
    }

    void app(String name) throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.findViewById(android.R.id.content);
        save(root, name + "_words");
        a.findViewById(R.id.yes).performClick();
        assertEquals(1, new Deck(context).known());
        a.findViewById(R.id.tab_tips).performClick();
        ViewGroup tips = a.findViewById(R.id.page_tips);
        tips.getChildAt(2).performClick();
        layout(root);
        save(root, name + "_tips");
        a.findViewById(R.id.tab_practice).performClick();
        ViewGroup page = a.findViewById(R.id.page_practice);
        layout(root);
        save(root, name + "_ask");
        for (int q = 0; q < 10; q++) {
            page.getChildAt(3).performClick();
            if (q == 0) { layout(root); save(root, name + "_answer"); }
            page.getChildAt(page.getChildCount() - 1).performClick();
        }
        assertTrue(((TextView) page.getChildAt(0)).getText().toString().startsWith("Practice done"));
    }

    static void layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(v.getWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(v.getHeight(), View.MeasureSpec.EXACTLY));
        v.layout(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
    }

    @Test public void theAppWorks() throws Exception { app("app"); }

    @Test @Config(sdk = 28, qualifiers = "w360dp-h740dp-night-xhdpi") public void theAppWorksOnAnOldPhoneInDarkMode() throws Exception {
        app("old");
        save(show(context, deck, 374, 204), "w_night");
    }
}
