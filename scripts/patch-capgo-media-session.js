const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..");
const pluginRoot = path.join(root, "node_modules", "@capgo", "capacitor-media-session");
const pluginPackagePath = path.join(pluginRoot, "package.json");

if (!fs.existsSync(pluginPackagePath)) {
    console.log("MediaSession dependency is not installed; skipping notification action patch.");
    process.exit(0);
}

const pluginVersion = require(pluginPackagePath).version;
if (pluginVersion !== "8.0.32") {
    throw new Error(`Review the MediaSession notification patch for version ${pluginVersion} before installing.`);
}

function patchFile(relativePath, replacements) {
    const filePath = path.join(pluginRoot, relativePath);
    let source = fs.readFileSync(filePath, "utf8");
    source = source
        .replaceAll('"Shuffle on"', '"셔플 켜짐"')
        .replaceAll('"Shuffle off"', '"셔플 꺼짐"')
        .replaceAll('"Repeat one on"', '"한 곡 반복 켜짐"')
        .replaceAll('"Repeat one off"', '"한 곡 반복 꺼짐"');

    for (const [before, after, label] of replacements) {
        if (source.includes(after)) continue;
        const first = source.indexOf(before);
        if (first < 0 || source.indexOf(before, first + before.length) >= 0) {
            throw new Error(`Unable to apply ${label} in ${relativePath}; dependency source changed.`);
        }
        source = source.slice(0, first) + after + source.slice(first + before.length);
    }

    fs.writeFileSync(filePath, source);
}

patchFile("android/src/main/java/com/capgo/mediasession/MediaSessionService.java", [
    [
        '    private static final String TAG = "MediaSessionService";\n',
        '    private static final String TAG = "MediaSessionService";\n' +
            '    private static final String ACTION_LMP_SHUFFLE = "com.capgo.mediasession.LMP_SHUFFLE";\n' +
            '    private static final String ACTION_LMP_REPEAT = "com.capgo.mediasession.LMP_REPEAT";\n',
        "notification action intents"
    ],
    [
        '    private final String[] possibleActions = {\n' +
            '        "previoustrack",\n' +
            '        "seekbackward",\n' +
            '        "play",\n' +
            '        "pause",\n' +
            '        "seekforward",\n' +
            '        "nexttrack",\n' +
            '        "seekto",\n' +
            '        "stop"\n' +
            '    };',
        '    private final String[] possibleActions = {\n' +
            '        "previoustrack",\n' +
            '        "play",\n' +
            '        "pause",\n' +
            '        "nexttrack",\n' +
            '        "shuffle",\n' +
            '        "repeat",\n' +
            '        "seekbackward",\n' +
            '        "seekforward",\n' +
            '        "seekto",\n' +
            '        "stop"\n' +
            '    };',
        "notification action order"
    ],
    [
        '    private float playbackSpeed = 1.0F;\n',
        '    private float playbackSpeed = 1.0F;\n' +
            '    private boolean shuffleEnabled = false;\n' +
            '    private boolean repeatEnabled = false;\n' +
            '    private boolean notificationControlsVisible = true;\n',
        "notification mode state"
    ],
    [
        '        playbackStateActions.put("previoustrack", PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS);',
        '        updateNotificationModeActions();\n\n' +
            '        playbackStateActions.put("previoustrack", PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS);',
        "initial notification mode actions"
    ],
    [
        '        if (mediaSession != null) {\n' +
            '            MediaButtonReceiver.handleIntent(mediaSession, intent);\n' +
            '        }\n' +
            '        return super.onStartCommand(intent, flags, startId);',
        '        if (intent != null && plugin != null) {\n' +
            '            String action = intent.getAction();\n' +
            '            if (ACTION_LMP_SHUFFLE.equals(action)) {\n' +
            '                plugin.actionCallback("shuffle");\n' +
            '                return super.onStartCommand(intent, flags, startId);\n' +
            '            }\n' +
            '            if (ACTION_LMP_REPEAT.equals(action)) {\n' +
            '                plugin.actionCallback("repeat");\n' +
            '                return super.onStartCommand(intent, flags, startId);\n' +
            '            }\n' +
            '        }\n' +
            '        if (mediaSession != null) {\n' +
            '            MediaButtonReceiver.handleIntent(mediaSession, intent);\n' +
            '        }\n' +
            '        return super.onStartCommand(intent, flags, startId);',
        "notification action dispatch"
    ],
    [
        '    public void setPlaybackState(int newPlaybackState) {',
        '    // LMP_NOTIFICATION_MODES\n' +
            '    public void setNotificationModes(boolean shuffleEnabled, boolean repeatEnabled, boolean controlsVisible) {\n' +
            '        this.shuffleEnabled = shuffleEnabled;\n' +
            '        this.repeatEnabled = repeatEnabled;\n' +
            '        this.notificationControlsVisible = controlsVisible;\n' +
            '        updateNotificationModeActions();\n' +
            '        updatePossibleActions();\n' +
            '    }\n\n' +
            '    public void setPlaybackState(int newPlaybackState) {',
        "notification mode setter"
    ],
    [
        '    public void updatePossibleActions() {',
        '    private void updateNotificationModeActions() {\n' +
            '        int shuffleIcon = shuffleEnabled ? R.drawable.ic_lmp_shuffle_on : R.drawable.ic_lmp_shuffle;\n' +
            '        int repeatIcon = repeatEnabled ? R.drawable.ic_lmp_repeat_one : R.drawable.ic_lmp_repeat;\n' +
            '        String shuffleTitle = shuffleEnabled ? "셔플 켜짐" : "셔플 꺼짐";\n' +
            '        String repeatTitle = repeatEnabled ? "한 곡 반복 켜짐" : "한 곡 반복 꺼짐";\n' +
            '        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;\n' +
            '        PendingIntent shuffleIntent = PendingIntent.getService(\n' +
            '            this, 71, new Intent(this, MediaSessionService.class).setAction(ACTION_LMP_SHUFFLE), flags\n' +
            '        );\n' +
            '        PendingIntent repeatIntent = PendingIntent.getService(\n' +
            '            this, 72, new Intent(this, MediaSessionService.class).setAction(ACTION_LMP_REPEAT), flags\n' +
            '        );\n' +
            '        notificationActions.put("shuffle", new NotificationCompat.Action(shuffleIcon, shuffleTitle, shuffleIntent));\n' +
            '        notificationActions.put("repeat", new NotificationCompat.Action(repeatIcon, repeatTitle, repeatIntent));\n' +
            '    }\n\n' +
            '    public void updatePossibleActions() {',
        "notification mode action builder"
    ],
    [
        '                if (plugin != null && plugin.hasActionHandler(actionName)) {\n',
        '                if (plugin != null && plugin.hasActionHandler(actionName)) {\n' +
            '                    if (!notificationControlsVisible && ("shuffle".equals(actionName) || "repeat".equals(actionName))) {\n' +
            '                        continue;\n' +
            '                    }\n',
        "repeat tab action visibility"
    ],
    [
        '            if (playbackStateBuilder != null) {\n' +
            '                playbackStateBuilder.setActions(activePlaybackStateActions);\n' +
            '            }',
        '            if (playbackStateBuilder != null) {\n' +
            '                playbackStateBuilder = new PlaybackStateCompat.Builder().setActions(activePlaybackStateActions);\n' +
            '                if (notificationControlsVisible && plugin != null && plugin.hasActionHandler("shuffle")) {\n' +
            '                    playbackStateBuilder.addCustomAction(new PlaybackStateCompat.CustomAction.Builder(\n' +
            '                        "shuffle", shuffleEnabled ? "셔플 켜짐" : "셔플 꺼짐",\n' +
            '                        shuffleEnabled ? R.drawable.ic_lmp_shuffle_on : R.drawable.ic_lmp_shuffle\n' +
            '                    ).build());\n' +
            '                }\n' +
            '                if (notificationControlsVisible && plugin != null && plugin.hasActionHandler("repeat")) {\n' +
            '                    playbackStateBuilder.addCustomAction(new PlaybackStateCompat.CustomAction.Builder(\n' +
            '                        "repeat", repeatEnabled ? "한 곡 반복 켜짐" : "한 곡 반복 꺼짐",\n' +
            '                        repeatEnabled ? R.drawable.ic_lmp_repeat_one : R.drawable.ic_lmp_repeat\n' +
            '                    ).build());\n' +
            '                }\n' +
            '            }',
        "Android media custom actions"
    ]
]);

patchFile("android/src/main/java/com/capgo/mediasession/MediaSessionPlugin.java", [
    [
        '    private double playbackRate = 1.0;\n',
        '    private double playbackRate = 1.0;\n' +
            '    private boolean shuffleEnabled = false;\n' +
            '    private boolean repeatEnabled = false;\n' +
            '    private boolean notificationControlsVisible = true;\n',
        "plugin notification mode state"
    ],
    [
        '            service.connectAndInitialize(MediaSessionPlugin.this, launchIntent);\n',
        '            service.connectAndInitialize(MediaSessionPlugin.this, launchIntent);\n' +
            '            updateServiceNotificationModes();\n',
        "initial service notification modes"
    ],
    [
        '    private void updateServicePlaybackState() {',
        '    private void updateServiceNotificationModes() {\n' +
            '        if (service != null) {\n' +
            '            service.setNotificationModes(shuffleEnabled, repeatEnabled, notificationControlsVisible);\n' +
            '        }\n' +
            '    }\n\n' +
            '    private void updateServicePlaybackState() {',
        "service notification mode sync"
    ],
    [
        '    @PluginMethod(returnType = PluginMethod.RETURN_CALLBACK)\n' +
            '    public void setActionHandler(PluginCall call) {',
        '    @PluginMethod\n' +
            '    public void setNotificationModes(PluginCall call) {\n' +
            '        shuffleEnabled = Boolean.TRUE.equals(call.getBoolean("shuffleEnabled"));\n' +
            '        repeatEnabled = Boolean.TRUE.equals(call.getBoolean("repeatEnabled"));\n' +
            '        notificationControlsVisible = !Boolean.FALSE.equals(call.getBoolean("controlsVisible"));\n' +
            '        updateServiceNotificationModes();\n' +
            '        call.resolve();\n' +
            '    }\n\n' +
            '    @PluginMethod(returnType = PluginMethod.RETURN_CALLBACK)\n' +
            '    public void setActionHandler(PluginCall call) {',
        "native notification mode API"
    ]
]);

patchFile("android/src/main/java/com/capgo/mediasession/MediaSessionCallback.java", [
    [
        'import android.support.v4.media.session.MediaSessionCompat;\n',
        'import android.os.Bundle;\n' +
            'import android.support.v4.media.session.MediaSessionCompat;\n',
        "custom action callback import"
    ],
    [
        '    @Override\n' +
            '    public void onStop() {',
        '    @Override\n' +
            '    public void onCustomAction(String action, Bundle extras) {\n' +
            '        if ("shuffle".equals(action) || "repeat".equals(action)) {\n' +
            '            plugin.actionCallback(action);\n' +
            '            return;\n' +
            '        }\n' +
            '        super.onCustomAction(action, extras);\n' +
            '    }\n\n' +
            '    @Override\n' +
            '    public void onStop() {',
        "media session custom action callback"
    ]
]);

const drawableDirectory = path.join(pluginRoot, "android", "src", "main", "res", "drawable");
const drawables = {
    "ic_lmp_shuffle.xml": '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:pathData="M10.59,9.17 5.41,4 4,5.41 9.17,10.59zM14.5,4l2.04,2.04L4,18.59 5.41,20 18,7.41 20.04,9.45V4zM20.04,14.55 18,16.59 15.41,14l-1.41,1.41L16.59,18l-2.04,2.04H20.04z"/></vector>',
    "ic_lmp_shuffle_on.xml": '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:pathData="M10.59,9.17 5.41,4 4,5.41 9.17,10.59zM14.5,4l2.04,2.04L4,18.59 5.41,20 18,7.41 20.04,9.45V4zM20.04,14.55 18,16.59 15.41,14l-1.41,1.41L16.59,18l-2.04,2.04H20.04zM18,10a2,2 0,1 0,0 4 2,2 0,0 0,0 -4z"/></vector>',
    "ic_lmp_repeat.xml": '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:pathData="M7,7h11v3l4,-4 -4,-4v3H5v6h2zM17,17H6v-3l-4,4 4,4v-3h13v-6h-2z"/></vector>',
    "ic_lmp_repeat_one.xml": '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:pathData="M7,7h11v3l4,-4 -4,-4v3H5v6h2zM17,17H6v-3l-4,4 4,4v-3h13v-6h-2zM12,8v8h-1.5v-5.1l-1.4,0.9v-1.5L12,8z"/></vector>'
};

for (const [name, content] of Object.entries(drawables)) {
    const filePath = path.join(drawableDirectory, name);
    if (!fs.existsSync(filePath)) fs.writeFileSync(filePath, content + "\n");
}

console.log("Patched Capgo MediaSession with shuffle/repeat notification actions.");
