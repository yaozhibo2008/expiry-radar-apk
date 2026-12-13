package com.yaozhibo.expiryalarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/** 为每条到期项单独注册一个精确闹钟。用系统闹钟，APK 进程被杀也能准时弹。 */
public class AlarmScheduler {

    public static void rescheduleAll(Context context) {
        List<ExpiryItem> items = new ItemStore(context).loadAll();
        for (ExpiryItem item : items) {
            schedule(context, item);
        }
    }

    /** 计算提醒时间点：到期日 - remindDays 天，当天 remindHour:remindMinute。 */
    public static Calendar reminderTime(ExpiryItem item) {
        String[] parts = item.expireDate.split("-");
        Calendar cal = Calendar.getInstance();
        try {
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]) - 1;
            int day = Integer.parseInt(parts[2]);
            cal.set(year, month, day, item.remindHour, item.remindMinute, 0);
            cal.add(Calendar.DAY_OF_MONTH, -item.remindDays);
        } catch (Exception ignored) {
        }
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal;
    }

    public static void schedule(Context context, ExpiryItem item) {
        cancel(context, item.id);
        if (!item.alarmEnabled) {
            return;
        }
        Calendar when = reminderTime(item);
        long triggerAt = when.getTimeInMillis();
        long now = System.currentTimeMillis();
        // 提醒时间已过（例如刚加了一条早已过期的），就不再注册过去的闹钟
        if (triggerAt <= now) {
            return;
        }

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("item_id", item.id);
        intent.putExtra("title", item.name);
        intent.putExtra("expire_date", item.expireDate);
        intent.putExtra("remind_days", item.remindDays);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(
                context, (int) item.id, intent, flags);

        // 精确闹钟：低电耗模式下也尽量准时；Android 12+ 需 SCHEDULE_EXACT_ALARM 权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    public static void cancel(Context context, long itemId) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Intent intent = new Intent(context, AlarmReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(
                context, (int) itemId, intent, flags);
        am.cancel(pi);
    }
}
