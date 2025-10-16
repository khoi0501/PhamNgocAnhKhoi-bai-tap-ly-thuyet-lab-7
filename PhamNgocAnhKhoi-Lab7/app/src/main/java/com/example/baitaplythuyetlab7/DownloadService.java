package com.example.baitaplythuyetlab7;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.widget.RemoteViews;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class DownloadService extends Service {

    public static final String CHANNEL_ID = "DownloadChannel";
    public static final String ACTION_PAUSE = "ACTION_PAUSE";
    public static final String ACTION_RESUME = "ACTION_RESUME";
    public static final String ACTION_CANCEL = "ACTION_CANCEL";

    private boolean isPaused = false;
    private boolean isCancelled = false;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String fileUrl = intent.getStringExtra("fileUrl");
        new Thread(() -> downloadFile(fileUrl)).start();
        return START_NOT_STICKY;
    }

    private void downloadFile(String fileUrl) {
        try {
            URL url = new URL(fileUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.connect();

            int fileLength = connection.getContentLength();
            InputStream input = new BufferedInputStream(url.openStream());
            FileOutputStream output = openFileOutput("downloaded_file", MODE_PRIVATE);

            byte[] data = new byte[1024];
            int count;
            int total = 0;

            while ((count = input.read(data)) != -1) {
                if (isCancelled) break;

                if (isPaused) {
                    synchronized (this) { wait(); }
                }

                total += count;
                output.write(data, 0, count);
                int progress = (int) ((total * 100L) / fileLength);
                updateNotification(progress);
            }

            output.flush();
            output.close();
            input.close();

            stopForeground(true);
            stopSelf();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateNotification(int progress) {
        RemoteViews remoteViews = new RemoteViews(getPackageName(), R.layout.notification_layout);
        remoteViews.setProgressBar(R.id.progressBar, 100, progress, false);
        remoteViews.setTextViewText(R.id.txtProgress, progress + "%");

        Intent pauseIntent = new Intent(this, NotificationReceiver.class);
        pauseIntent.setAction(ACTION_PAUSE);
        PendingIntent pausePending = PendingIntent.getBroadcast(this, 0, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent cancelIntent = new Intent(this, NotificationReceiver.class);
        cancelIntent.setAction(ACTION_CANCEL);
        PendingIntent cancelPending = PendingIntent.getBroadcast(this, 1, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        remoteViews.setOnClickPendingIntent(R.id.btnPause, pausePending);
        remoteViews.setOnClickPendingIntent(R.id.btnCancel, cancelPending);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setCustomContentView(remoteViews)
                .setOngoing(true)
                .build();

        startForeground(1, notification);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Download Service Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    public synchronized void pauseDownload() { isPaused = true; }

    public synchronized void resumeDownload() {
        isPaused = false;
        notifyAll();
    }

    public synchronized void cancelDownload() { isCancelled = true; }
}
