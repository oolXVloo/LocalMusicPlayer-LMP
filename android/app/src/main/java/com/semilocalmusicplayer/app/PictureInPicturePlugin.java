package com.semilocalmusicplayer.app;

import android.os.Build;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "PictureInPicture")
public class PictureInPicturePlugin extends Plugin {

    @PluginMethod
    public void setEnabled(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            JSObject response = new JSObject();
            response.put("supported", false);
            call.resolve(response);
            return;
        }

        if (!(getActivity() instanceof MainActivity)) {
            call.reject("Picture-in-picture를 사용할 수 없습니다.");
            return;
        }

        boolean enabled = call.getBoolean("enabled", false);
        ((MainActivity) getActivity()).setPipPlaybackEnabled(enabled);
        JSObject response = new JSObject();
        response.put("supported", true);
        call.resolve(response);
    }

    @PluginMethod
    public void enter(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            call.reject("PiP 재생은 Android 8.0 이상에서 사용할 수 있습니다.");
            return;
        }
        if (!(getActivity() instanceof MainActivity)) {
            call.reject("Picture-in-picture를 사용할 수 없습니다.");
            return;
        }

        try {
            boolean entered = ((MainActivity) getActivity()).enterVideoPictureInPicture();
            if (!entered) {
                call.reject("영상이 재생 중일 때 PiP를 시작할 수 있습니다.");
                return;
            }
            call.resolve();
        } catch (IllegalStateException error) {
            call.reject("이 기기에서 PiP를 시작하지 못했습니다.", error);
        }
    }

    @PluginMethod
    public void getState(PluginCall call) {
        JSObject response = new JSObject();
        boolean supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
        response.put("supported", supported);
        response.put("isInPictureInPictureMode", supported && getActivity() != null
                && getActivity().isInPictureInPictureMode());
        call.resolve(response);
    }
}
