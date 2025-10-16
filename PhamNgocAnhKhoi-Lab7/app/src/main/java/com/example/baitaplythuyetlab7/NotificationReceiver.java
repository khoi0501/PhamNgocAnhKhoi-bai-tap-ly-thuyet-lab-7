package com.example.baitaplythuyetlab7;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NotificationReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (DownloadService.ACTION_PAUSE.equals(action)) {
            DownloadService service = new DownloadService();
            service.pauseDownload();
        } else if (DownloadService.ACTION_RESUME.equals(action)) {
            DownloadService service = new DownloadService();
            service.resumeDownload();
        } else if (DownloadService.ACTION_CANCEL.equals(action)) {
            DownloadService service = new DownloadService();
            service.cancelDownload();
        }
    }
}
