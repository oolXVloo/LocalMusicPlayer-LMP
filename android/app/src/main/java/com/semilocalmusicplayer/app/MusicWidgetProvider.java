package com.semilocalmusicplayer.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

/** 4x1 위젯이자, 모든 음악 위젯(4x1, CD 2x2, 대기열 4x4)이 공유하는 상태와 갱신 로직. */
public class MusicWidgetProvider extends AppWidgetProvider {
    static final String EXTRA_WIDGET_ACTION = "music_widget_action";
    static final String EXTRA_SEEK_PERCENT = "music_widget_seek_percent";
    static final String EXTRA_ITEM_ID = "music_widget_item_id";
    static final String ACTION_OPEN = "open";
    static final String ACTION_PLAY_ITEM = "play_item";
    static final String PREFS = "music_widget_state";
    static final String KEY_QUEUE = "queue";
    static final String KEY_WIDGET_TEXT = "widget_text";
    static final String KEY_WIDGET_MUTED = "widget_muted";
    private static final String KEY_PENDING_ACTION = "pending_action";
    private static final String KEY_PENDING_SEEK = "pending_seek";
    private static final String KEY_PENDING_ITEM = "pending_item";
    private static final String KEY_TITLE = "title";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_POSITION = "position";
    private static final String KEY_PLAYING = "playing";
    private static final String KEY_SHUFFLE = "shuffle";
    private static final String KEY_REPEAT = "repeat";
    private static final String KEY_WIDGET_PANEL = "widget_panel";
    private static final String KEY_WIDGET_ACCENT = "widget_accent";
    private static final String KEY_WIDGET_TRACK = "widget_track";
    private static final int SEEK_ZONES = 5;

    private static final Class<?>[] PROVIDERS = {
            MusicWidgetProvider.class, MusicCdWidgetProvider.class, MusicQueueWidgetProvider.class
    };

    /** 이 위젯이 사용하는 레이아웃. 하위 위젯이 재정의한다. */
    protected int layoutId() {
        return R.layout.music_widget;
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean savePendingAction(Context context, Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_WIDGET_ACTION)) return false;
        String action = intent.getStringExtra(EXTRA_WIDGET_ACTION);
        if (action == null) return false;
        prefs(context).edit()
                .putString(KEY_PENDING_ACTION, action)
                .putFloat(KEY_PENDING_SEEK, intent.getFloatExtra(EXTRA_SEEK_PERCENT, -1f))
                .putString(KEY_PENDING_ITEM, intent.getStringExtra(EXTRA_ITEM_ID))
                .apply();
        return true;
    }

    static String consumePendingAction(Context context) {
        SharedPreferences prefs = prefs(context);
        String action = prefs.getString(KEY_PENDING_ACTION, "");
        if (action == null || action.isEmpty()) return "";
        float seek = prefs.getFloat(KEY_PENDING_SEEK, -1f);
        String item = prefs.getString(KEY_PENDING_ITEM, null);
        prefs.edit().remove(KEY_PENDING_ACTION).remove(KEY_PENDING_SEEK)
                .remove(KEY_PENDING_ITEM).apply();
        if (item != null) return action + ":" + item;
        return seek >= 0 ? action + ":" + seek : action;
    }

    static void updateState(Context context, String title, double duration, double position,
                            boolean playing, boolean shuffle, boolean repeat) {
        prefs(context).edit()
                .putString(KEY_TITLE, title)
                .putLong(KEY_DURATION, Math.round(duration))
                .putLong(KEY_POSITION, Math.round(position))
                .putBoolean(KEY_PLAYING, playing)
                .putBoolean(KEY_SHUFFLE, shuffle)
                .putBoolean(KEY_REPEAT, repeat)
                .apply();
        refreshState(context);
    }

    /** 앱이 종료되면 재생 중 표시가 위젯에 남지 않게 한다. */
    static void markStopped(Context context) {
        prefs(context).edit().putBoolean(KEY_PLAYING, false).apply();
        refreshState(context);
    }

    private static void refreshState(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (Class<?> provider : PROVIDERS) {
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, provider));
            if (ids.length == 0) continue;
            // 재생 위치만 바뀔 때마다 목록 어댑터까지 다시 연결하지 않도록 부분 갱신한다.
            RemoteViews views = new RemoteViews(context.getPackageName(), layoutFor(provider));
            bindState(context, views);
            manager.partiallyUpdateAppWidget(ids, views);
        }
    }

    static void updateQueue(Context context, String queueJson) {
        prefs(context).edit().putString(KEY_QUEUE, queueJson).apply();
        refreshQueueRows(context);
    }

    @SuppressWarnings("deprecation")
    private static void refreshQueueRows(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, MusicQueueWidgetProvider.class));
        if (ids.length > 0) manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_queue_list);
    }

    static void setTheme(Context context, String panel, String accent,
                         String text, String muted, String track) {
        prefs(context).edit()
                .putInt(KEY_WIDGET_PANEL, parseColor(panel, Color.rgb(25, 25, 25)))
                .putInt(KEY_WIDGET_ACCENT, parseColor(accent, Color.rgb(255, 64, 88)))
                .putInt(KEY_WIDGET_TEXT, parseColor(text, Color.WHITE))
                .putInt(KEY_WIDGET_MUTED, parseColor(muted, Color.LTGRAY))
                .putInt(KEY_WIDGET_TRACK, parseColor(track, Color.DKGRAY))
                .apply();
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (Class<?> provider : PROVIDERS) {
            updateFully(context, manager, layoutFor(provider),
                    manager.getAppWidgetIds(new ComponentName(context, provider)));
        }
        refreshQueueRows(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        updateFully(context, manager, layoutId(), appWidgetIds);
    }

    private static int layoutFor(Class<?> provider) {
        if (provider == MusicCdWidgetProvider.class) return R.layout.music_widget_cd;
        if (provider == MusicQueueWidgetProvider.class) return R.layout.music_widget_queue;
        return R.layout.music_widget;
    }

    private static void updateFully(Context context, AppWidgetManager manager, int layout, int[] ids) {
        if (ids == null || ids.length == 0) return;
        RemoteViews views = new RemoteViews(context.getPackageName(), layout);
        bindTheme(context, views, layout);
        bindActions(context, views, layout);
        bindState(context, views);
        manager.updateAppWidget(ids, views);
    }

    // 레이아웃에 없는 뷰 ID에 대한 RemoteViews 동작은 무시되므로 세 위젯이 같은 ID를 공유한다.
    private static void bindState(Context context, RemoteViews views) {
        SharedPreferences prefs = prefs(context);
        String title = prefs.getString(KEY_TITLE, "");
        long duration = prefs.getLong(KEY_DURATION, 0);
        long position = prefs.getLong(KEY_POSITION, 0);
        boolean playing = prefs.getBoolean(KEY_PLAYING, false);
        boolean shuffle = prefs.getBoolean(KEY_SHUFFLE, false);
        boolean repeat = prefs.getBoolean(KEY_REPEAT, false);
        int accent = prefs.getInt(KEY_WIDGET_ACCENT, Color.rgb(255, 64, 88));
        int muted = prefs.getInt(KEY_WIDGET_MUTED, Color.LTGRAY);

        views.setTextViewText(R.id.widget_title,
                title == null || title.trim().isEmpty() ? "음악을 재생하세요" : title);
        views.setTextViewText(R.id.widget_duration, formatTime(duration));
        long elapsedBase = SystemClock.elapsedRealtime() - Math.max(0, position) * 1000L;
        views.setChronometer(R.id.widget_position, elapsedBase, null, playing && duration > 0);
        views.setProgressBar(R.id.widget_progress, 1000,
                duration > 0 ? (int) Math.min(1000, position * 1000 / duration) : 0, false);
        views.setImageViewResource(R.id.widget_play_pause,
                playing ? R.drawable.widget_ic_pause : R.drawable.widget_ic_play);
        views.setContentDescription(R.id.widget_play_pause, playing ? "일시정지" : "재생");
        views.setInt(R.id.widget_shuffle, "setColorFilter", shuffle ? accent : muted);
        views.setContentDescription(R.id.widget_shuffle, shuffle ? "셔플 켜짐" : "셔플 꺼짐");
        views.setInt(R.id.widget_repeat, "setColorFilter", repeat ? accent : muted);
        views.setContentDescription(R.id.widget_repeat, repeat ? "한 곡 반복 켜짐" : "한 곡 반복 꺼짐");
    }

    private static void bindTheme(Context context, RemoteViews views, int layout) {
        SharedPreferences prefs = prefs(context);
        int panel = prefs.getInt(KEY_WIDGET_PANEL, Color.rgb(25, 25, 25));
        int accent = prefs.getInt(KEY_WIDGET_ACCENT, Color.rgb(255, 64, 88));
        int text = prefs.getInt(KEY_WIDGET_TEXT, Color.WHITE);
        int muted = prefs.getInt(KEY_WIDGET_MUTED, Color.LTGRAY);
        int track = prefs.getInt(KEY_WIDGET_TRACK, Color.DKGRAY);
        views.setTextColor(R.id.widget_title, text);
        views.setTextColor(R.id.widget_position, muted);
        views.setTextColor(R.id.widget_duration, muted);
        views.setInt(R.id.widget_previous, "setColorFilter", accent);
        views.setInt(R.id.widget_play_pause, "setColorFilter", accent);
        views.setInt(R.id.widget_next, "setColorFilter", accent);
        views.setInt(R.id.widget_cd_label, "setColorFilter", accent);
        if (layout != R.layout.music_widget) {
            views.setInt(R.id.widget_divider, "setBackgroundColor", track);
        }
        if (layout == R.layout.music_widget_queue) {
            views.setTextColor(R.id.widget_queue_empty, muted);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_root, "setBackgroundTintList",
                    ColorStateList.valueOf(panel));
            if (layout != R.layout.music_widget_cd) {
                views.setColorStateList(R.id.widget_progress, "setProgressTintList",
                        ColorStateList.valueOf(accent));
                views.setColorStateList(R.id.widget_progress, "setProgressBackgroundTintList",
                        ColorStateList.valueOf(track));
            }
        } else {
            views.setInt(R.id.widget_root, "setBackgroundColor", panel);
        }
    }

    private static void bindActions(Context context, RemoteViews views, int layout) {
        views.setOnClickPendingIntent(R.id.widget_previous, actionIntent(context, "previous", 1, null));
        views.setOnClickPendingIntent(R.id.widget_play_pause, actionIntent(context, "toggle", 2, null));
        views.setOnClickPendingIntent(R.id.widget_next, actionIntent(context, "next", 3, null));
        views.setOnClickPendingIntent(R.id.widget_root, actionIntent(context, ACTION_OPEN, 4, null));
        views.setOnClickPendingIntent(R.id.widget_shuffle, actionIntent(context, "shuffle", 5, null));
        views.setOnClickPendingIntent(R.id.widget_repeat, actionIntent(context, "repeat", 6, null));

        if (layout != R.layout.music_widget_cd) {
            int[] zones = {R.id.widget_seek_0, R.id.widget_seek_1, R.id.widget_seek_2,
                    R.id.widget_seek_3, R.id.widget_seek_4};
            for (int zone = 0; zone < SEEK_ZONES; zone++) {
                float percent = (float) zone / (SEEK_ZONES - 1);
                views.setOnClickPendingIntent(zones[zone],
                        actionIntent(context, "seek", 10 + zone, percent));
                views.setContentDescription(zones[zone],
                        "곡의 " + Math.round(percent * 100) + "% 지점으로 이동");
            }
        }

        if (layout == R.layout.music_widget_queue) {
            Intent adapter = new Intent(context, MusicQueueWidgetService.class);
            adapter.setData(Uri.parse(adapter.toUri(Intent.URI_INTENT_SCHEME)));
            views.setRemoteAdapter(R.id.widget_queue_list, adapter);
            views.setEmptyView(R.id.widget_queue_list, R.id.widget_queue_empty);
            // 각 행의 곡 ID를 fill-in intent로 합치려면 템플릿이 변경 가능해야 한다.
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags |= PendingIntent.FLAG_MUTABLE;
            Intent template = new Intent(context, MusicWidgetActionReceiver.class)
                    .setAction(context.getPackageName() + ".MUSIC_WIDGET_" + ACTION_PLAY_ITEM)
                    .putExtra(EXTRA_WIDGET_ACTION, ACTION_PLAY_ITEM);
            views.setPendingIntentTemplate(R.id.widget_queue_list,
                    PendingIntent.getBroadcast(context, 7, template, flags));
        }
    }

    private static PendingIntent actionIntent(Context context, String action, int requestCode, Float seek) {
        Intent intent = new Intent(context, MusicWidgetActionReceiver.class)
                .putExtra(EXTRA_WIDGET_ACTION, action)
                .setAction(context.getPackageName() + ".MUSIC_WIDGET_" + action + "_" + requestCode);
        if (seek != null) intent.putExtra(EXTRA_SEEK_PERCENT, seek);
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static String formatTime(long seconds) {
        long hours = seconds / 3600;
        long minutes = seconds / 60 % 60;
        String rest = (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        return hours > 0
                ? hours + ":" + (minutes < 10 ? "0" : "") + minutes + ":" + rest
                : minutes + ":" + rest;
    }

    private static int parseColor(String value, int fallback) {
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException | NullPointerException error) {
            return fallback;
        }
    }
}
