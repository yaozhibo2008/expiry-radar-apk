package com.yaozhibo.expiryalarm;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 用 SharedPreferences + JSON 存到期项，无需数据库、无需联网。 */
public class ItemStore {
    private static final String PREF = "expiry_alarm_data";
    private static final String KEY_ITEMS = "items_json";

    private final SharedPreferences prefs;

    public ItemStore(Context context) {
        prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public List<ExpiryItem> loadAll() {
        List<ExpiryItem> result = new ArrayList<>();
        String json = prefs.getString(KEY_ITEMS, "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ExpiryItem item = new ExpiryItem();
                item.id = o.optLong("id");
                item.name = o.optString("name", "");
                item.category = o.optString("category", "其他");
                item.expireDate = o.optString("expireDate", "");
                item.remindDays = o.optInt("remindDays", 7);
                item.remindHour = o.optInt("remindHour", 9);
                item.remindMinute = o.optInt("remindMinute", 0);
                item.alarmEnabled = o.optBoolean("alarmEnabled", true);
                item.note = o.optString("note", "");
                result.add(item);
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public void saveAll(List<ExpiryItem> items) {
        JSONArray arr = new JSONArray();
        for (ExpiryItem item : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", item.id);
                o.put("name", item.name);
                o.put("category", item.category);
                o.put("expireDate", item.expireDate);
                o.put("remindDays", item.remindDays);
                o.put("remindHour", item.remindHour);
                o.put("remindMinute", item.remindMinute);
                o.put("alarmEnabled", item.alarmEnabled);
                o.put("note", item.note);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }

    public ExpiryItem findById(long id) {
        for (ExpiryItem item : loadAll()) {
            if (item.id == id) {
                return item;
            }
        }
        return null;
    }

    public void upsert(ExpiryItem item) {
        List<ExpiryItem> items = loadAll();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == item.id) {
                items.set(i, item);
                saveAll(items);
                return;
            }
        }
        items.add(item);
        saveAll(items);
    }

    public void remove(long id) {
        List<ExpiryItem> items = loadAll();
        List<ExpiryItem> next = new ArrayList<>();
        for (ExpiryItem item : items) {
            if (item.id != id) {
                next.add(item);
            }
        }
        saveAll(next);
    }
}
