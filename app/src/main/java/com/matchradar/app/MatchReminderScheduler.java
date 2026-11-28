package com.matchradar.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONObject;
import java.util.Map;

public final class MatchReminderScheduler {
    private static final String PREFS = "match_reminders";
    private MatchReminderScheduler() {}

    public static boolean schedule(Context context, String matchId, String title, String detail, long kickoffMillis) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null || (Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms())) return false;
        try {
            JSONObject item = new JSONObject();
            item.put("id", matchId); item.put("title", title); item.put("detail", detail); item.put("kickoff", kickoffMillis);
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(matchId, item.toString()).apply();
            scheduleOne(context, alarms, matchId, title, detail, kickoffMillis - 3L * 60L * 60L * 1000L, 1);
            scheduleOne(context, alarms, matchId, title, detail, kickoffMillis, 2);
            return true;
        } catch (Exception e) { return false; }
    }

    public static void restoreAll(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null || (Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms())) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            try {
                JSONObject item = new JSONObject(String.valueOf(entry.getValue()));
                scheduleOne(context, alarms, item.getString("id"), item.getString("title"), item.optString("detail", ""),
                        item.getLong("kickoff") - 3L * 60L * 60L * 1000L, 1);
                scheduleOne(context, alarms, item.getString("id"), item.getString("title"), item.optString("detail", ""),
                        item.getLong("kickoff"), 2);
            } catch (Exception ignored) { }
        }
    }

    public static void cancel(Context context, String matchId) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) {
            for (int type=1; type<=2; type++) {
                Intent intent = new Intent(context, MatchReminderReceiver.class);
                PendingIntent pi = PendingIntent.getBroadcast(context, matchId.hashCode()*10+type, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                alarms.cancel(pi); pi.cancel();
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(matchId).apply();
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