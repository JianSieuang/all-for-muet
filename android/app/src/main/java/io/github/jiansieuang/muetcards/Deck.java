package io.github.jiansieuang.muetcards;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The word sets, and what the person knows. The app and every widget share one state. */
final class Deck {
    static final class Word {
        final String word, pos, zh, use;
        Word(String[] p) { word = p[0]; pos = p[1]; zh = p[2]; use = p[3]; }
        String posName() {
            switch (pos) {
                case "v": return "verb";
                case "n": return "noun";
                case "phr": return "phrase";
                default: return pos;
            }
        }
    }

    static final class WordSet {
        final String name;
        final List<Word> words = new ArrayList<>();
        WordSet(String name) { this.name = name; }
    }

    private static volatile List<WordSet> cache;

    final List<WordSet> sets;
    private final SharedPreferences prefs;

    Deck(Context context) {
        sets = load(context);
        prefs = context.getSharedPreferences("deck", Context.MODE_PRIVATE);
    }

    private static List<WordSet> load(Context context) {
        List<WordSet> found = cache;
        if (found != null) return found;
        found = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(context.getAssets().open("words.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.startsWith("# ")) found.add(new WordSet(line.substring(2)));
                else if (!line.isEmpty()) found.get(found.size() - 1).words.add(new Word(line.split("\\|", 4)));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return cache = found;
    }

    int set() { return Math.floorMod(prefs.getInt("set", 0), sets.size()); }
    WordSet current() { return sets.get(set()); }
    int size() { return current().words.size(); }
    int at() { return Math.floorMod(prefs.getInt("at", 0), size()); }
    Word word() { return current().words.get(at()); }
    /** One bit for each word of a set. */
    private long mask(int set) { return prefs.getLong("known" + set, 0); }
    int known(int set) { return Long.bitCount(mask(set)); }
    int known() { return known(set()); }
    int knownInAll() { int n = 0; for (int i = 0; i < sets.size(); i++) n += known(i); return n; }
    boolean done() { return known() >= size(); }
    boolean quiz() { return prefs.getBoolean("quiz", false); }
    boolean hidden() { return !done() && quiz() && !prefs.getBoolean("open", false); }
    boolean canUndo() { return prefs.getInt("last", -1) >= 0; }

    /** The next word of the set that is not known yet, after this one. */
    private int next(int from, long mask) {
        for (int i = 1; i <= size(); i++) {
            int k = (from + i) % size();
            if ((mask >> k & 1) == 0) return k;
        }
        return from;
    }

    // A tap names its card, so a second tap on an old picture of the widget changes nothing.
    private boolean stale(int set, int card) { return set != set() || card != at() || done(); }

    void know(int set, int card) {
        if (stale(set, card)) return;
        long mask = mask(set) | 1L << card;
        prefs.edit().putLong("known" + set, mask).putInt("last", card).putInt("at", next(card, mask)).putBoolean("open", false).commit();
    }

    void notYet(int set, int card) {
        if (stale(set, card)) return;
        prefs.edit().putInt("last", -1).putInt("at", next(card, mask(set))).putBoolean("open", false).commit();
    }

    void undo() {
        int last = prefs.getInt("last", -1);
        if (last < 0) return;
        prefs.edit().putLong("known" + set(), mask(set()) & ~(1L << last)).putInt("at", last).putInt("last", -1).putBoolean("open", false).commit();
    }

    void show() { prefs.edit().putBoolean("open", true).commit(); }

    void toggleQuiz() { prefs.edit().putBoolean("quiz", !quiz()).putBoolean("open", false).commit(); }

    void open(int set) {
        int to = Math.floorMod(set, sets.size());
        prefs.edit().putInt("set", to).putInt("last", -1).putBoolean("open", false).commit();
        prefs.edit().putInt("at", next(size() - 1, mask(to))).commit();
    }

    void restart(int set) {
        prefs.edit().putLong("known" + set, 0).commit();
        open(set);
    }

    void tap(String action, int set, int card) {
        switch (action) {
            case "know": know(set, card); break;
            case "notyet": notYet(set, card); break;
            case "undo": undo(); break;
            case "show": show(); break;
            case "quiz": toggleQuiz(); break;
            case "next": if (set == set()) open(set + 1); break;
            case "restart": if (set == set() && done()) restart(set); break;
            default: break;
        }
    }
}
