package com.ziad.raje3;

/* v23: the words of the daily reminder. Kept free of Android imports so the
   wording can be tested on its own, outside the phone. */
public class NotifyText {

    public static String ar(int v) {
        String s = String.valueOf(v);
        char[] out = new char[s.length()];
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            out[i] = (ch >= '0' && ch <= '9') ? (char) ('\u0660' + (ch - '0')) : ch;
        }
        return new String(out);
    }

    /* 1 -> مراجعة واحدة, 2 -> مراجعتين, 3..10 -> دروس/مراجعات, 11+ -> singular */
    static String reviews(int n) {
        if (n == 1) return "مراجعة واحدة";
        if (n == 2) return "مراجعتين";
        if (n <= 10) return ar(n) + " مراجعات";
        return ar(n) + " مراجعة";
    }

    static String plan(int n) {
        if (n == 1) return "درس واحد";
        if (n == 2) return "درسين";
        if (n <= 10) return ar(n) + " دروس";
        return ar(n) + " درس";
    }

    /* Empty string means: nothing to remind him about today, stay quiet. */
    public static String body(int dueReviews, int planLeft) {
        boolean r = dueReviews > 0, p = planLeft > 0;
        if (r && p) return "عندك " + reviews(dueReviews) + " و" + plan(planLeft) + " في خطة النهاردة";
        if (r) return "عندك " + reviews(dueReviews) + " النهاردة";
        if (p) return "خطة النهاردة فيها " + plan(planLeft) + " لسه";
        return "";
    }

    public static String title() {
        return "راجع";
    }
}
