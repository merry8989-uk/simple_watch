package com.simplewatch.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class WatchWidgetProvider extends AppWidgetProvider {

    static final String ACTION_REFRESH = "com.simplewatch.widget.REFRESH";

    private static final int REQ_HOURLY = 2001;
    private static final int REQ_MINUTE = 2002;
    private static final int REQ_MIDNIGHT = 2003;

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action) || Intent.ACTION_USER_PRESENT.equals(action)) {
            refreshAll(context);
            schedule(context);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = buildViews(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
        schedule(context);
    }

    @Override
    public void onEnabled(Context context) {
        schedule(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(pending(context, ACTION_REFRESH, REQ_HOURLY));
            am.cancel(pending(context, ACTION_REFRESH, REQ_MINUTE));
            am.cancel(pending(context, ACTION_REFRESH, REQ_MIDNIGHT));
        }
    }

    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, WatchWidgetProvider.class));
        if (ids == null || ids.length == 0) {
            return;
        }
        RemoteViews views = buildViews(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
    }

    /**
     * Seconds on: Chronometer khud tick karta hai (koi service/alarm per second nahi).
     * Seconds off: HH:MM ek TextView me, minute ke alarm se update hota hai.
     */
    static RemoteViews buildViews(Context context) {
        Prefs p = Prefs.load(context);
        RemoteViews views = new RemoteViews(context.getPackageName(), p.layoutRes());

        views.setInt(R.id.widget_root, "setBackgroundResource", Prefs.bgRes(p.alphaStep));

        boolean hasLabel = p.label != null && p.label.trim().length() > 0;
        views.setViewVisibility(R.id.widget_label_row, hasLabel ? View.VISIBLE : View.GONE);
        if (hasLabel) {
            views.setTextViewText(R.id.widget_label, p.label.trim().toUpperCase(Locale.getDefault()));
        }

        int soft = p.softColor();
        views.setTextColor(R.id.widget_label, soft);
        views.setTextColor(R.id.widget_date, soft);
        views.setTextColor(R.id.time_chrono, p.textColor);
        views.setTextColor(R.id.time_hours, p.textColor);
        views.setTextColor(R.id.time_plain, p.textColor);
        views.setTextColor(R.id.time_ampm, p.textColor);

        views.setTextViewTextSize(R.id.time_chrono, TypedValue.COMPLEX_UNIT_SP, p.textSize);
        views.setTextViewTextSize(R.id.time_hours, TypedValue.COMPLEX_UNIT_SP, p.textSize);
        views.setTextViewTextSize(R.id.time_plain, TypedValue.COMPLEX_UNIT_SP, p.textSize);
        views.setTextViewTextSize(R.id.time_ampm, TypedValue.COMPLEX_UNIT_SP,
                Math.max(11f, p.textSize / 2.6f));

        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);
        int second = now.get(Calendar.SECOND);
        int millis = now.get(Calendar.MILLISECOND);
        long sinceMidnight = ((hour * 60L + minute) * 60L + second) * 1000L + millis;

        if (p.showSeconds) {
            views.setViewVisibility(R.id.time_plain, View.GONE);
            views.setViewVisibility(R.id.time_chrono, View.VISIBLE);
            if (p.h24) {
                views.setViewVisibility(R.id.time_hours, View.GONE);
                views.setViewVisibility(R.id.time_ampm, View.GONE);
                views.setChronometer(R.id.time_chrono,
                        SystemClock.elapsedRealtime() - sinceMidnight, "%s", true);
            } else {
                int h12 = hour % 12;
                if (h12 == 0) {
                    h12 = 12;
                }
                views.setViewVisibility(R.id.time_hours, View.VISIBLE);
                views.setViewVisibility(R.id.time_ampm, View.VISIBLE);
                views.setTextViewText(R.id.time_hours, h12 + ":");
                views.setTextViewText(R.id.time_ampm, hour < 12 ? "AM" : "PM");
                long sinceHour = (minute * 60L + second) * 1000L + millis;
                views.setChronometer(R.id.time_chrono,
                        SystemClock.elapsedRealtime() - sinceHour, "%s", true);
            }
        } else {
            views.setViewVisibility(R.id.time_chrono, View.GONE);
            views.setViewVisibility(R.id.time_hours, View.GONE);
            views.setViewVisibility(R.id.time_ampm, View.GONE);
            views.setViewVisibility(R.id.time_plain, View.VISIBLE);
            views.setTextViewText(R.id.time_plain, plainTime(p, hour, minute));
        }

        views.setViewVisibility(R.id.widget_date, p.showDate ? View.VISIBLE : View.GONE);
        if (p.showDate) {
            views.setTextViewText(R.id.widget_date,
                    new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date()));
        }

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, openPending);
        return views;
    }

    static String plainTime(Prefs p, int hour, int minute) {
        if (p.h24) {
            return String.format(Locale.ENGLISH, "%02d:%02d", hour, minute);
        }
        int h12 = hour % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        return String.format(Locale.ENGLISH, "%d:%02d %s", h12, minute, hour < 12 ? "AM" : "PM");
    }

    private static PendingIntent pending(Context context, String action, int requestCode) {
        Intent intent = new Intent(context, WatchWidgetProvider.class).setAction(action);
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Prefs p = Prefs.load(context);
        long hour = 60L * 60L * 1000L;

        // har ghante self-heal (12-hour mode me ghante ka text aur chrono base sahi rahe)
        am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + hour, hour,
                pending(context, ACTION_REFRESH, REQ_HOURLY));

        // aadhi raat: 24:00:00 -> 00:00:00
        Calendar midnight = Calendar.getInstance();
        midnight.add(Calendar.DAY_OF_YEAR, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 2);
        midnight.set(Calendar.MILLISECOND, 0);
        PendingIntent midnightPi = pending(context, ACTION_REFRESH, REQ_MIDNIGHT);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC, midnight.getTimeInMillis(), midnightPi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC, midnight.getTimeInMillis(), midnightPi);
        }

        // seconds off -> har minute ke boundary par update
        PendingIntent minutePi = pending(context, ACTION_REFRESH, REQ_MINUTE);
        if (p.showSeconds) {
            am.cancel(minutePi);
        } else {
            long nowMs = System.currentTimeMillis();
            long next = nowMs - (nowMs % 60000L) + 60000L + 500L;
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, minutePi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, minutePi);
            }
        }
    }
}
