package vn.thaiden.lich;

import java.time.LocalDate;

/**
 * Một sự kiện. Thuần Java, không phụ thuộc Android.
 *
 * - Một lần: nhắc cho đúng ngày 'date'.
 * - Lặp theo chu kỳ, lịch Thái Đen: mỗi 10 ngày, vào ngày có cùng Mự với 'date'.
 * - Lặp theo chu kỳ, âm lịch: mỗi năm, vào cùng ngày và tháng âm lịch với 'date' (tháng thường).
 */
public final class EventModel {
    public static final int CAL_LUNAR = 0;
    public static final int CAL_THAI = 1;

    public final String id;
    public final String name;
    public final LocalDate date;
    public final int cal;
    public final boolean repeat;

    /** Ngày và tháng âm lịch của 'date', và chỉ số Mự của 'date'. */
    public final int ld;
    public final int lm;
    public final int mu;

    public EventModel(String id, String name, LocalDate date, int cal, boolean repeat) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.cal = cal == CAL_THAI ? CAL_THAI : CAL_LUNAR;
        this.repeat = repeat;
        int[] l = LichCore.lunar(date);
        this.ld = l[0];
        this.lm = l[1];
        this.mu = LichCore.thaiIndex(date);
    }

    /**
     * Lần xảy ra kế tiếp từ 'from' trở đi (tính cả 'from').
     * Sự kiện một lần luôn trả về 'date', người gọi tự kiểm tra ngày đã qua hay chưa.
     * Có thể trả về null với sự kiện âm lịch lặp khi không có ngày phù hợp trong 4 năm tới.
     */
    public LocalDate next(LocalDate from) {
        if (!repeat) return date;
        if (cal == CAL_THAI) return LichCore.nextThai(mu, from);
        return LichCore.nextLunar(ld, lm, from);
    }

    /** Mô tả ngắn về loại lịch và chu kỳ. */
    public String describe() {
        if (!repeat) return LichCore.muName(date) + " · " + LichCore.lunarShort(date);
        if (cal == CAL_THAI) return "Lặp mỗi 10 ngày vào Mự " + LichCore.MU[mu];
        return "Lặp hằng năm vào " + ld + "/" + lm + " âm lịch";
    }
}
