
package com.semilocalmusicplayer.app;

import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.content.Intent;
import com.getcapacitor.BridgeActivity;
import java.lang.ref.WeakReference;

public class MainActivity extends BridgeActivity {

    private static WeakReference<MainActivity> activeInstance = new WeakReference<>(null);
    private boolean pipPlaybackEnabled = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(FolderPickerPlugin.class);
        registerPlugin(PictureInPicturePlugin.class);
        registerPlugin(MusicWidgetPlugin.class);
        registerPlugin(AppSettingsPlugin.class);
        registerPlugin(DockDisplayPlugin.class);
        registerPlugin(BackgroundPlaybackPlugin.class);
        registerPlugin(YoutubeQueueStoragePlugin.class);
        MusicWidgetProvider.savePendingAction(this, getIntent());
        super.onCreate(savedInstanceState);
        activeInstance = new WeakReference<>(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (MusicWidgetProvider.savePendingAction(this, intent)) {
            dispatchWidgetAction();
        }
    }

    static boolean dispatchWidgetAction(android.content.Context context, Intent intent) {
        if (!MusicWidgetProvider.savePendingAction(context, intent)) return false;
        MainActivity activity = activeInstance.get();
        if (activity == null) return false;
        activity.dispatchWidgetAction();
        return true;
    }

    @Override
    public void onDestroy() {
        if (activeInstance.get() == this) activeInstance = new WeakReference<>(null);
        super.onDestroy();
    }

    public void setPipPlaybackEnabled(boolean enabled) {
        pipPlaybackEnabled = enabled;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setPictureInPictureParams(createPipParams());
        }
    }

    public boolean isPipPlaybackEnabled() {
        return pipPlaybackEnabled;
    }

    public boolean enterVideoPictureInPicture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !pipPlaybackEnabled) return false;
        return enterPictureInPictureMode(createPipParams());
    }

    private PictureInPictureParams createPipParams() {
        PictureInPictureParams.Builder builder = new PictureInPictureParams.Builder()
                // A square PiP viewport keeps the embedded player above YouTube's minimum size.
                .setAspectRatio(new Rational(1, 1));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(false);
        }
        return builder.build();
    }

    @Override
    public void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && pipPlaybackEnabled) {
            dispatchPipModeChanged(true);
            if (!enterVideoPictureInPicture()) {
                dispatchPipModeChanged(false);
            }
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode,
                                              Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        dispatchPipModeChanged(isInPictureInPictureMode);
    }

    private void dispatchPipModeChanged(boolean active) {
        if (getBridge() == null || getBridge().getWebView() == null) return;
        String script = "window.dispatchEvent(new CustomEvent('nativepipchange',{detail:{active:"
                + active + "}}));";
        getBridge().getWebView().post(() -> getBridge().getWebView()
                .evaluateJavascript(script, null));
    }

    private void dispatchWidgetAction() {
        if (getBridge() == null || getBridge().getWebView() == null) return;
        getBridge().getWebView().post(() -> getBridge().getWebView()
                .evaluateJavascript("window.dispatchEvent(new Event('musicwidgetaction'));", null));
    }
}
