package com.ziad.raje3;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/* v18/v23: one reminder a day. The time and the on/off switch live in the
   app's own preferences, so he can change them from «إضافة» and they survive
   a restart. The alarm is set with setAndAllowWhileIdle, which needs no
   special permission and still fires with the app closed or the phone idle. */
public class Notifier {
    public static final String ACTION_DAILY = "com.ziad.raje3.DAILY";
    /* v24: the old channel was created at default importance, and Android never
       lets an app raise an existing channel's importance - so the reminder now
       uses a fresh channel at HIGH (heads-up) and the old one is deleted. */
    public static final String CHANNEL = "daily_v2";
    public static final String CHANNEL_OLD = "daily";
    public static final int REQ_ALARM = 100;
    public static final int REQ_OPEN = 200;
    public static final int NOTE_ID = 1001;

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("raje3", Context.MODE_PRIVATE);
    }

    /* v27: no settings any more - the reminder is always on, always 08:00. */
    public static final int HOUR = 8;
    public static final int MINUTE = 0;

    public static boolean enabled(Context c) {
        return true;
    }

    public static int hour(Context c) {
        return HOUR;
    }

    public static int minute(Context c) {
        return MINUTE;
    }

    /* today's plan day, worked out from the plan file and his ticks */
    static int planLeftToday(Context c) {
        try {
            SharedPreferences p = sp(c);
            int[] t = Plan.today(p.getString("sched", ""), p.getString("planDone", ""), todayStr());
            if (t == null || t[1] < 0) return 0;
            return t[1];
        } catch (Throwable x) {
            return 0;
        }
    }

    public static boolean permissionOk(Context c) {
        if (Build.VERSION.SDK_INT < 33) return true;
        try {
            return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static int piFlags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) f |= PendingIntent.FLAG_IMMUTABLE;
        return f;
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        try {
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "تذكير المراجعة", NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("تذكير يومي بمراجعاتك وخطة النهاردة");
                ch.enableVibration(true);
                ch.setVibrationPattern(new long[]{0, 220, 140, 220});
                ch.enableLights(true);
                ch.setLightColor(0xFFE4C489);
                ch.setShowBadge(true);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                nm.createNotificationChannel(ch);
            }
            /* the v22 channel was created low; it would keep the reminder silent */
            if (nm.getNotificationChannel(CHANNEL_OLD) != null) {
                nm.deleteNotificationChannel(CHANNEL_OLD);
            }
        } catch (Throwable ignored) {
        }
    }

    static PendingIntent alarmPi(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_DAILY);
        return PendingIntent.getBroadcast(c, REQ_ALARM, i, piFlags());
    }

    public static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(alarmPi(c));
        } catch (Throwable ignored) {
        }
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTE_ID);
        } catch (Throwable ignored) {
        }
    }

    public static void schedule(Context c) {
        try {
            if (!enabled(c)) {
                cancel(c);
                return;
            }
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent pi = alarmPi(c);
            long when = AlarmTime.next(hour(c), minute(c), System.currentTimeMillis());
            if (Build.VERSION.SDK_INT >= 23) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, when, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String todayStr() {
        Calendar c = Calendar.getInstance();
        int y = c.get(Calendar.YEAR);
        int m = c.get(Calendar.MONTH) + 1;
        int d = c.get(Calendar.DAY_OF_MONTH);
        return y + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d;
    }

    /* reviews whose next date is today or already past, read straight from the
       lessons the page saves, so the number is right even if the app was never
       opened today */
    public static int dueCount(Context c) {
        try {
            String raw = sp(c).getString("data", "");
            if (raw == null || raw.length() == 0) return 0;
            JSONObject o = new JSONObject(raw);
            JSONArray arr = o.optJSONArray("lessons");
            if (arr == null) return 0;
            String t = todayStr();
            int n = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject l = arr.optJSONObject(i);
                if (l == null) continue;
                String next = l.optString("next", "");
                if (next.length() == 10 && next.compareTo(t) <= 0) n++;
            }
            return n;
        } catch (Exception e) {
            return 0;
        }
    }

    public static void notifyIfDue(Context c) {
        if (!enabled(c)) return;
        if (!permissionOk(c)) return;
        String text = NotifyText.body(dueCount(c), planLeftToday(c));
        if (text.length() == 0) return;
        post(c, text);
    }

    static boolean post(Context c, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) return false;
        } catch (Throwable ignored) {
        }
        ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("go", "today");
        PendingIntent pi = PendingIntent.getActivity(c, REQ_OPEN, open, piFlags());
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(c, CHANNEL);
        else b = new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(NotifyText.title())
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setWhen(System.currentTimeMillis())
                .setCategory(Notification.CATEGORY_REMINDER)
                .setPriority(Notification.PRIORITY_HIGH)          /* heads-up below Android 8 */
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setTicker(text);
        if (Build.VERSION.SDK_INT < 26) {
            b.setDefaults(Notification.DEFAULT_VIBRATE | Notification.DEFAULT_LIGHTS);
            b.setVibrate(new long[]{0, 220, 140, 220});
        }
        try {
            b.setLargeIcon(BitmapFactory.decodeResource(c.getResources(), R.mipmap.ic_launcher));
        } catch (Exception e) {
            // ignore: notification still shows without a large icon
        }
        try {
            nm.notify(NOTE_ID, b.build());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
