package com.yaozhibo.expiryalarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 闹钟到点由系统唤醒，这里负责弹通知。不需要 APK 常驻后台。 */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        String expireDate = intent.getStringExtra("expire_date");
        int remindDays = intent.getIntExtra("remind_days", 7);
        if (title == null) {
            title = "到期提醒";
        }

        String body;
        if (remindDays == 0) {
            body = "「" + title + "」今天到期 (" + expireDate + ")";
        } else {
            body = "「" + title + "」还有 " + remindDays + " 天到期 (" + expireDate + ")";
        }

        NotificationHelper.show(context, "到期雷达", body);
    }
}
