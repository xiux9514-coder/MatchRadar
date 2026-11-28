package com.matchradar.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class MatchReminderScheduler {
    private MatchReminderScheduler() {}

    public static boolean schedule(Context context, String matchId, String title, String detail, long kickoffMillis) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return false;
        if (Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms()) return false;
        scheduleOne(context, alarms, matchId, title, detail, kickoffMillis - 3L * 60L * 60L * 1000L, 1);
        scheduleOne(context, alarms, matchId, title, detail, kickoffMillis, 2);
        return true;
    }

    private static void scheduleOne(Context context, AlarmManager alarms, String matchId, String title,
                                    String detail, long triggerAt, int type) {
        if (triggerAt <= System.currentTimeMillis()) return;
        Intent intent = new Intent(context, MatchReminderReceiver.class);
        intent.putExtra("title", title);
        intent.putExtra("detail", type == 1 ? "还有 3 小时开赛 · " + detail : "比赛即将开始 · " + detail);
        intent.putExtra("notification_id", matchId.hashCode() * 10 + type);
        PendingIntent pending = PendingIntent.getBroadcast(context, matchId.hashCode() * 10 + type,
                intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 23) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
        else alarms.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pending);
    }
}