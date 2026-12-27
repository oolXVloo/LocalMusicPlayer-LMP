package com.semilocalmusicplayer.app;

import android.content.Context;
import android.os.PowerManager;
import android.webkit.WebView;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** YouTube 대기열의 백그라운드 재생 상태를 WebView와 전원 관리에 반영한다. */
@CapacitorPlugin(name = "BackgroundPlayback")
public class BackgroundPlaybackPlugin extends Plugin {
    private PowerManager.WakeLock wakeLock;

    @PluginMethod
    public void setState(PluginCall call) {
        boolean active = Boolean.TRUE.equals(call.getBoolean("active", false));
        boolean playing = Boolean.TRUE.equals(call.getBoolean("playing", false));
        getActivity().runOnUiThread(() -> {
            WebView webView = getBridge().getWebView();
            if (webView instanceof BackgroundWebView) {
                ((BackgroundWebView) webView).setKeepActive(active);
            }
            setWakeLock(active && playing);
            call.resolve();
        });
    }

    // 곡이 바뀌는 사이에 CPU가 잠들어 다음 곡을 불러오지 못하는 일을 막는다.
    private void setWakeLock(boolean enabled) {
        if (enabled) {
            if (wakeLock == null) {
                PowerManager manager = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
                wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LMP:YouTubeQueue");
                wakeLock.setReferenceCounted(false);
            }
            if (!wakeLock.isHeld()) wakeLock.acquire();
        } else if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    @Override
    protected void handleOnDestroy() {
        setWakeLock(false);
    }
}
