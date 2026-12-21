package vn.thaiden.lich;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Widget màn hình chính, nền trong suốt: giờ to bên trái; bên phải mỗi dòng một thông tin
 * (thứ ngày tháng, âm lịch, lịch Thái Đen). Bấm vào widget mở phần sự kiện của ứng dụng.
 * Giờ do TextClock tự chạy, các dòng ngày được làm mới sau nửa đêm.
 */
public class LichWidget extends AppWidgetProvider {

    static final String ACTION_TICK = "vn.thaiden.lich.WIDGET_TICK";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            manager.updateAppWidget(id, build(context));
        }
        scheduleNext(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_TICK.equals(intent.getAction())) {
            refreshAll(context);
        }
    }

    @Override
    public void onEnabled(Context context) {
        scheduleNext(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) am.cancel(tickIntent(context));
    }

    /** Làm mới mọi widget đang có trên màn hình. */
    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, LichWidget.class));
        if (ids.length == 0) return;
        for (int id : ids) {
            manager.updateAppWidget(id, build(context));
        }
        scheduleNext(context);
    }

    private static PendingIntent tickIntent(Context c) {
        Intent i = new Intent(c, LichWidget.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(
                c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Hẹn làm mới ngay sau nửa đêm theo múi giờ đang chọn để các dòng ngày đổi sang ngày mới. */
    private static void scheduleNext(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        ZoneId z = Settings.zone(c);
        long t = LichCore.today(z).plusDays(1).atStartOfDay(z).toInstant().toEpochMilli() + 60_000L;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, tickIntent(c));
    }

    private static RemoteViews build(Context c) {
        ZoneId z = Settings.zone(c);
        LocalDate d = LichCore.today(z);
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_lich);

        // Ép cả hai chế độ về cùng một mẫu để theo đúng lựa chọn 12/24 giờ của ứng dụng.
        String pattern = Settings.clockPattern(c);
        rv.setCharSequence(R.id.w_clock, "setFormat24Hour", pattern);
        rv.setCharSequence(R.id.w_clock, "setFormat12Hour", pattern);
        rv.setString(R.id.w_clock, "setTimeZone", z.getId());

        rv.setTextViewText(R.id.w_date, LichCore.weekday(d) + ", " + LichCore.fmtShort(d));
        rv.setTextViewText(R.id.w_lunar, LichCore.lunarWidget(d));
        rv.setTextViewText(R.id.w_thai, "Thái Đen: " + LichCore.muName(d));

        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_EVENTS, true);
        // Mã yêu cầu 2, khác với thông báo (mã 3), vì hai bên mang extra khác nhau.
        PendingIntent pi = PendingIntent.getActivity(
                c, 2, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_root, pi);
        return rv;
    }
}
