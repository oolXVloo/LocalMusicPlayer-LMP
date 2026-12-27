package com.semilocalmusicplayer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MusicWidgetActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null
                ? ""
                : intent.getStringExtra(MusicWidgetProvider.EXTRA_WIDGET_ACTION);
        if ("open".equals(action)) {
            launchApp(context, intent);
            return;
        }
        if (!MainActivity.dispatchWidgetAction(context, intent)) {
            launchApp(context, intent);
        }
    }

    private void launchApp(Context context, Intent source) {
        Intent launch = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (source != null) {
            launch.putExtra(MusicWidgetProvider.EXTRA_WIDGET_ACTION,
                    source.getStringExtra(MusicWidgetProvider.EXTRA_WIDGET_ACTION));
            if (source.hasExtra(MusicWidgetProvider.EXTRA_ITEM_ID)) {
                launch.putExtra(MusicWidgetProvider.EXTRA_ITEM_ID,
                        source.getStringExtra(MusicWidgetProvider.EXTRA_ITEM_ID));
            }
            if (source.hasExtra(MusicWidgetProvider.EXTRA_SEEK_PERCENT)) {
                launch.putExtra(MusicWidgetProvider.EXTRA_SEEK_PERCENT,
                        source.getFloatExtra(MusicWidgetProvider.EXTRA_SEEK_PERCENT, -1f));
            }
        }
        context.startActivity(launch);
    }
}
