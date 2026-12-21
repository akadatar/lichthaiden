package vn.thaiden.lich;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Phần tính lịch thuần Java, không phụ thuộc Android.
 * Âm lịch Việt Nam theo thuật toán của Hồ Ngọc Đức (múi giờ UTC+7).
 * Lịch Thái Đen: chu kỳ 10 ngày Mự, mốc 20/12/2026 là Mự Pấc.
 */
public final class LichCore {
    private LichCore() {}

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    public static final String[] CAN = {"Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"};
    public static final String[] CHI = {"Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"};
    public static final String[] MU = {"Mấng", "Pấc", "Cắt", "Khốt", "Huộng", "Táu", "Cá", "Cáp", "Hặp", "Hái"};
    public static final String[] WEEKDAYS = {"Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy", "Chủ nhật"};

    private static final LocalDate MU_ANCHOR = LocalDate.of(2026, 12, 20);
    private static final int MU_ANCHOR_IDX = 1; // Pấc
    private static final double TZ = 7.0;

    /** Ngày hôm nay theo giờ Việt Nam. */
    public static LocalDate today() {
        return LocalDate.now(VN);
    }

    /** Ngày hôm nay theo múi giờ đang chọn. */
    public static LocalDate today(ZoneId zone) {
        return LocalDate.now(zone);
    }

    // ------------------------------------------------------------ Lịch Thái

    public static int thaiIndex(LocalDate d) {
        long diff = ChronoUnit.DAYS.between(MU_ANCHOR, d);
        return (int) (((MU_ANCHOR_IDX + diff) % 10 + 10) % 10);
    }

    public static String muName(LocalDate d) {
        return "Mự " + MU[thaiIndex(d)];
    }

    /** Ngày gần nhất từ 'from' trở đi (tính cả 'from') có Mự là muIdx. */
    public static LocalDate nextThai(int muIdx, LocalDate from) {
        int diff = ((muIdx - thaiIndex(from)) % 10 + 10) % 10;
        return from.plusDays(diff);
    }

    // ---------------------------------------------------------------- Âm lịch

    private static int INT(double d) {
        return (int) Math.floor(d);
    }

    public static int jdFromDate(int dd, int mm, int yy) {
        int a = Math.floorDiv(14 - mm, 12);
        int y = yy + 4800 - a;
        int m = mm + 12 * a - 3;
        int jd = dd + Math.floorDiv(153 * m + 2, 5) + 365 * y + Math.floorDiv(y, 4)
                - Math.floorDiv(y, 100) + Math.floorDiv(y, 400) - 32045;
        if (jd < 2299161) {
            jd = dd + Math.floorDiv(153 * m + 2, 5) + 365 * y + Math.floorDiv(y, 4) - 32083;
        }
        return jd;
    }

    private static double newMoon(int k) {
        double T = k / 1236.85, T2 = T * T, T3 = T2 * T, dr = Math.PI / 180;
        double Jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3;
        Jd1 = Jd1 + 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
        double M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
        double Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
        double F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
        double C1 = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M);
        C1 = C1 - 0.4068 * Math.sin(Mpr * dr) + 0.0161 * Math.sin(dr * 2 * Mpr);
        C1 = C1 - 0.0004 * Math.sin(dr * 3 * Mpr);
        C1 = C1 + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mpr));
        C1 = C1 - 0.0074 * Math.sin(dr * (M - Mpr)) + 0.0004 * Math.sin(dr * (2 * F + M));
        C1 = C1 - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mpr));
        C1 = C1 + 0.0010 * Math.sin(dr * (2 * F - Mpr)) + 0.0005 * Math.sin(dr * (2 * Mpr + M));
        double deltat;
        if (T < -11) {
            deltat = 0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3;
        } else {
            deltat = -0.000278 + 0.000265 * T + 0.000262 * T2;
        }
        return Jd1 + C1 - deltat;
    }

    private static double sunLongitude(double jdn) {
        double T = (jdn - 2451545.0) / 36525, T2 = T * T, dr = Math.PI / 180;
        double M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
        double L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
        double DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M);
        DL = DL + (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
        double L = L0 + DL;
        double omega = 125.04 - 1934.136 * T;
        L = L - 0.00569 - 0.00478 * Math.sin(omega * dr);
        L = L * dr;
        L = L - Math.PI * 2 * INT(L / (Math.PI * 2));
        return L;
    }

    private static int getSunLongitude(int dayNumber) {
        return INT(sunLongitude(dayNumber - 0.5 - TZ / 24.0) / Math.PI * 6);
    }

    private static int getNewMoonDay(int k) {
        return INT(newMoon(k) + 0.5 + TZ / 24.0);
    }

    private static int getLunarMonth11(int yy) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = INT(off / 29.530588853);
        int nm = getNewMoonDay(k);
        if (getSunLongitude(nm) >= 9) nm = getNewMoonDay(k - 1);
        return nm;
    }

    private static int getLeapMonthOffset(int a11) {
        int k = INT((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last;
        int i = 1;
        int arc = getSunLongitude(getNewMoonDay(k + i));
        do {
            last = arc;
            i++;
            arc = getSunLongitude(getNewMoonDay(k + i));
        } while (arc != last && i < 14);
        return i - 1;
    }

    /** Trả về {ngày, tháng, năm âm lịch, 1 nếu là tháng nhuận}. */
    public static int[] lunar(LocalDate d) {
        int dd = d.getDayOfMonth(), mm = d.getMonthValue(), yy = d.getYear();
        int dayNumber = jdFromDate(dd, mm, yy);
        int k = INT((dayNumber - 2415021.076998695) / 29.530588853);
        int monthStart = getNewMoonDay(k + 1);
        if (monthStart > dayNumber) monthStart = getNewMoonDay(k);
        int a11 = getLunarMonth11(yy);
        int b11 = a11;
        int lunarYear;
        if (a11 >= monthStart) {
            lunarYear = yy;
            a11 = getLunarMonth11(yy - 1);
        } else {
            lunarYear = yy + 1;
            b11 = getLunarMonth11(yy + 1);
        }
        int lunarDay = dayNumber - monthStart + 1;
        int diff = INT((monthStart - a11) / 29.0);
        int lunarLeap = 0;
        int lunarMonth = diff + 11;
        if (b11 - a11 > 365) {
            int leapMonthDiff = getLeapMonthOffset(a11);
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10;
                if (diff == leapMonthDiff) lunarLeap = 1;
            }
        }
        if (lunarMonth > 12) lunarMonth = lunarMonth - 12;
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1;
        return new int[]{lunarDay, lunarMonth, lunarYear, lunarLeap};
    }

    public static String canChiDay(int jd) {
        return CAN[(jd + 9) % 10] + " " + CHI[(jd + 1) % 12];
    }

    public static String canChiYear(int y) {
        return CAN[(y + 6) % 10] + " " + CHI[(y + 8) % 12];
    }

    // -------------------------------------------------------- Chuỗi hiển thị

    public static String lunarBig(LocalDate d) {
        int[] l = lunar(d);
        return "Ngày " + l[0] + " tháng " + l[1] + (l[3] == 1 ? " (nhuận)" : "");
    }

    public static String lunarMeta(LocalDate d) {
        int[] l = lunar(d);
        String tag = l[0] == 1 ? " · Mồng một" : (l[0] == 15 ? " · Rằm" : "");
        int jd = jdFromDate(d.getDayOfMonth(), d.getMonthValue(), d.getYear());
        return "Năm " + canChiYear(l[2]) + " · ngày " + canChiDay(jd) + tag;
    }

    public static String lunarShort(LocalDate d) {
        int[] l = lunar(d);
        return "âm lịch " + l[0] + "/" + l[1] + (l[3] == 1 ? " (nhuận)" : "");
    }

    /**
     * Ngày gần nhất từ 'from' trở đi (tính cả 'from') có âm lịch là ngày day, tháng month.
     * Chỉ xét tháng thường, không xét tháng nhuận. Trả về null nếu không tìm thấy trong khoảng 4 năm.
     * Nếu day là 30 mà tháng đó chỉ có 29 ngày thì lấy ngày cuối tháng (29), để sự kiện không bị bỏ qua
     * nhiều năm liền (ví dụ 30 tháng Chạp không có từ 2025 đến 2032).
     */
    public static LocalDate nextLunar(int day, int month, LocalDate from) {
        LocalDate d = from;
        for (int i = 0; i < 1500; i++) {
            int[] l = lunar(d);
            if (l[1] == month && l[3] == 0) {
                if (l[0] == day) return d;
                if (day == 30 && l[0] == 29 && lunar(d.plusDays(1))[0] == 1) return d;
            }
            d = d.plusDays(1);
        }
        return null;
    }

    /** Dòng âm lịch ngắn cho widget, ví dụ "Âm lịch 12/11 · Bính Ngọ". */
    public static String lunarWidget(LocalDate d) {
        int[] l = lunar(d);
        return "Âm lịch " + l[0] + "/" + l[1] + (l[3] == 1 ? " nhuận" : "") + " · " + canChiYear(l[2]);
    }

    public static String weekday(LocalDate d) {
        return WEEKDAYS[d.getDayOfWeek().getValue() - 1];
    }

    public static String fmt(LocalDate d) {
        return String.format(Locale.ROOT, "%02d/%02d/%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }

    public static String fmtShort(LocalDate d) {
        return String.format(Locale.ROOT, "%02d/%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    /** Số ngày từ hôm nay đến ngày d: 0 là hôm nay, 1 là ngày mai, âm là đã qua. */
    public static long daysFromToday(LocalDate d) {
        return ChronoUnit.DAYS.between(today(), d);
    }

    public static String statusText(long diff) {
        if (diff < 0) return "Đã qua";
        if (diff == 0) return "Hôm nay";
        if (diff == 1) return "Ngày mai";
        return "Còn " + diff + " ngày";
    }
}
