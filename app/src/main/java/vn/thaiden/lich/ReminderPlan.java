package vn.thaiden.lich;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Quyết định thông báo nào đến hạn và lần nhắc kế tiếp là lúc nào. Thuần Java, không phụ thuộc Android.
 *
 * Mỗi lần xảy ra của một sự kiện có hai lần nhắc lúc 08:00 giờ Việt Nam:
 * một ngày trước ("b") và đúng ngày ("d"). Lần nhắc trước hết hạn lúc 0 giờ ngày sự kiện,
 * lần nhắc đúng ngày hết hạn lúc 0 giờ ngày hôm sau. Nhắc đã hết hạn thì bỏ qua.
 */
public final class ReminderPlan {
    public static final int HOUR = 8;

    public static final class Due {
        public final EventModel ev;
        public final LocalDate occ;
        public final boolean before;
        public final String key;

        Due(EventModel ev, LocalDate occ, boolean before, String key) {
            this.ev = ev;
            this.occ = occ;
            this.before = before;
            this.key = key;
        }
    }

    /** Các thông báo cần gửi ngay. */
    public final List<Due> due = new ArrayList<>();
    /** Thời điểm (mili giây) của lần nhắc kế tiếp chưa đến hạn, hoặc Long.MAX_VALUE nếu không còn. */
    public long next = Long.MAX_VALUE;

    public static long triggerMillis(LocalDate occ, boolean before) {
        LocalDate d = before ? occ.minusDays(1) : occ;
        return d.atTime(HOUR, 0).atZone(LichCore.VN).toInstant().toEpochMilli();
    }

    public static long expiryMillis(LocalDate occ, boolean before) {
        LocalDate d = before ? occ : occ.plusDays(1);
        return d.atStartOfDay(LichCore.VN).toInstant().toEpochMilli();
    }

    public static String key(EventModel ev, LocalDate occ, boolean before) {
        return ev.id + "|" + occ + "|" + (before ? "b" : "d");
    }

    public static ReminderPlan compute(List<EventModel> events, Set<String> done, long now) {
        ReminderPlan plan = new ReminderPlan();
        LocalDate today = Instant.ofEpochMilli(now).atZone(LichCore.VN).toLocalDate();

        for (EventModel ev : events) {
            LocalDate occ = ev.repeat ? ev.next(today) : ev.date;
            // Sự kiện lặp xét tối đa hai lần xảy ra, để khi lần đầu đã nhắc xong thì lên lịch cho lần sau.
            int rounds = ev.repeat ? 2 : 1;
            for (int n = 0; n < rounds && occ != null; n++) {
                for (int i = 0; i < 2; i++) {
                    boolean before = (i == 0);
                    String k = key(ev, occ, before);
                    if (done.contains(k)) continue;
                    long t = triggerMillis(occ, before);
                    if (now >= expiryMillis(occ, before)) continue;
                    if (now >= t) {
                        plan.due.add(new Due(ev, occ, before, k));
                    } else if (t < plan.next) {
                        plan.next = t;
                    }
                }
                if (!ev.repeat) break;
                occ = ev.next(occ.plusDays(1));
            }
        }
        return plan;
    }
}
