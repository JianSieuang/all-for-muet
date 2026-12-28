package io.github.jiansieuang.muetcards;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TapReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent.getAction() == null) return;
        new Deck(context).tap(intent.getAction(), intent.getIntExtra("set", -1), intent.getIntExtra("card", -1));
        CardWidget.refresh(context);
    }
}
