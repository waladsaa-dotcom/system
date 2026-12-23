package com.ziad.raje3;

import java.util.Calendar;

/* v27: when the next 08:00 is. Kept free of Android imports so the time can be
   checked on its own, outside the phone. */
public class AlarmTime {

    /* the next moment the clock reads hour:minute, today if it has not passed
       yet, otherwise tomorrow */
    public static long next(int hour, int minute, long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= now) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }

    public static String stamp(long ms) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ms);
        int y = cal.get(Calendar.YEAR), m = cal.get(Calendar.MONTH) + 1, d = cal.get(Calendar.DAY_OF_MONTH);
        int h = cal.get(Calendar.HOUR_OF_DAY), mi = cal.get(Calendar.MINUTE);
        return y + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d + " "
                + (h < 10 ? "0" : "") + h + ":" + (mi < 10 ? "0" : "") + mi;
    }
}
