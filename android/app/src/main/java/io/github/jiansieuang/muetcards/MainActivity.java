package io.github.jiansieuang.muetcards;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** Words (the same cards as the widget), technique tips, and practice. */
public class MainActivity extends Activity {
    private static final int[] TABS = {R.id.tab_words, R.id.tab_tips, R.id.tab_practice}, PAGES = {R.id.page_words, R.id.page_tips, R.id.page_practice};
    private Deck deck;
    private int tab;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.main);
        deck = new Deck(this);
        new Tips(this, findViewById(R.id.page_tips), findViewById(R.id.page_practice), () -> findViewById(R.id.scroll).scrollTo(0, 0));
        for (int i = 0; i < TABS.length; i++) { int to = i; findViewById(TABS[i]).setOnClickListener(v -> open(to)); }
        open(saved == null ? 0 : saved.getInt("tab"));
        ((TextView) findViewById(R.id.version)).setText("Version " + versionName() + "  ·  Check for updates");
        findViewById(R.id.version).setOnClickListener(v -> Updates.look(this, true));
        on(R.id.undo, "undo");
        on(R.id.quiz, "quiz");
        on(R.id.next, "next");
        on(R.id.show, "show");
        findViewById(R.id.no).setOnClickListener(v -> act(deck.done() ? "restart" : "notyet"));
        findViewById(R.id.yes).setOnClickListener(v -> act(deck.done() ? "next" : "know"));
        findViewById(R.id.pick).setOnClickListener(v -> pick());
        findViewById(R.id.add).setOnClickListener(v -> addWidget());
        findViewById(R.id.site).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://jiansieuang.github.io/all-for-muet/")));
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override protected void onResume() { super.onResume(); draw(); Updates.look(this, false); }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putInt("tab", tab); }

    private void open(int to) {
        tab = to;
        for (int i = 0; i < TABS.length; i++) {
            findViewById(PAGES[i]).setVisibility(i == to ? View.VISIBLE : View.GONE);
            findViewById(TABS[i]).setSelected(i == to);
        }
        findViewById(R.id.scroll).scrollTo(0, 0);
    }

    private void on(int id, String action) { findViewById(id).setOnClickListener(v -> act(action)); }

    private void act(String action) {
        deck.tap(action, deck.set(), deck.at());
        draw();
        CardWidget.refresh(this);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private void pick() {
        String[] names = new String[deck.sets.size()];
        for (int i = 0; i < names.length; i++) names[i] = (i + 1) + ". " + deck.sets.get(i).name + "  " + deck.known(i) + "/" + deck.sets.get(i).words.size();
        new AlertDialog.Builder(this).setTitle("Choose a set").setItems(names, (dialog, i) -> { deck.open(i); draw(); CardWidget.refresh(this); }).show();
    }

    private void addWidget() {
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        boolean asked = false;
        try {
            asked = manager.isRequestPinAppWidgetSupported() && manager.requestPinAppWidget(new ComponentName(this, CardWidget.class), null, null);
        } catch (IllegalStateException ignored) { }
        // Some phones say yes and then show nothing, so the way by hand always stands under the button.
        if (!asked) Toast.makeText(this, R.string.by_hand, Toast.LENGTH_LONG).show();
    }

    private void text(int id, String text) { ((TextView) findViewById(id)).setText(text); }

    private void draw() {
        boolean done = deck.done(), hidden = deck.hidden();
        Deck.Word w = deck.word();
        int n = deck.set() + 1;
        text(R.id.pick, "Set " + n + " · " + deck.current().name + "  ▾");
        text(R.id.tag, done ? "done" : w.posName());
        text(R.id.word, done ? "Set " + n + " done" : w.word);
        text(R.id.mean, done ? deck.size() + " 个词都会了" : hidden ? "?" : w.zh);
        findViewById(R.id.mean).setContentDescription(hidden ? "Meaning hidden" : null);
        text(R.id.use, done ? "All " + deck.size() + " words known" : w.use);
        text(R.id.count, deck.known() + " of " + deck.size() + " known in this set · " + deck.knownInAll() + " of 1,000 in all");
        ((ProgressBar) findViewById(R.id.progress)).setMax(deck.size());
        ((ProgressBar) findViewById(R.id.progress)).setProgress(deck.known());
        findViewById(R.id.undo).setVisibility(deck.canUndo() ? View.VISIBLE : View.INVISIBLE);
        ImageView eye = findViewById(R.id.quiz);
        eye.setImageResource(deck.quiz() ? R.drawable.ic_eye_off : R.drawable.ic_eye);
        eye.setContentDescription(deck.quiz() ? "Always show meanings" : "Hide meanings, quiz me");
        text(R.id.no, done ? "Again" : "Not yet");
        text(R.id.yes, done ? "Next set" : "Know it");
        findViewById(R.id.show).setVisibility(hidden ? View.VISIBLE : View.GONE);
        findViewById(R.id.no).setVisibility(hidden ? View.GONE : View.VISIBLE);
        findViewById(R.id.yes).setVisibility(hidden ? View.GONE : View.VISIBLE);
    }
}
