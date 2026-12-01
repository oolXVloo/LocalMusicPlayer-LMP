package com.semilocalmusicplayer.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "MusicWidget")
public class MusicWidgetPlugin extends Plugin {

    @PluginMethod
    public void updateState(PluginCall call) {
        JSObject state = call.getData();
        MusicWidgetProvider.updateState(
                getContext(),
                state.optString("title", ""),
                Math.max(0, state.optDouble("duration", 0)),
                Math.max(0, state.optDouble("position", 0)),
                state.optBoolean("isPlaying", false));
        call.resolve();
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
}
