package com.semilocalmusicplayer.app;

import android.content.Context;
import android.util.AttributeSet;
import com.getcapacitor.CapacitorWebView;

/**
 * 화면이 꺼지거나 앱이 뒤로 가도 YouTube 대기열이 계속 재생되도록,
 * 재생 중에는 웹 페이지에 창이 보이는 상태로 알리는 WebView.
 */
public class BackgroundWebView extends CapacitorWebView {
    private boolean keepActive = false;
    private int windowVisibility = VISIBLE;

    public BackgroundWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setKeepActive(boolean enabled) {
        if (keepActive == enabled) return;
        keepActive = enabled;
        super.onWindowVisibilityChanged(enabled ? VISIBLE : windowVisibility);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        windowVisibility = visibility;
        super.onWindowVisibilityChanged(keepActive ? VISIBLE : visibility);
    }
}
