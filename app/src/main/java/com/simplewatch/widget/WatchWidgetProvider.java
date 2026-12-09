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
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class WatchWidgetProvider extends AppWidgetProvider {

    static final String ACTION_REFRESH = "com.simplewatch.widget.REFRESH";
    private static final int REQ_REFRESH = 1001;

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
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
            am.cancel(refreshIntent(context));
            am.cancel(midnightIntent(context));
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
     * The seconds are ticked by the Chronometer view itself, so the widget needs
     * no service, no alarm every second and no wakelocks. We only re-base it once
     * an hour (self-heal) and at midnight (24:00:00 -> 00:00:00).
     */
    static RemoteViews buildViews(Context context) {
        Calendar now = Calendar.getInstance();
        long msSinceMidnight = ((now.get(Calendar.HOUR_OF_DAY) * 60L + now.get(Calendar.MINUTE)) * 60L
                + now.get(Calendar.SECOND)) * 1000L + now.get(Calendar.MILLISECOND);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_watch);
        views.setChronometer(R.id.widget_clock, SystemClock.elapsedRealtime() - msSinceMidnight, "%s", true);
        views.setTextViewText(R.id.widget_date,
                new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date()));

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, openPending);
        return views;
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent intent = new Intent(context, WatchWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, REQ_REFRESH, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent midnightIntent(Context context) {
        Intent intent = new Intent(context, WatchWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, REQ_REFRESH + 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        long hour = 60L * 60L * 1000L;
        am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + hour, hour,
                refreshIntent(context));

        Calendar midnight = Calendar.getInstance();
        midnight.add(Calendar.DAY_OF_YEAR, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 2);
        midnight.set(Calendar.MILLISECOND, 0);
        PendingIntent pi = midnightIntent(context);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC, midnight.getTimeInMillis(), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC, midnight.getTimeInMillis(), pi);
        }
    }
}
