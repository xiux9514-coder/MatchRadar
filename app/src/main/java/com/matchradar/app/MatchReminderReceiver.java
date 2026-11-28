package com.matchradar.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MatchReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        String detail = intent.getStringExtra("detail");
        int id = intent.getIntExtra("notification_id", (int) System.currentTimeMillis());
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel("matches") == null) {
            manager.createNotificationChannel(new NotificationChannel("matches", "赛事提醒", NotificationManager.IMPORTANCE_HIGH));
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, "matches")
                : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title == null ? "赛事雷达" : title)
                .setContentText(detail == null ? "比赛时间提醒" : detail)
                .setStyle(new Notification.BigTextStyle().bigText(detail == null ? "比赛时间提醒" : detail))
                .setAutoCancel(true);
        manager.notify(id, builder.build());
    }
}