package io.github.jiansieuang.muetcards;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** Each of the 1,000 words, drawn at real widget sizes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xhdpi")
public class FitWideTest {
    @Test public void everyWordFits() {
        Context context = RuntimeEnvironment.getApplication();
        Deck deck = new Deck(context);
        List<String> out = new ArrayList<>();
        for (int[] size : new int[][] {{374, 204}, {250, 160}, {250, 200}, {374, 110}}) for (int s = 0; s < 20; s++) {
            deck.open(s);
            for (int i = 0; i < 50; i++) {
                AppTest.faults(AppTest.show(context, deck, size[0], size[1]), size[0] + "x" + size[1], out);
                deck.notYet(s, i);
            }
        }
        for (String fault : out) System.out.println("FAULT " + fault);
        assertEquals("faults", 0, out.size());
    }
}
