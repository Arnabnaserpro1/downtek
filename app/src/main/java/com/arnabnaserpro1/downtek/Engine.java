package com.arnabnaserpro1.downtek;

import android.content.Context;

import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;

/** بندير المحرك (yt-dlp + بايثون + ffmpeg) مرة واحدة عند أول تشغيل. */
public final class Engine {

    public static volatile boolean ready = false;
    public static volatile String error = null;
    public static volatile String version = "";

    private Engine() {
    }

    public static synchronized void init(Context context) {
        if (ready) return;
        Context app = context.getApplicationContext();
        try {
            YoutubeDL.getInstance().init(app);
            try {
                FFmpeg.getInstance().init(app);
            } catch (Throwable ignored) {
                // ffmpeg اختياري، بس من غيره مفيش دمج صوت وفيديو ولا سحب صوت
            }
            try {
                version = YoutubeDL.getInstance().versionName(app);
            } catch (Throwable ignored) {
                version = "";
            }
            ready = true;
            error = null;
        } catch (Throwable t) {
            error = t.getMessage() == null ? t.toString() : t.getMessage();
        }
    }
}
