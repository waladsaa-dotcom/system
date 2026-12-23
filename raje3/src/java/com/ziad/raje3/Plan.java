package com.ziad.raje3;

import org.json.JSONArray;
import org.json.JSONObject;

/* v23: reads the two things the app already stores - the plan file and the
   lessons he ticked - so the widget and the reminder can say how far he is
   without the app being open. Read-only: it never writes the app's data. */
public class Plan {

    /* days since 1970-01-01 from a "yyyy-mm-dd" string, civil calendar */
    public static int dayNo(String iso) {
        try {
            String[] p = iso.split("-");
            int y = Integer.parseInt(p[0]);
            int m = Integer.parseInt(p[1]);
            int d = Integer.parseInt(p[2]);
            int a = (14 - m) / 12;
            int yy = y + 4800 - a;
            int mm = m + 12 * a - 3;
            return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045 - 2440588;
        } catch (Throwable t) {
            return Integer.MIN_VALUE;
        }
    }

    static JSONObject obj(String raw) {
        if (raw == null || raw.length() < 2) return new JSONObject();
        try {
            return new JSONObject(raw);
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    static JSONObject done(String planDone) {
        return obj(planDone);
    }

    /* how many lessons of this day are ticked, and how many it has */
    static int[] dayCounts(JSONObject day, JSONObject done) {
        JSONArray ls = day.optJSONArray("lessons");
        if (ls == null) return new int[]{0, 0};
        String sub = day.optString("subject", "");
        int total = ls.length(), n = 0;
        for (int i = 0; i < total; i++) {
            String key = sub + "|" + ls.optString(i, "");
            if (done.optInt(key, 0) != 0) n++;
        }
        return new int[]{n, total};
    }

    /* fully finished plan days, the same count the الجدول tab shows */
    public static int doneDays(String sched, String planDone) {
        try {
            JSONObject o = obj(sched);
            JSONArray days = o.optJSONArray("days");
            if (days == null) return 0;
            JSONObject d = done(planDone);
            int n = 0;
            for (int i = 0; i < days.length(); i++) {
                JSONObject day = days.optJSONObject(i);
                if (day == null) continue;
                int[] c = dayCounts(day, d);
                if (c[1] > 0 && c[0] == c[1]) n++;
            }
            return n;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static int totalDays(String sched) {
        try {
            JSONArray days = obj(sched).optJSONArray("days");
            return days == null ? 0 : days.length();
        } catch (Throwable t) {
            return 0;
        }
    }

    /* today's plan day and how many of its lessons are still unticked.
       Returns null when today is outside the plan. */
    public static int[] today(String sched, String planDone, String todayIso) {
        try {
            JSONObject o = obj(sched);
            JSONArray days = o.optJSONArray("days");
            String start = o.optString("start", "");
            if (days == null || start.length() != 10 || todayIso == null || todayIso.length() != 10) return null;
            int n = dayNo(todayIso) - dayNo(start) + 1;
            if (n < 1 || n > days.length()) return null;
            JSONObject d = done(planDone);
            for (int i = 0; i < days.length(); i++) {
                JSONObject day = days.optJSONObject(i);
                if (day == null) continue;
                if (day.optInt("day", -1) != n) continue;
                int[] c = dayCounts(day, d);
                return new int[]{n, c[1] - c[0], c[1]};
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }
}
