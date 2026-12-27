package com.semilocalmusicplayer.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * YouTube 대기열을 기기에 저장한다.
 * WebView의 localStorage는 디스크에 늦게 기록되어 앱이 바로 종료되면 사라질 수 있으므로,
 * commit()으로 기록이 끝난 것을 확인한다.
 */
@CapacitorPlugin(name = "YoutubeQueueStorage")
public class YoutubeQueueStoragePlugin extends Plugin {
    private static final String PREFS = "youtube_queue";
    private static final String KEY_QUEUE = "queue";

    private SharedPreferences prefs() {
        return getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @PluginMethod
    public void load(PluginCall call) {
        JSObject result = new JSObject();
        String queue = prefs().getString(KEY_QUEUE, null);
        if (queue != null) result.put("queue", queue); // 저장한 적이 없으면 비워 둔다.
        call.resolve(result);
    }

    @PluginMethod
    public void save(PluginCall call) {
        String queue = call.getString("queue");
        if (queue == null) {
            call.reject("저장할 대기열이 없습니다.");
            return;
        }
        if (prefs().edit().putString(KEY_QUEUE, queue).commit()) call.resolve();
        else call.reject("대기열을 저장하지 못했습니다.");
    }
}
