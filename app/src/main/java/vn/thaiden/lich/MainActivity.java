package vn.thaiden.lich;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Màn hình chính: đồng hồ, âm lịch, lịch Thái Đen và phần đặt sự kiện.
 * Bấm vào widget sẽ mở màn hình này và cuộn tới phần sự kiện.
 */
public class MainActivity extends Activity {

    public static final String EXTRA_EVENTS = "vn.thaiden.lich.EXTRA_EVENTS";

    private static final int BG = 0xFF0B0E20;
    private static final int CARD = 0xFF141935;
    private static final int INK = 0xFFE9ECF6;
    private static final int INK2 = 0xFFA2A9C7;
    private static final int ACCENT = 0xFFEA6C91;
    private static final int ON_ACCENT = 0xFF1B0610;
    private static final int LINE = 0xFF2A3264;
    private static final int CHIP = 0xFF1B2145;
    private static final int CLEAR = 0x00000000;
    /** Màu chữ lịch Thái: vàng hổ phách, nổi rõ trên nền chàm. */
    private static final int THAI = 0xFFFFD54F;
    /** Mọi chữ trong ứng dụng lớn hơn cỡ gốc 2sp (riêng các ô Mự nhỏ giữ nguyên để đủ chỗ cho 5 ô một hàng). */
    private static final float TEXT_UP = 2f;

    private static final int REQ_NOTIFY = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            // Đổi sang ngày mới khi app đang mở qua nửa đêm.
            if (!LichCore.today(Settings.zone(MainActivity.this)).equals(shownDate)) {
                LichWidget.refreshAll(MainActivity.this);
                refresh();
            }
            handler.postDelayed(this, 30_000L);
        }
    };

    private ScrollView scroll;
    private LinearLayout card, eventSec, strip, list;
    private TextClock clockHm, clockSs, clockAp;
    private TextView lunarMain, lunarMeta, dateNote, thaiMain, preview, empty;
    private Button pickBtn, zoneBtn;
    private EditText nameEt;

    private LocalDate picked;
    private LocalDate shownDate;
    private int calChoice = EventModel.CAL_LUNAR;
    private int repeatChoice = 0; // 0 một lần, 1 lặp theo chu kỳ

    // ------------------------------------------------------------------ khởi tạo

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picked = LichCore.today().plusDays(1);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(outer);

        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(CARD, LINE, 14));
        card.setClipToOutline(true);
        outer.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        card.addView(new BandView(this), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(12)));

        // Đồng hồ
        LinearLayout clockSec = section("ĐỒNG HỒ");
        LinearLayout timeRow = new LinearLayout(this);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        timeRow.setGravity(Gravity.BOTTOM);
        clockHm = clock(52, INK, true);
        clockSs = clock(24, ACCENT, false);
        clockAp = clock(16, INK2, false);
        timeRow.addView(clockHm);
        timeRow.addView(clockSs, wrapParams(dp(8), 0, 0, dp(6)));
        timeRow.addView(clockAp, wrapParams(dp(6), 0, 0, dp(6)));
        clockSec.addView(timeRow);
        dateNote = tv("", 13, INK2, false);
        clockSec.addView(dateNote, lp(0, dp(6), 0, 0));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.addView(segment(new String[]{"24 giờ", "12 giờ"}, Settings.is24(this) ? 0 : 1, i -> {
            Settings.set24(this, i == 0);
            applyClock();
            LichWidget.refreshAll(this);
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        zoneBtn = button("", false);
        zoneBtn.setOnClickListener(v -> chooseZone());
        LinearLayout.LayoutParams zp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f);
        zp.setMargins(dp(8), 0, 0, 0);
        controls.addView(zoneBtn, zp);
        clockSec.addView(controls, lp(0, dp(12), 0, 0));
        card.addView(clockSec);
        card.addView(divider());

        // Âm lịch
        LinearLayout lunarSec = section("ÂM LỊCH VIỆT NAM");
        lunarMain = tv("", 28, INK, true);
        lunarMeta = tv("", 14, INK2, false);
        lunarSec.addView(lunarMain);
        lunarSec.addView(lunarMeta, lp(0, dp(4), 0, 0));
        card.addView(lunarSec);
        card.addView(divider());

        // Lịch Thái
        LinearLayout thaiSec = section("LỊCH THÁI ĐEN HÔM NAY");
        thaiMain = tv("", 34, THAI, true);
        thaiSec.addView(thaiMain);
        thaiSec.addView(tv("Chu kỳ 10 ngày liên tục. Mốc đối chiếu: 20/12/2026 là Mự Pấc.", 14, INK2, false),
                lp(0, dp(4), 0, 0));
        strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.VERTICAL);
        thaiSec.addView(strip, lp(0, dp(14), 0, 0));
        card.addView(thaiSec);
        card.addView(divider());

        // Đặt sự kiện
        eventSec = section("ĐẶT SỰ KIỆN VÀ NHẮC");
        eventSec.addView(tv("Lịch dùng để lặp", 13, INK2, false));
        eventSec.addView(segment(new String[]{"Âm lịch", "Lịch Thái Đen"}, calChoice, i -> {
            calChoice = i;
            updatePreview();
        }), lp(0, dp(6), 0, 0));
        eventSec.addView(tv("Chu kỳ nhắc", 13, INK2, false), lp(0, dp(12), 0, 0));
        eventSec.addView(segment(new String[]{"Một lần", "Lặp theo chu kỳ"}, repeatChoice, i -> {
            repeatChoice = i;
            updatePreview();
        }), lp(0, dp(6), 0, 0));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        pickBtn = button("", false);
        pickBtn.setOnClickListener(v -> openDatePicker());
        nameEt = new EditText(this);
        nameEt.setHint("Tên sự kiện");
        nameEt.setSingleLine(true);
        nameEt.setTextColor(INK);
        nameEt.setHintTextColor(INK2);
        nameEt.setTextSize(15 + TEXT_UP);
        nameEt.setBackground(rounded(CHIP, LINE, 10));
        nameEt.setPadding(dp(12), dp(8), dp(12), dp(8));
        row.addView(pickBtn);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        np.setMargins(dp(8), 0, 0, 0);
        row.addView(nameEt, np);
        eventSec.addView(row, lp(0, dp(12), 0, 0));

        preview = tv("", 13, INK2, false);
        eventSec.addView(preview, lp(0, dp(8), 0, 0));

        Button addBtn = button("Thêm sự kiện", true);
        addBtn.setOnClickListener(v -> addEvent());
        eventSec.addView(addBtn, lp(0, dp(8), 0, 0));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        eventSec.addView(list, lp(0, dp(16), 0, 0));

        empty = tv("Chưa có sự kiện. Chọn ngày, đặt tên rồi bấm Thêm sự kiện.", 14, INK2, false);
        eventSec.addView(empty, lp(0, dp(8), 0, 0));

        eventSec.addView(tv("Mỗi sự kiện được nhắc hai lần lúc 08:00 giờ Việt Nam: một ngày trước và đúng ngày. "
                + "Nhắc nhở luôn theo giờ Việt Nam, kể cả khi bạn xem đồng hồ ở múi giờ khác. "
                + "Thông báo có thể trễ vài phút khi máy ở chế độ tiết kiệm pin.", 12, INK2, false),
                lp(0, dp(10), 0, 0));
        card.addView(eventSec);

        setContentView(scroll);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    /** Mở từ widget thì cuộn thẳng tới phần đặt sự kiện. */
    private void handleIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_EVENTS, false)) return;
        intent.removeExtra(EXTRA_EVENTS);
        scroll.post(() -> scroll.smoothScrollTo(0, card.getTop() + eventSec.getTop()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        Reminders.process(this);
        LichWidget.refreshAll(this);
        applyClock();
        refresh();
        handler.removeCallbacks(ticker);
        handler.postDelayed(ticker, 30_000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    // ------------------------------------------------------------------ đồng hồ

    private void applyClock() {
        boolean is24 = Settings.is24(this);
        String tz = Settings.zone(this).getId();
        setClock(clockHm, is24 ? "HH:mm" : "hh:mm", tz);
        setClock(clockSs, "ss", tz);
        setClock(clockAp, "a", tz);
        clockAp.setVisibility(is24 ? View.GONE : View.VISIBLE);
        zoneBtn.setText(Settings.zoneLabel(Settings.zoneId(this)));
    }

    private static void setClock(TextClock t, String format, String tz) {
        t.setFormat12Hour(format);
        t.setFormat24Hour(format);
        t.setTimeZone(tz);
    }

    private void chooseZone() {
        String[] labels = new String[Settings.ZONES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = Settings.ZONES[i][1];
        new AlertDialog.Builder(this)
                .setTitle("Múi giờ của đồng hồ")
                .setItems(labels, (dialog, which) -> {
                    Settings.setZone(this, Settings.ZONES[which][0]);
                    applyClock();
                    LichWidget.refreshAll(this);
                    refresh();
                })
                .show();
    }

    // ------------------------------------------------------------------ hiển thị

    private void refresh() {
        ZoneId z = Settings.zone(this);
        LocalDate today = LichCore.today(z);
        shownDate = today;

        dateNote.setText(LichCore.weekday(today) + ", " + LichCore.fmt(today)
                + " · " + Settings.zoneLabel(Settings.zoneId(this)));
        lunarMain.setText(LichCore.lunarBig(today));
        lunarMeta.setText(LichCore.lunarMeta(today));
        thaiMain.setText(LichCore.muName(today));

        // Dải 10 ngày Mự: hai hàng, mỗi hàng 5 ô
        strip.removeAllViews();
        int idx = LichCore.thaiIndex(today);
        for (int r = 0; r < 2; r++) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 5; c++) {
                int j = r * 5 + c;
                int off = (j - idx + 10) % 10;
                LocalDate dt = today.plusDays(off);
                boolean isToday = off == 0;

                LinearLayout chip = new LinearLayout(this);
                chip.setOrientation(LinearLayout.VERTICAL);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(2), dp(8), dp(2), dp(8));
                chip.setBackground(rounded(isToday ? ACCENT : CHIP, isToday ? ACCENT : LINE, 8));
                TextView name = tvFixed("Mự " + LichCore.MU[j], 12, isToday ? ON_ACCENT : INK, true);
                name.setGravity(Gravity.CENTER);
                TextView date = tvFixed(LichCore.fmtShort(dt), 11, isToday ? ON_ACCENT : INK2, false);
                date.setGravity(Gravity.CENTER);
                chip.addView(name);
                chip.addView(date);

                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                p.setMargins(dp(3), dp(3), dp(3), dp(3));
                rowView.addView(chip, p);
            }
            strip.addView(rowView);
        }

        // Danh sách sự kiện, sắp theo lần xảy ra kế tiếp, các sự kiện đã qua xuống cuối
        final LocalDate vnToday = LichCore.today();
        List<EventModel> events = EventStore.list(this);
        Collections.sort(events, (a, b) -> {
            LocalDate x = occurrence(a, vnToday), y = occurrence(b, vnToday);
            boolean px = x == null || x.isBefore(vnToday);
            boolean py = y == null || y.isBefore(vnToday);
            if (px != py) return px ? 1 : -1;
            if (x == null || y == null) return 0;
            return x.compareTo(y);
        });
        list.removeAllViews();
        empty.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
        for (EventModel e : events) {
            list.addView(eventRow(e, occurrence(e, vnToday)), lp(0, 0, 0, dp(8)));
        }

        updatePreview();
    }

    private static LocalDate occurrence(EventModel e, LocalDate from) {
        return e.repeat ? e.next(from) : e.date;
    }

    private void updatePreview() {
        pickBtn.setText(LichCore.fmt(picked));
        LocalDate today = LichCore.today();
        EventModel tmp = new EventModel("tmp", "", picked, calChoice, repeatChoice == 1);

        StringBuilder sb = new StringBuilder();
        sb.append("Ngày này là ").append(LichCore.muName(picked)).append(" · ")
                .append(LichCore.weekday(picked)).append(" · ").append(LichCore.lunarShort(picked));
        if (tmp.repeat) {
            LocalDate n = tmp.next(today);
            sb.append("\n").append(tmp.describe());
            if (n != null) {
                sb.append(". Lần tới: ").append(LichCore.weekday(n)).append(", ").append(LichCore.fmt(n));
            }
        } else if (picked.isBefore(today)) {
            sb.append("\nNgày này đã qua, hãy chọn từ hôm nay trở đi.");
        } else {
            sb.append("\nChỉ nhắc một lần cho ngày này.");
        }
        preview.setText(sb.toString());
    }

    private View eventRow(EventModel e, LocalDate occ) {
        long diff = occ == null ? -1 : LichCore.daysFromToday(occ);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(rounded(CHIP, LINE, 10));
        if (diff < 0) row.setAlpha(0.65f);

        LinearLayout when = new LinearLayout(this);
        when.setOrientation(LinearLayout.VERTICAL);
        when.addView(tv(occ == null ? "--" : LichCore.fmt(occ), 15, INK, true));
        when.addView(tv(occ == null ? "" : LichCore.weekday(occ), 12, INK2, false));
        row.addView(when);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(tv(e.name, 15, INK, true));
        info.addView(tv(e.describe(), 12, INK2, false));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ip.setMargins(dp(12), 0, dp(8), 0);
        row.addView(info, ip);

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setGravity(Gravity.END);
        TextView pill = tv(LichCore.statusText(diff), 12,
                diff == 0 ? ON_ACCENT : (diff == 1 ? ACCENT : INK2), true);
        pill.setPadding(dp(10), dp(2), dp(10), dp(2));
        pill.setBackground(rounded(diff == 0 ? ACCENT : CLEAR, diff == 0 || diff == 1 ? ACCENT : LINE, 999));
        side.addView(pill);
        Button del = button("Xóa", false);
        del.setMinHeight(0);
        del.setMinimumHeight(0);
        del.setMinWidth(0);
        del.setMinimumWidth(0);
        del.setTextSize(13 + TEXT_UP);
        del.setContentDescription("Xóa sự kiện " + e.name);
        del.setOnClickListener(v -> {
            EventStore.remove(this, e.id);
            Reminders.process(this);
            LichWidget.refreshAll(this);
            refresh();
        });
        side.addView(del, lp(0, dp(6), 0, 0));
        row.addView(side);
        return row;
    }

    // ------------------------------------------------------------------ hành động

    private void openDatePicker() {
        new DatePickerDialog(this, (view, y, m, d) -> {
            picked = LocalDate.of(y, m + 1, d);
            updatePreview();
        }, picked.getYear(), picked.getMonthValue() - 1, picked.getDayOfMonth()).show();
    }

    private void addEvent() {
        boolean repeat = repeatChoice == 1;
        if (!repeat && picked.isBefore(LichCore.today())) {
            Toast.makeText(this, "Ngày này đã qua. Hãy chọn từ hôm nay trở đi.", Toast.LENGTH_SHORT).show();
            return;
        }
        String name = nameEt.getText().toString().trim();
        if (name.isEmpty()) name = "Sự kiện";
        EventStore.add(this, name, picked, calChoice, repeat);
        nameEt.setText("");

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            // Lên lịch tiếp trong onRequestPermissionsResult sau khi người dùng trả lời.
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        } else {
            Reminders.process(this);
        }
        LichWidget.refreshAll(this);
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        Reminders.process(this);
        refresh();
    }

    // ------------------------------------------------------------------ dựng giao diện

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout.LayoutParams lp(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(l, t, r, b);
        return p;
    }

    private LinearLayout.LayoutParams wrapParams(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(l, t, r, b);
        return p;
    }

    private GradientDrawable rounded(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        return tvFixed(text, sp + TEXT_UP, color, bold);
    }

    /** Chữ đúng cỡ đã cho, không cộng thêm TEXT_UP. */
    private TextView tvFixed(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    private TextClock clock(float sp, int color, boolean bold) {
        TextClock t = new TextClock(this);
        t.setTextSize(sp + TEXT_UP);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    private LinearLayout section(String eyebrow) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        s.setPadding(dp(18), dp(18), dp(18), dp(18));
        TextView e = tv(eyebrow, 12, INK2, true);
        e.setLetterSpacing(0.08f);
        s.addView(e, lp(0, 0, 0, dp(6)));
        return s;
    }

    private View divider() {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        d.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        return d;
    }

    private Button button(String text, boolean filled) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14 + TEXT_UP);
        b.setTextColor(filled ? ON_ACCENT : INK);
        b.setBackground(rounded(filled ? ACCENT : CLEAR, filled ? ACCENT : LINE, 10));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        return b;
    }

    /** Nút chọn một trong nhiều mục, hiện thành một dải liền. */
    private LinearLayout segment(String[] labels, int selected, IntConsumer onPick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(rounded(CLEAR, LINE, 10));
        row.setClipToOutline(true);
        final TextView[] items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView t = tv(labels[i], 14, INK2, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(11), dp(8), dp(11));
            items[i] = t;
            final int idx = i;
            t.setOnClickListener(v -> {
                styleSegment(items, idx);
                onPick.accept(idx);
            });
            row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        styleSegment(items, selected);
        return row;
    }

    private void styleSegment(TextView[] items, int selected) {
        for (int i = 0; i < items.length; i++) {
            boolean on = i == selected;
            items[i].setBackgroundColor(on ? ACCENT : CLEAR);
            items[i].setTextColor(on ? ON_ACCENT : INK2);
            items[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    /** Dải hoa văn dệt ở đầu thẻ: hàng hình thoi màu hồng piêu. */
    private static class BandView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        BandView(Context c) {
            super(c);
            paint.setColor(ACCENT);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(LINE);
            float h = getHeight();
            float half = h / 2f;
            for (float x = 0; x < getWidth(); x += h) {
                path.reset();
                path.moveTo(x + half, 0);
                path.lineTo(x + h, half);
                path.lineTo(x + half, h);
                path.lineTo(x, half);
                path.close();
                canvas.drawPath(path, paint);
            }
        }
    }
}
