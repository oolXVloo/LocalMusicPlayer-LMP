package com.semilocalmusicplayer.app;

/** CD 모양과 곡 이름, 재생 버튼을 보여 주는 2x2 위젯. */
public class MusicCdWidgetProvider extends MusicWidgetProvider {
    @Override
    protected int layoutId() {
        return R.layout.music_widget_cd;
    }
}
