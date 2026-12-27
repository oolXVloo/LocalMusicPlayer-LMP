package com.semilocalmusicplayer.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

@CapacitorPlugin(name = "MusicWidget")
public class MusicWidgetPlugin extends Plugin {
    private static final String DURATION_PREFS = "music_widget_durations";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicInteger queueVersion = new AtomicInteger();

    @PluginMethod
    public void updateState(PluginCall call) {
        JSObject state = call.getData();
        MusicWidgetProvider.updateState(
                getContext(),
                state.optString("title", ""),
                Math.max(0, state.optDouble("duration", 0)),
                Math.max(0, state.optDouble("position", 0)),
                state.optBoolean("isPlaying", false),
                state.optBoolean("shuffle", false),
                state.optBoolean("repeat", false));
        call.resolve();
    }

    /** 다음 곡 목록을 저장한다. 길이를 모르는 로컬 파일은 백그라운드에서 읽어 채운다. */
    @PluginMethod
    public void updateQueue(PluginCall call) {
        JSArray items = call.getArray("items", new JSArray());
        int version = queueVersion.incrementAndGet();
        Context context = getContext();
        executor.execute(() -> {
            SharedPreferences cache = context.getSharedPreferences(DURATION_PREFS, Context.MODE_PRIVATE);
            JSONArray unknown = new JSONArray();
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null || item.optDouble("duration", 0) > 0) continue;
                String uri = item.optString("uri", "");
                if (uri.isEmpty()) continue;
                if (cache.contains(uri)) putDuration(item, cache.getLong(uri, 0));
                else unknown.put(item);
            }
            if (version != queueVersion.get()) return;
            MusicWidgetProvider.updateQueue(context, items.toString());
            if (unknown.length() == 0) return;

            SharedPreferences.Editor editor = cache.edit();
            for (int i = 0; i < unknown.length(); i++) {
                if (version != queueVersion.get()) break;
                JSONObject item = unknown.optJSONObject(i);
                String uri = item.optString("uri");
                long seconds = readDuration(context, uri);
                editor.putLong(uri, seconds);
                putDuration(item, seconds);
            }
            editor.apply();
            if (version == queueVersion.get()) MusicWidgetProvider.updateQueue(context, items.toString());
        });
        call.resolve();
    }

    private static void putDuration(JSONObject item, long seconds) {
        try {
            item.put("duration", seconds);
        } catch (JSONException ignored) {
            // 유한한 정수이므로 발생하지 않는다.
        }
    }

    private static long readDuration(Context context, String uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, Uri.parse(uri));
            String millis = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return millis == null ? 0 : Math.round(Long.parseLong(millis) / 1000.0);
        } catch (RuntimeException error) {
            Log.w("MusicWidget", "곡 길이를 읽지 못했습니다.", error);
            return 0;
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
                // 이미 읽기가 끝났으므로 해제 실패는 무시한다.
            }
        }
    }

    @PluginMethod
    public void setTheme(PluginCall call) {
        MusicWidgetProvider.setTheme(
                getContext(),
                call.getString("panel", "#191919"),
                call.getString("accent", "#ff4058"),
                call.getString("text", "#ffffff"),
                call.getString("muted", "#a5a5ab"),
                call.getString("track", "#353535"));
        call.resolve();
    }

    @PluginMethod
    public void consumePendingAction(PluginCall call) {
        JSObject response = new JSObject();
        response.put("action", MusicWidgetProvider.consumePendingAction(getContext()));
        call.resolve(response);
    }

    @Override
    protected void handleOnDestroy() {
        executor.shutdownNow();
        MusicWidgetProvider.markStopped(getContext());
    }
}
