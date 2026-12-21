package vn.thaiden.lich;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Lưu sự kiện và trạng thái đã nhắc trong SharedPreferences. */
public final class EventStore {
    private EventStore() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("lich_thai", Context.MODE_PRIVATE);
    }

    public static List<EventModel> list(Context c) {
        List<EventModel> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp(c).getString("events", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new EventModel(
                        o.getString("id"),
                        o.getString("name"),
                        LocalDate.parse(o.getString("date")),
                        o.optInt("cal", EventModel.CAL_THAI),
                        o.optBoolean("repeat", false)));
            }
        } catch (Exception ignored) {
            // dữ liệu hỏng thì coi như chưa có sự kiện
        }
        return out;
    }

    private static void saveAll(Context c, List<EventModel> events) {
        JSONArray a = new JSONArray();
        for (EventModel e : events) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", e.id);
                o.put("name", e.name);
                o.put("date", e.date.toString());
                o.put("cal", e.cal);
                o.put("repeat", e.repeat);
            } catch (JSONException ignored) {
                continue;
            }
            a.put(o);
        }
        sp(c).edit().putString("events", a.toString()).apply();
    }

    public static EventModel add(Context c, String name, LocalDate date, int cal, boolean repeat) {
        List<EventModel> events = list(c);
        EventModel e = new EventModel(UUID.randomUUID().toString().substring(0, 8), name, date, cal, repeat);
        events.add(e);
        saveAll(c, events);
        return e;
    }

    public static void remove(Context c, String id) {
        List<EventModel> events = list(c);
        Iterator<EventModel> it = events.iterator();
        while (it.hasNext()) {
            if (it.next().id.equals(id)) it.remove();
        }
        saveAll(c, events);

        Set<String> done = notified(c);
        Iterator<String> kt = done.iterator();
        while (kt.hasNext()) {
            if (kt.next().startsWith(id + "|")) kt.remove();
        }
        sp(c).edit().putStringSet("notified", done).apply();
    }

    public static Set<String> notified(Context c) {
        return new HashSet<>(sp(c).getStringSet("notified", new HashSet<String>()));
    }

    public static void markNotified(Context c, String key) {
        Set<String> s = notified(c);
        s.add(key);
        sp(c).edit().putStringSet("notified", s).apply();
    }

    /** Xóa các khóa đã nhắc của những ngày đã qua hơn hai ngày, để danh sách không phình ra mãi. */
    public static void pruneNotified(Context c, LocalDate today) {
        Set<String> s = notified(c);
        boolean changed = false;
        Iterator<String> it = s.iterator();
        while (it.hasNext()) {
            String[] p = it.next().split("\\|");
            boolean drop;
            try {
                drop = p.length < 3 || LocalDate.parse(p[1]).isBefore(today.minusDays(2));
            } catch (Exception e) {
                drop = true;
            }
            if (drop) {
                it.remove();
                changed = true;
            }
        }
        if (changed) sp(c).edit().putStringSet("notified", s).apply();
    }
}
