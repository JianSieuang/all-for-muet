package io.github.jiansieuang.muetcards;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/** Draws the technique tips and the "best answer" practice from assets/tips.json. */
final class Tips {
    private final Activity a;
    private final JSONObject data;
    private final LinearLayout tips, practice;
    private final Runnable toTop;
    private List<Integer> questions, options;
    private int at, score, pick = -1;

    Tips(Activity activity, LinearLayout tips, LinearLayout practice, Runnable toTop) {
        a = activity;
        this.tips = tips;
        this.practice = practice;
        this.toTop = toTop;
        try (InputStream in = a.getAssets().open("tips.json"); Scanner s = new Scanner(in, StandardCharsets.UTF_8.name())) {
            data = new JSONObject(s.useDelimiter("\\A").next());
            drawTips();
            restart();
        } catch (IOException | JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private int dp(float n) { return Math.round(n * a.getResources().getDisplayMetrics().density); }

    private TextView text(ViewGroup to, String words, int sp, int color, boolean bold, int top) {
        TextView v = new TextView(a);
        v.setText(words);
        v.setTextSize(sp);
        v.setTextColor(a.getColor(color));
        v.setLineSpacing(0, 1.12f);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        to.addView(v, p);
        return v;
    }

    private GradientDrawable plate(int color, int line, int width) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(a.getColor(color));
        g.setCornerRadius(dp(16));
        g.setStroke(dp(width), a.getColor(line));
        return g;
    }

    private LinearLayout card(ViewGroup to, int top) {
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackground(plate(R.color.card, R.color.card_line, 1));
        v.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        to.addView(v, p);
        return v;
    }

    private TextView button(ViewGroup to, String words, View.OnClickListener tap) {
        TextView v = text(to, words, 16, R.color.white, true, 16);
        v.setBackgroundResource(R.drawable.pill_page);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(52));
        v.setOnClickListener(tap);
        return v;
    }

    private void drawTips() throws JSONException {
        JSONArray groups = data.getJSONArray("tips");
        for (int g = 0; g < groups.length(); g++) {
            JSONObject group = groups.getJSONObject(g);
            text(tips, group.getString("t"), 20, R.color.page_ink, true, g == 0 ? 0 : 26);
            text(tips, group.getString("zh"), 15, R.color.page_soft, false, 2);
            JSONArray items = group.getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                LinearLayout card = card(tips, 10), body = new LinearLayout(a);
                TextView title = text(card, "", 17, R.color.page_ink, true, 0);
                text(card, item.getString("zh"), 15, R.color.page_soft, false, 2);
                body.setOrientation(LinearLayout.VERTICAL);
                card.addView(body);
                JSONArray steps = item.getJSONArray("steps");
                for (int s = 0; s < steps.length(); s++) {
                    text(body, (s + 1) + ". " + steps.getJSONArray(s).getString(0), 16, R.color.page_ink, false, 14);
                    text(body, steps.getJSONArray(s).getString(1), 15, R.color.page_soft, false, 2);
                }
                if (item.has("weak")) {
                    text(body, "Weaker", 14, R.color.wrong, true, 16);
                    text(body, item.getString("weak"), 16, R.color.page_ink, false, 2);
                    text(body, "Stronger", 14, R.color.right, true, 12);
                    text(body, item.getString("strong"), 16, R.color.page_ink, false, 2);
                }
                String name = item.getString("t");
                View.OnClickListener turn = v -> {
                    boolean open = v == null ? false : body.getVisibility() != View.VISIBLE;
                    body.setVisibility(open ? View.VISIBLE : View.GONE);
                    title.setText((open ? "▾  " : "▸  ") + name);
                    title.setContentDescription(name + (open ? ", open" : ", closed"));
                };
                turn.onClick(null);
                card.setOnClickListener(turn);
            }
        }
    }

    private static List<Integer> mixed(int n) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(i);
        Collections.shuffle(list);
        return list;
    }

    private void restart() throws JSONException {
        questions = mixed(data.getJSONArray("practice").length());
        at = score = 0;
        ask();
    }

    private void ask() throws JSONException {
        pick = -1;
        options = mixed(4);
        drawPractice();
        toTop.run();
    }

    private void drawPractice() throws JSONException {
        practice.removeAllViews();
        if (at >= questions.size()) {
            text(practice, "Practice done: " + score + " of " + questions.size(), 24, R.color.page_ink, true, 0);
            text(practice, "The reason matters more than the score. Practise again and say each reason before you tap.", 16, R.color.page_soft, false, 8);
            button(practice, "Practise again", v -> run(this::restart));
            return;
        }
        JSONObject q = data.getJSONArray("practice").getJSONObject(questions.get(at));
        int best = q.getInt("a");
        text(practice, "Best answer " + (at + 1) + " of " + questions.size() + "  ·  Score " + score, 14, R.color.page_soft, false, 0);
        text(card(practice, 10), q.getString("p"), 17, R.color.page_ink, false, 0);
        text(practice, q.getString("q"), 18, R.color.page_ink, true, 16);
        for (int k : options) {
            LinearLayout option = card(practice, 10);
            option.setMinimumHeight(dp(52));
            option.setGravity(Gravity.CENTER_VERTICAL);
            String words = q.getJSONArray("o").getString(k);
            if (pick < 0) {
                text(option, words, 16, R.color.page_ink, false, 0);
                option.setOnClickListener(v -> { if (pick < 0) { pick = k; if (k == best) score++; run(this::drawPractice); } });
                option.setForeground(a.getDrawable(R.drawable.press));
            } else {
                int color = k == best ? R.color.right : k == pick ? R.color.wrong : R.color.page_soft;
                option.setBackground(plate(R.color.card, k == best || k == pick ? color : R.color.card_line, k == best || k == pick ? 2 : 1));
                text(option, k == best ? "✓ Best answer" : k == pick ? "✗ Your answer" : "Weaker", 14, color, true, 0);
                text(option, words, 16, R.color.page_ink, true, 2);
                text(option, q.getJSONArray("why").getString(k), 16, R.color.page_ink, false, 4);
            }
        }
        if (pick >= 0) button(practice, at + 1 < questions.size() ? "Next question" : "See my score", v -> run(() -> { at++; ask(); }));
    }

    private interface Step { void go() throws JSONException; }

    private static void run(Step step) {
        try { step.go(); } catch (JSONException e) { throw new IllegalStateException(e); }
    }
}
