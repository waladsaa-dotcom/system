package com.ziad.raje3;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Notifier.notifyIfDue(c);
        Notifier.schedule(c);
    }
}
