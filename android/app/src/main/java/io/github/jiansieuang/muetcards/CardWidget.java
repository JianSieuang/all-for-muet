package io.github.jiansieuang.muetcards;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CardWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        update(context, manager, id);
    }

    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (int id : manager.getAppWidgetIds(new ComponentName(context, CardWidget.class))) update(context, manager, id);
    }

    private static void update(Context context, AppWidgetManager manager, int id) {
        Bundle options = manager.getAppWidgetOptions(id);
        Deck deck = new Deck(context);
        if (Build.VERSION.SDK_INT >= 31) {
            ArrayList<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (sizes != null && !sizes.isEmpty()) {
                Map<SizeF, RemoteViews> views = new LinkedHashMap<>();
                for (SizeF size : sizes) if (views.size() < 8) views.put(size, card(context, deck, (int) size.getWidth(), (int) size.getHeight()));
                manager.updateAppWidget(id, new RemoteViews(views));
                return;
            }
        }
        int wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0), high = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0);
            high = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
        }
        manager.updateAppWidget(id, card(context, deck, wide > 0 ? wide : 160, high > 0 ? high : 160));
    }

    static PendingIntent tap(Context context, Deck deck, String action) {
        // The address makes each action of each card its own intent.
        Intent intent = new Intent(context, TapReceiver.class).setAction(action).putExtra("set", deck.set()).putExtra("card", deck.at())
                .setData(Uri.parse("muet://" + action + "/" + deck.set() + "/" + deck.at()));
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void size(RemoteViews v, int id, int dp) { v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp); }

    /** The card for a widget of this size in dp. */
    static RemoteViews card(Context context, Deck deck, int width, int height) {
        float d = context.getResources().getDisplayMetrics().density;
        boolean wide = width >= 250, flat = wide && height < 150, large = wide && height >= 280, small = !flat && height < (wide ? 200 : 280);
        if (small) wide = false;
        RemoteViews v = new RemoteViews(context.getPackageName(), flat ? R.layout.card_flat : large ? R.layout.card_large : wide ? R.layout.card_wide : small ? R.layout.card_small : R.layout.card_tall);

        boolean done = deck.done(), hidden = deck.hidden(), icons = !wide || flat;
        Deck.Word w = deck.word();
        int n = deck.set() + 1, next = n % deck.sets.size() + 1;
        String word = done ? "Set " + n + " done" : w.word, zh = done ? deck.size() + " 个词都会了" : hidden ? "?" : w.zh, use = done ? "All " + deck.size() + " words known" : w.use;
        String count = deck.known() + " of " + deck.size() + " known";

        // Share the room between the texts, in dp. "room" is the height less all that is fixed in the layout.
        int wordWide, useWide, room, box = 0;
        if (flat) { wordWide = width - 128; useWide = 0; room = height - 26; }
        else if (small) { wordWide = useWide = width - 28; room = height - 72; box = 4; }
        else if (large) { wordWide = width - 32; useWide = width - 56; room = height - 156; box = height < 330 ? 18 : 40; v.setViewVisibility(R.id.label, height < 330 ? View.GONE : View.VISIBLE); }
        else if (wide) { wordWide = (width - 44) / 2; useWide = wordWide - 24; room = height - 115; }
        else { wordWide = width - 24; useWide = width - 48; room = height - 180; box = 17; }
        int meanSize = Fit.size(zh, width < 150 ? 15 : 18, 11, d, wordWide, 26, false);
        room -= Fit.height(zh, meanSize, d, wordWide, false);
        int least = flat || wide && !large ? 0 : box + Fit.height(use, small ? 11 : 13, d, useWide, false);
        if (small && room - least < Fit.height(word, 13, d, wordWide, true)) least = 0;
        int wordSize = Fit.size(word, 34, 8, d, wordWide, Math.min(room - least, large ? 84 : 200), true);
        int left = wide && !large ? height - 137 : room - Fit.height(word, wordSize, d, wordWide, true) - box;
        boolean useFits = !flat && (!small || least > 0);

        v.setTextViewText(R.id.word, word);
        size(v, R.id.word, wordSize);
        v.setTextViewText(R.id.mean, zh);
        size(v, R.id.mean, meanSize);
        v.setContentDescription(R.id.mean, hidden ? "Meaning hidden" : zh);
        if (!flat) {
            v.setViewVisibility(R.id.use, useFits ? View.VISIBLE : View.GONE);
            v.setTextViewText(R.id.use, use);
            size(v, R.id.use, Fit.size(use, large ? 18 : 15, 8, d, useWide, left, false));
            v.setTextViewText(R.id.tag, done ? "done" : small ? w.pos : w.posName());
            v.setViewVisibility(R.id.tag, small && (hidden || 100 + 18 + Fit.width(done ? "done" : w.pos, 13, d) > width - 28) ? View.GONE : View.VISIBLE);
        }
        if (!flat && !small) {
            v.setTextViewText(R.id.setname, width >= 300 ? "Set " + n + " · " + deck.current().name : "Set " + n);
            v.setTextViewText(R.id.count, wide ? count : deck.known() + "/" + deck.size());
            v.setViewVisibility(R.id.count, wide && width < 330 ? View.GONE : View.VISIBLE);
            v.setViewVisibility(R.id.undo, deck.canUndo() ? View.VISIBLE : width < 150 ? View.GONE : View.INVISIBLE);
            v.setImageViewResource(R.id.quiz, deck.quiz() ? R.drawable.ic_eye_off : R.drawable.ic_eye);
            v.setContentDescription(R.id.quiz, deck.quiz() ? "Always show meanings" : "Hide meanings, quiz me");
            v.setContentDescription(R.id.next, "Go to set " + next);
            v.setOnClickPendingIntent(R.id.undo, tap(context, deck, "undo"));
            v.setOnClickPendingIntent(R.id.quiz, tap(context, deck, "quiz"));
            v.setOnClickPendingIntent(R.id.next, tap(context, deck, "next"));
            if (!wide || large) v.setProgressBar(R.id.progress, deck.size(), deck.known(), false);
        }

        // Not yet and Know it. On a finished set: start it again, or go to the next one.
        v.setViewVisibility(R.id.show, hidden ? View.VISIBLE : View.GONE);
        if (icons) {
            v.setViewVisibility(R.id.slack, hidden ? View.GONE : View.VISIBLE);
            v.setTextViewText(R.id.show, width < 170 || flat ? "Show" : "Show meaning");
        }
        v.setViewVisibility(R.id.no, hidden ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.yes, hidden ? View.GONE : View.VISIBLE);
        if (icons) {
            v.setImageViewResource(R.id.no, done ? R.drawable.ic_restart : R.drawable.ic_x);
            v.setImageViewResource(R.id.yes, done ? R.drawable.ic_arrow : R.drawable.ic_check);
        } else {
            v.setTextViewText(R.id.no, done ? "Again" : "Not yet");
            v.setTextViewText(R.id.yes, done ? "Next set" : "Know it");
        }
        v.setContentDescription(R.id.no, done ? "Learn set " + n + " again" : "Not yet");
        v.setContentDescription(R.id.yes, done ? "Next set" : "Know it");
        v.setOnClickPendingIntent(R.id.show, tap(context, deck, "show"));
        v.setOnClickPendingIntent(R.id.no, tap(context, deck, done ? "restart" : "notyet"));
        v.setOnClickPendingIntent(R.id.yes, tap(context, deck, done ? "next" : "know"));
        v.setOnClickPendingIntent(R.id.word, PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
