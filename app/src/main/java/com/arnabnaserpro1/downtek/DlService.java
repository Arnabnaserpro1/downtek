package com.arnabnaserpro1.downtek;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.os.Environment;
import android.os.IBinder;

import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import kotlin.Unit;

/** بينزّل في الخلفية ويفضل شغال لو خرج من الأبلكيشن. */
public class DlService extends Service {

    public static final String EXTRA_URL = "url";
    public static final String EXTRA_FORMAT = "format";
    public static final String EXTRA_AUDIO = "audio";
    public static final String EXTRA_AUDIO_QUALITY = "audioq";

    public interface Listener {
        void onProgress(int percent, String text);

        void onDone(List<String> paths);

        void onError(String message);
    }

    public static volatile Listener listener = null;

    private static final String CHANNEL = "downtek";
    private static final int NOTIF_ID = 11;
    private Thread worker;
    private volatile long lastNotif = 0;

    public static File outDir() {
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DownTek");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        final String url = intent.getStringExtra(EXTRA_URL);
        final String format = intent.getStringExtra(EXTRA_FORMAT);
        final boolean audio = intent.getBooleanExtra(EXTRA_AUDIO, false);
        final String audioQ = intent.getStringExtra(EXTRA_AUDIO_QUALITY);

        createChannel();
        startForeground(NOTIF_ID, notification("بننزّل…", 0, true));

        worker = new Thread(() -> {
            try {
                if (!Engine.ready) Engine.init(DlService.this);
                if (!Engine.ready) {
                    fail("المحرك مش جاهز: " + Engine.error);
                    return;
                }
                File dir = outDir();
                if (!dir.exists() && !dir.mkdirs()) {
                    fail("مش قادر أعمل فولدر التنزيل");
                    return;
                }
                long started = System.currentTimeMillis();

                YoutubeDLRequest req = new YoutubeDLRequest(url);
                req.addOption("--no-mtime");
                req.addOption("--no-playlist");
                req.addOption("--no-warnings");
                req.addOption("-o", dir.getAbsolutePath() + "/%(title).80s.%(ext)s");
                if (audio) {
                    req.addOption("-x");
                    req.addOption("--audio-format", "m4a");
                    req.addOption("--audio-quality", audioQ == null ? "0" : audioQ);
                } else {
                    req.addOption("-f", format == null ? "bv*+ba/b" : format);
                    req.addOption("--merge-output-format", "mp4");
                }

                // تيك توك وتيك توك مش دايمًا بيرجعوا نفس الرد، فبنجرب تلات مرات قبل ما نستسلم.
                int attempt = 0;
                while (true) {
                    try {
                        YoutubeDL.getInstance().execute(req, "downtek", (progress, eta, line) -> {
                            int pct = Math.max(0, Math.min(100, Math.round(progress * 100)));
                            String txt = pct + "%";
                            if (eta != null && eta > 0) txt = txt + " · فاضل " + etaText(eta);
                            notifyProgress(pct, txt);
                            return Unit.INSTANCE;
                        });
                        break;
                    } catch (Throwable t) {
                        attempt++;
                        if (attempt >= 3) throw t;
                        notifyProgress(0, "بنعيد المحاولة (" + attempt + ")");
                        Thread.sleep(1500);
                    }
                }

                List<String> files = new ArrayList<>();
                File[] all = dir.listFiles();
                if (all != null) {
                    for (File f : all) {
                        if (f.isFile() && f.lastModified() >= started - 3000) files.add(f.getAbsolutePath());
                    }
                }
                MediaScannerConnection.scanFile(getApplicationContext(), files.toArray(new String[0]), null, null);

                if (listener != null) listener.onDone(files);
                notifyProgress(100, "خلصنا");
            } catch (Throwable t) {
                String msg = t.getMessage() == null ? t.toString() : t.getMessage();
                fail(msg);
            } finally {
                stopForeground(true);
                stopSelf();
            }
        }, "downtek-dl");
        worker.start();

        return START_NOT_STICKY;
    }

    private void fail(String msg) {
        if (listener != null) listener.onError(msg);
    }

    private void notifyProgress(int pct, String text) {
        if (listener != null) listener.onProgress(pct, text);
        long now = System.currentTimeMillis();
        if (now - lastNotif < 900 && pct < 100) return;
        lastNotif = now;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, notification(text, pct, false));
    }

    private static String etaText(long seconds) {
        if (seconds >= 60) return (seconds / 60) + " د " + (seconds % 60) + " ث";
        return seconds + " ث";
    }

    private Notification notification(String text, int pct, boolean indeterminate) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        b.setContentTitle("داون تك")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        if (indeterminate) {
            b.setProgress(0, 0, true);
        } else {
            b.setProgress(100, pct, false);
        }
        return b.build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL, "التنزيل", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }
}
