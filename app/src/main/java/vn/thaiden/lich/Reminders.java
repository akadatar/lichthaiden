package vn.thaiden.lich;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.time.LocalDate;

/**
 * Gửi thông báo đến hạn và đặt báo thức cho lần nhắc kế tiếp.
 * Việc quyết định nằm trong ReminderPlan; lớp này chỉ nói chuyện với hệ thống Android.
 */
public final class Reminders {
    private Reminders() {}

    private static final String CHANNEL = "su_kien";

    public static void process(Context c) {
        ReminderPlan plan = ReminderPlan.compute(
                EventStore.list(c), EventStore.notified(c), System.currentTimeMillis());

        for (ReminderPlan.Due d : plan.due) {
            // Chưa được cấp quyền thông báo thì không đánh dấu, để lần mở app sau còn gửi bù nếu chưa hết hạn.
            if (notifyEvent(c, d.ev, d.occ, d.before)) {
                EventStore.markNotified(c, d.key);
            }
        }
        EventStore.pruneNotified(c, LichCore.today());
        schedule(c, plan.next);
    }

    private static void schedule(Context c, long next) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        Intent i = new Intent(c, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (next == Long.MAX_VALUE) {
            am.cancel(pi);
        } else {
            // Báo thức không chính xác tuyệt đối, có thể trễ vài phút khi máy ở chế độ tiết kiệm pin.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        }
    }

    private static boolean notifyEvent(Context c, EventModel ev, LocalDate occ, boolean before) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return false;
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL, "Nhắc sự kiện", NotificationManager.IMPORTANCE_HIGH));

        String detail = LichCore.muName(occ) + " · " + LichCore.weekday(occ) + ", "
                + LichCore.fmt(occ) + " · " + LichCore.lunarShort(occ);
        // Mã yêu cầu 3 để không trùng với PendingIntent của widget (mã 2), vì hai bên mang extra khác nhau.
        PendingIntent open = PendingIntent.getActivity(
                c, 3, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle((before ? "Ngày mai: " : "Hôm nay: ") + ev.name)
                .setContentText(detail)
                .setStyle(new Notification.BigTextStyle().bigText(detail))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify((ev.id + occ + (before ? "b" : "d")).hashCode(), n);
        return true;
    }
}
