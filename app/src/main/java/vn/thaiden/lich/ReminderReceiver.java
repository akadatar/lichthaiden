package vn.thaiden.lich;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Nhận báo thức nội bộ, gửi thông báo đến hạn và đặt lần nhắc kế tiếp. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Reminders.process(context);
    }
}
