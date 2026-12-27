package com.semilocalmusicplayer.app;

/** 재생 바와 다음 곡 목록을 보여 주는 크기 조절 가능한 4x4 위젯. */
public class MusicQueueWidgetProvider extends MusicWidgetProvider {
    @Override
    protected int layoutId() {
        return R.layout.music_widget_queue;
    }
}
