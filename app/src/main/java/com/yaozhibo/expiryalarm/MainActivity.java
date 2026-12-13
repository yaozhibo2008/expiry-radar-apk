package com.yaozhibo.expiryalarm;

import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.app.Activity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private ItemStore store;
    private ExpiryAdapter adapter;
    private ListView listView;
    private TextView emptyView;

    private static final String[] CATEGORIES = {"订阅服务", "手机卡套餐", "VPS/主机", "域名", "保险/年检", "其他"};
    private static final int REQ_EXACT_ALARM = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new ItemStore(this);
        NotificationHelper.createChannel(this);

        // 根布局
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("到期雷达");
        title.setTextSize(26);
        title.setTextColor(0xFF16203C);
        title.setPadding(0, dp(6), 0, dp(6));
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("点条目编辑 · 右下角 + 新增 · 每项独立闹钟到点自弹通知");
        hint.setTextSize(13);
        hint.setTextColor(0xFF6B7590);
        hint.setPadding(0, 0, 0, dp(14));
        root.addView(hint);

        listView = new ListView(this);
        adapter = new ExpiryAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            ExpiryItem item = adapter.getItem(position);
            showEditor(item);
        });
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            ExpiryItem item = adapter.getItem(position);
            confirmDelete(item);
            return true;
        });
        root.addView(listView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        emptyView = new TextView(this);
        emptyView.setText("还没有到期项\n点右下角 + 添加第一条");
        emptyView.setTextSize(16);
        emptyView.setTextColor(0xFF9AA3B8);
        emptyView.setGravity(android.view.Gravity.CENTER);
        root.addView(emptyView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        Button addBtn = new Button(this);
        addBtn.setText("+ 新增到期项");
        addBtn.setTextColor(0xFFFFFFFF);
        addBtn.setBackgroundColor(0xFF3B6EF5);
        addBtn.setOnClickListener(v -> showEditor(null));
        root.addView(addBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        requestExactAlarmPermission();
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Android 12+ 需要精确闹钟权限，否则闹钟可能被延迟。 */
    private void requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + getPackageName()));
                try {
                    startActivity(intent);
                } catch (Exception ignored) {
                }
            }
        }
        // 通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_EXACT_ALARM);
            }
        }
    }

    private void refresh() {
        List<ExpiryItem> items = store.loadAll();
        adapter.setItems(items);
        boolean empty = items.isEmpty();
        listView.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showEditor(ExpiryItem existing) {
        boolean isEdit = existing != null;
        ExpiryItem item = isEdit ? existing : new ExpiryItem();
        if (!isEdit) {
            item.id = System.currentTimeMillis();
            item.category = CATEGORIES[0];
            item.remindDays = 7;
            item.remindHour = 9;
            item.remindMinute = 0;
            item.alarmEnabled = true;
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, 30);
            item.expireDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
        }

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int p = dp(4);
        form.setPadding(p, p, p, p);

        EditText nameEdit = new EditText(this);
        nameEdit.setHint("名称，如 Gemini Plus");
        nameEdit.setText(item.name);
        form.addView(nameEdit);

        Spinner catSpinner = new Spinner(this);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, CATEGORIES);
        catSpinner.setAdapter(catAdapter);
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(item.category)) {
                catSpinner.setSelection(i);
                break;
            }
        }
        form.addView(catSpinner);

        final String[] dateHolder = {item.expireDate};
        Button dateBtn = new Button(this);
        dateBtn.setText("到期日：" + item.expireDate + "（点击选择）");
        dateBtn.setOnClickListener(v -> {
            String[] parts = dateHolder[0].split("-");
            int y = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]) - 1;
            int d = Integer.parseInt(parts[2]);
            new DatePickerDialog(this, (DatePicker view, int year, int month, int day) -> {
                dateHolder[0] = String.format(Locale.getDefault(), "%04d-%02d-%02d",
                        year, month + 1, day);
                dateBtn.setText("到期日：" + dateHolder[0] + "（点击选择）");
            }, y, m, d).show();
        });
        form.addView(dateBtn);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        EditText daysEdit = new EditText(this);
        daysEdit.setHint("提前天数");
        daysEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        daysEdit.setText(String.valueOf(item.remindDays));
        row1.addView(daysEdit, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        EditText hourEdit = new EditText(this);
        hourEdit.setHint("时(0-23)");
        hourEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        hourEdit.setText(String.valueOf(item.remindHour));
        row1.addView(hourEdit, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        EditText minuteEdit = new EditText(this);
        minuteEdit.setHint("分(0-59)");
        minuteEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        minuteEdit.setText(String.valueOf(item.remindMinute));
        row1.addView(minuteEdit, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        form.addView(row1);

        CheckBox alarmCheck = new CheckBox(this);
        alarmCheck.setText("为这一项单独设闹钟（到点弹通知）");
        alarmCheck.setChecked(item.alarmEnabled);
        form.addView(alarmCheck);

        EditText noteEdit = new EditText(this);
        noteEdit.setHint("备注（选填）");
        noteEdit.setText(item.note);
        form.addView(noteEdit);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isEdit ? "编辑到期项" : "新增到期项");
        builder.setView(form);
        builder.setPositiveButton("保存", null);
        builder.setNegativeButton("取消", null);
        if (isEdit) {
            builder.setNeutralButton("删除", (DialogInterface dialog, int which) -> confirmDelete(item));
        }
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = nameEdit.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        nameEdit.setError("请填写名称");
                        return;
                    }
                    item.name = name;
                    item.category = CATEGORIES[catSpinner.getSelectedItemPosition()];
                    item.expireDate = dateHolder[0];
                    try {
                        item.remindDays = Math.max(0, Integer.parseInt(daysEdit.getText().toString()));
                    } catch (Exception e) {
                        item.remindDays = 7;
                    }
                    try {
                        item.remindHour = Math.min(23, Math.max(0, Integer.parseInt(hourEdit.getText().toString())));
                    } catch (Exception e) {
                        item.remindHour = 9;
                    }
                    try {
                        item.remindMinute = Math.min(59, Math.max(0, Integer.parseInt(minuteEdit.getText().toString())));
                    } catch (Exception e) {
                        item.remindMinute = 0;
                    }
                    item.alarmEnabled = alarmCheck.isChecked();
                    item.note = noteEdit.getText().toString().trim();

                    store.upsert(item);
                    AlarmScheduler.schedule(this, item);
                    refresh();
                    dialog.dismiss();
                    Toast.makeText(this, "已保存" + (item.alarmEnabled ? "，闹钟已设" : ""), Toast.LENGTH_SHORT).show();
                }));
        dialog.show();
    }

    private void confirmDelete(ExpiryItem item) {
        new AlertDialog.Builder(this)
                .setTitle("删除")
                .setMessage("删除「" + item.name + "」？闹钟也会一起取消，不可恢复。")
                .setPositiveButton("删除", (d, w) -> {
                    store.remove(item.id);
                    AlarmScheduler.cancel(this, item.id);
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    /** 列表适配器：显示名称、分类、到期日、剩余天数、闹钟状态。 */
    private class ExpiryAdapter extends BaseAdapter {
        private List<ExpiryItem> items = new java.util.ArrayList<>();

        void setItems(List<ExpiryItem> items) {
            this.items = items;
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public ExpiryItem getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return items.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TextView tv = (TextView) convertView;
            if (tv == null) {
                tv = new TextView(MainActivity.this);
                tv.setTextSize(16);
                tv.setPadding(dp(16), dp(16), dp(16), dp(16));
            }
            ExpiryItem item = items.get(position);
            String daysText = countdownText(item);
            String alarm = item.alarmEnabled ? " 🔔" : "";
            tv.setText(item.name + "  " + daysText + alarm
                    + "\n" + item.category + " · " + item.expireDate
                    + (TextUtils.isEmpty(item.note) ? "" : " · " + item.note));
            tv.setTextColor(0xFF1F2740);
            return tv;
        }
    }

    private String countdownText(ExpiryItem item) {
        try {
            String[] parts = item.expireDate.split("-");
            Calendar target = Calendar.getInstance();
            target.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2]), 0, 0, 0);
            Calendar now = Calendar.getInstance();
            now.set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
            long days = (target.getTimeInMillis() - now.getTimeInMillis()) / (1000L * 60 * 60 * 24);
            if (days < 0) {
                return "已过期 " + Math.abs(days) + " 天";
            }
            if (days == 0) {
                return "今天到期";
            }
            return "剩 " + days + " 天";
        } catch (Exception e) {
            return "";
        }
    }
}
