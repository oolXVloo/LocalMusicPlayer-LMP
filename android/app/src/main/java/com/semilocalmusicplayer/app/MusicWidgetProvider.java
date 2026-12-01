package com.semilocalmusicplayer.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

public class MusicWidgetProvider extends AppWidgetProvider {
    static final String EXTRA_WIDGET_ACTION = "music_widget_action";
    static final String EXTRA_SEEK_PERCENT = "music_widget_seek_percent";
    private static final String PREFS = "music_widget_state";
    private static final String KEY_PENDING_ACTION = "pending_action";
    private static final String KEY_PENDING_SEEK = "pending_seek";
    private static final String KEY_TITLE = "title";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_POSITION = "position";
    private static final String KEY_PLAYING = "playing";
    private static final String KEY_WIDGET_PANEL = "widget_panel";
    private static final String KEY_WIDGET_ACCENT = "widget_accent";
    private static final String KEY_WIDGET_TEXT = "widget_text";
    private static final String KEY_WIDGET_MUTED = "widget_muted";
    private static final String KEY_WIDGET_TRACK = "widget_track";
    private static final String ACTION_PREVIOUS = "previous";
    private static final String ACTION_TOGGLE = "toggle";
    private static final String ACTION_NEXT = "next";
    private static final int SEEK_ZONES = 5;

    static boolean savePendingAction(Context context, Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_WIDGET_ACTION)) return false;
        String action = intent.getStringExtra(EXTRA_WIDGET_ACTION);
        if (action == null) return false;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_PENDING_ACTION, action)
                .putFloat(KEY_PENDING_SEEK, intent.getFloatExtra(EXTRA_SEEK_PERCENT, -1f))
                .apply();
        return true;
    }

    static String consumePendingAction(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String action = prefs.getString(KEY_PENDING_ACTION, "");
        if (action == null || action.isEmpty()) return "";
        float seek = prefs.getFloat(KEY_PENDING_SEEK, -1f);
        prefs.edit().remove(KEY_PENDING_ACTION).remove(KEY_PENDING_SEEK).apply();
        return seek >= 0 ? action + ":" + seek : action;
    }

    static void updateState(Context context, String title, double duration,
                            double position, boolean playing) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_TITLE, title)
                .putLong(KEY_DURATION, Math.round(duration))
                .putLong(KEY_POSITION, Math.round(position))
                .putBoolean(KEY_PLAYING, playing)
                .apply();
        updateAll(context);
    }

    static void setTheme(Context context, String panel, String accent,
                         String text, String muted, String track) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit()
                .putInt(KEY_WIDGET_PANEL, parseColor(panel, Color.rgb(25, 25, 25)))
                .putInt(KEY_WIDGET_ACCENT, parseColor(accent, Color.rgb(255, 64, 88)))
                .putInt(KEY_WIDGET_TEXT, parseColor(text, Color.WHITE))
                .putInt(KEY_WIDGET_MUTED, parseColor(muted, Color.LTGRAY))
                .putInt(KEY_WIDGET_TRACK, parseColor(track, Color.DKGRAY))
                .apply();
        updateAll(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        updateAll(context, manager, appWidgetIds);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, MusicWidgetProvider.class);
        updateAll(context, manager, manager.getAppWidgetIds(provider));
    }

    private static void updateAll(Context context, AppWidgetManager manager, int[] ids) {
        if (ids == null || ids.length == 0) return;
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String title = prefs.getString(KEY_TITLE, "");
        long duration = prefs.getLong(KEY_DURATION, 0);
        long position = prefs.getLong(KEY_POSITION, 0);
        boolean playing = prefs.getBoolean(KEY_PLAYING, false);
        int panelColor = prefs.getInt(KEY_WIDGET_PANEL, Color.rgb(25, 25, 25));
        int accentColor = prefs.getInt(KEY_WIDGET_ACCENT, Color.rgb(255, 64, 88));
        int textColor = prefs.getInt(KEY_WIDGET_TEXT, Color.WHITE);
        int mutedColor = prefs.getInt(KEY_WIDGET_MUTED, Color.LTGRAY);
        int trackColor = prefs.getInt(KEY_WIDGET_TRACK, Color.DKGRAY);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.music_widget);
        views.setTextViewText(R.id.widget_title,
                title == null || title.trim().isEmpty() ? "로컬 음악을 재생하세요" : title);
        views.setTextViewText(R.id.widget_duration, formatTime(duration));
        long elapsedBase = SystemClock.elapsedRealtime() - Math.max(0, position) * 1000L;
        views.setChronometer(R.id.widget_position, elapsedBase, null, playing && duration > 0);
        views.setProgressBar(R.id.widget_progress, 1000,
                duration > 0 ? (int) Math.min(1000, position * 1000 / duration) : 0, false);
        views.setImageViewResource(R.id.widget_play_pause,
                playing ? R.drawable.widget_ic_pause : R.drawable.widget_ic_play);
        views.setTextColor(R.id.widget_title, textColor);
        views.setTextColor(R.id.widget_position, mutedColor);
        views.setTextColor(R.id.widget_duration, mutedColor);
        views.setInt(R.id.widget_previous, "setColorFilter", accentColor);
        views.setInt(R.id.widget_play_pause, "setColorFilter", accentColor);
        views.setInt(R.id.widget_next, "setColorFilter", accentColor);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_root, "setBackgroundTintList",
                    ColorStateList.valueOf(panelColor));
            views.setColorStateList(R.id.widget_progress, "setProgressTintList",
                    ColorStateList.valueOf(accentColor));
            views.setColorStateList(R.id.widget_progress, "setProgressBackgroundTintList",
                    ColorStateList.valueOf(trackColor));
        } else {
            views.setInt(R.id.widget_root, "setBackgroundColor", panelColor);
        }

        views.setOnClickPendingIntent(R.id.widget_previous,
                actionIntent(context, ACTION_PREVIOUS, 1, null));
        views.setContentDescription(R.id.widget_previous, "이전 곡");
        views.setOnClickPendingIntent(R.id.widget_play_pause,
                actionIntent(context, ACTION_TOGGLE, 2, null));
        views.setContentDescription(R.id.widget_play_pause, playing ? "일시정지" : "재생");
        views.setOnClickPendingIntent(R.id.widget_next,
                actionIntent(context, ACTION_NEXT, 3, null));
        views.setContentDescription(R.id.widget_next, "다음 곡");
        views.setOnClickPendingIntent(R.id.widget_root,
                actionIntent(context, "open", 4, null));
        for (int zone = 0; zone < SEEK_ZONES; zone++) {
            int viewId = context.getResources().getIdentifier(
                    "widget_seek_" + zone, "id", context.getPackageName());
            if (viewId != 0) {
                float percent = (float) zone / (SEEK_ZONES - 1);
                views.setOnClickPendingIntent(viewId,
                        actionIntent(context, "seek", 10 + zone,
                                percent));
                views.setContentDescription(viewId,
                        "곡의 " + Math.round(percent * 100) + "% 지점으로 이동");
            }
        }
        manager.updateAppWidget(ids, views);
    }

    private static PendingIntent actionIntent(Context context, String action, int requestCode, Float seek) {
        Intent intent = new Intent(context, MusicWidgetActionReceiver.class)
                .putExtra(EXTRA_WIDGET_ACTION, action)
                .setAction(context.getPackageName() + ".MUSIC_WIDGET_" + action + "_" + requestCode);
        if (seek != null) intent.putExtra(EXTRA_SEEK_PERCENT, seek);
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static String formatTime(long seconds) {
        long minutes = seconds / 60;
        long remaining = seconds % 60;
        return minutes + ":" + (remaining < 10 ? "0" : "") + remaining;
    }

    private static int parseColor(String value, int fallback) {
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException | NullPointerException error) {
            return fallback;
        }
    }
}
