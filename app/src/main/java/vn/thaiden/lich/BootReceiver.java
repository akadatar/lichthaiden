package vn.thaiden.lich;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Sau khi khởi động máy hoặc cập nhật ứng dụng: đặt lại lịch nhắc và làm mới widget. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Reminders.process(context);
        LichWidget.refreshAll(context);
    }
}
