package com.yaozhibo.expiryalarm;

/** 一条到期记录。全部存本地，不联网。 */
public class ExpiryItem {
    public long id;              // 唯一 id（用时间戳）
    public String name;          // 名称，如 Gemini Plus
    public String category;      // 分类
    public String expireDate;    // 到期日 yyyy-MM-dd
    public int remindDays;       // 提前几天提醒
    public int remindHour;       // 提醒时刻（小时 0-23）
    public int remindMinute;     // 提醒时刻（分钟 0-59）
    public boolean alarmEnabled; // 是否为该项单独设了闹钟
    public String note;          // 备注

    public ExpiryItem() {
    }

    public ExpiryItem(long id, String name, String category, String expireDate,
                      int remindDays, int remindHour, int remindMinute,
                      boolean alarmEnabled, String note) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.expireDate = expireDate;
        this.remindDays = remindDays;
        this.remindHour = remindHour;
        this.remindMinute = remindMinute;
        this.alarmEnabled = alarmEnabled;
        this.note = note;
    }
}
