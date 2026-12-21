package vn.thaiden.lich;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.ZoneId;

/** Cài đặt đồng hồ: định dạng 12/24 giờ và múi giờ hiển thị. Nhắc sự kiện luôn theo giờ Việt Nam. */
public final class Settings {
    private Settings() {}

    public static final String[][] ZONES = {
            {"Asia/Ho_Chi_Minh", "Việt Nam (UTC+7)"},
            {"UTC", "Giờ quốc tế (UTC)"},
            {"Asia/Tokyo", "Tokyo"},
            {"Europe/Paris", "Paris"},
            {"America/New_York", "New York"}
    };

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("lich_thai", Context.MODE_PRIVATE);
    }

    public static boolean is24(Context c) {
        return sp(c).getBoolean("fmt24", true);
    }

    public static void set24(Context c, boolean v) {
        sp(c).edit().putBoolean("fmt24", v).apply();
    }

    public static String zoneId(Context c) {
        String id = sp(c).getString("zone", ZONES[0][0]);
        for (String[] z : ZONES) {
            if (z[0].equals(id)) return id;
        }
        return ZONES[0][0];
    }

    public static ZoneId zone(Context c) {
        return ZoneId.of(zoneId(c));
    }

    public static void setZone(Context c, String id) {
        sp(c).edit().putString("zone", id).apply();
    }

    public static String zoneLabel(String id) {
        for (String[] z : ZONES) {
            if (z[0].equals(id)) return z[1];
        }
        return id;
    }

    /** Mẫu giờ cho TextClock, dùng cho cả hai chế độ để ép theo lựa chọn của người dùng. */
    public static String clockPattern(Context c) {
        return is24(c) ? "HH:mm" : "hh:mm a";
    }
}
