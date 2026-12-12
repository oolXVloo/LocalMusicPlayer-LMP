package com.semilocalmusicplayer.app;

import android.content.pm.ActivityInfo;
import android.view.View;
import android.view.Window;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "DockDisplay")
public class DockDisplayPlugin extends Plugin {
    private Integer previousOrientation;
    private Integer previousSystemUiVisibility;

    @PluginMethod
    public void setFullscreen(PluginCall call) {
        boolean enabled = Boolean.TRUE.equals(call.getBoolean("enabled", false));
        getActivity().runOnUiThread(() -> {
            if (getActivity().isFinishing()) {
                call.reject("Activity is finishing");
                return;
            }

            Window window = getActivity().getWindow();
            View decor = window.getDecorView();
            if (enabled) {
                if (previousOrientation == null) {
                    previousOrientation = getActivity().getRequestedOrientation();
                    previousSystemUiVisibility = decor.getSystemUiVisibility();
                }
                getActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                decor.setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_FULLSCREEN);
            } else {
                if (previousOrientation != null) {
                    getActivity().setRequestedOrientation(previousOrientation);
                    previousOrientation = null;
                } else {
                    getActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                }
                if (previousSystemUiVisibility != null) {
                    decor.setSystemUiVisibility(previousSystemUiVisibility);
                    previousSystemUiVisibility = null;
                } else {
                    decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
                }
            }
            call.resolve();
        });
    }
}
