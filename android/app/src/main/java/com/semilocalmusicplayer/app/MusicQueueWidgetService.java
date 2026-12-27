package com.semilocalmusicplayer.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 4x4 위젯의 곡 목록을 채운다. */
public class MusicQueueWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new QueueFactory(getApplicationContext());
    }

    private static class QueueFactory implements RemoteViewsFactory {
        private final Context context;
        private JSONArray items = new JSONArray();
        private int textColor = Color.WHITE;
        private int mutedColor = Color.LTGRAY;

        QueueFactory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {}

        @Override
        public void onDataSetChanged() {
            SharedPreferences prefs = MusicWidgetProvider.prefs(context);
            textColor = prefs.getInt(MusicWidgetProvider.KEY_WIDGET_TEXT, Color.WHITE);
            mutedColor = prefs.getInt(MusicWidgetProvider.KEY_WIDGET_MUTED, Color.LTGRAY);
            try {
                items = new JSONArray(prefs.getString(MusicWidgetProvider.KEY_QUEUE, "[]"));
            } catch (JSONException error) {
                items = new JSONArray();
            }
        }

        @Override
        public void onDestroy() {}

        @Override
        public int getCount() {
            return items.length();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.music_widget_queue_row);
            JSONObject item = items.optJSONObject(position);
            if (item == null) return row;
            long duration = Math.round(item.optDouble("duration", 0));
            row.setTextViewText(R.id.widget_row_title, item.optString("title"));
            row.setTextViewText(R.id.widget_row_duration,
                    duration > 0 ? MusicWidgetProvider.formatTime(duration) : "--:--");
            row.setTextColor(R.id.widget_row_title, textColor);
            row.setTextColor(R.id.widget_row_duration, mutedColor);
            row.setOnClickFillInIntent(R.id.widget_row, new Intent()
                    .putExtra(MusicWidgetProvider.EXTRA_ITEM_ID, item.optString("id")));
            return row;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}
