package ir.arvanping.mahghasi;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.Calendar;

public class LCWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        render(c, m, ids);
    }

    static String fa(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('۰' + (ch - '0')) : ch);
        return b.toString();
    }

    static long day0(long ms) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(ms);
        k.set(Calendar.HOUR_OF_DAY, 12);
        k.set(Calendar.MINUTE, 0);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        return k.getTimeInMillis();
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, LCWidget.class));
        if (ids != null && ids.length > 0) render(c, m, ids);
        int[] wide = m.getAppWidgetIds(new ComponentName(c, LCWidgetWide.class));
        if (wide != null && wide.length > 0) LCWidgetWide.render(c, m, wide);
    }

    static String jal(long ms, String pat) {
        try {
            android.icu.text.SimpleDateFormat f = new android.icu.text.SimpleDateFormat(pat, new android.icu.util.ULocale("fa_IR@calendar=persian"));
            return f.format(new java.util.Date(ms));
        } catch (Exception e) {
            return "";
        }
    }

    // big number, its label, a sub line, the phase line, the next-date line, progress (0..max) and max; blue = partner
    static Object[] state(Context c) {
        SharedPreferences sp = c.getSharedPreferences("mg", Context.MODE_PRIVATE);
        String big = "🌙", sm = "Lunar cycle", sub = "برای شروع برنامه را باز کن", ph = "", nx = "";
        int prog = 0, max = 0;
        boolean blue = false;
        try {
            JSONObject o = new JSONObject(sp.getString("widget", "{}"));
            blue = o.optInt("sp", 0) == 1;
            String st = o.optString("s", "");
            if (!st.isEmpty()) {
                String[] p = st.split("-");
                Calendar k = Calendar.getInstance();
                k.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
                long start = day0(k.getTimeInMillis()), now = day0(System.currentTimeMillis());
                long diff = Math.round((now - start) / 86400000.0);
                int C = Math.max(15, o.optInt("c", 28)), P = Math.max(1, o.optInt("p", 5)), ov = C - 14;
                String mode = o.optString("m", "n"), nm = o.optString("n", "");
                String who = nm.isEmpty() ? "" : " " + nm;
                if (mode.equals("preg")) {
                    long w = Math.max(0, diff / 7), dd = Math.max(0, diff % 7);
                    big = fa(String.valueOf(w));
                    sm = "هفته‌ی بارداری" + who;
                    sub = fa(String.valueOf(w)) + " هفته و " + fa(String.valueOf(dd)) + " روز";
                    long due = start + 280L * 86400000L;
                    nx = "📅 زایمان: " + jal(due, "d MMMM") + " · " + fa(String.valueOf(Math.max(0, 280 - diff))) + " روز";
                    ph = w < 14 ? "🌱 سه‌ماهه‌ی اول" : w < 28 ? "🌿 سه‌ماهه‌ی دوم" : "🌳 سه‌ماهه‌ی سوم";
                    prog = (int) Math.min(280, Math.max(0, diff));
                    max = 280;
                } else if (mode.equals("meno") || mode.equals("baby")) {
                    big = mode.equals("baby") ? "👶" : "🌿";
                    sm = "Lunar cycle";
                    sub = "";
                } else if (diff < 0) {
                    sub = "Lunar cycle";
                } else if (diff >= C) {
                    big = fa(String.valueOf(diff - C + 1));
                    sm = "روز تأخیر" + who;
                    sub = "اگر شروع شد، ثبتش کن";
                    ph = "⏰ پریود عقب افتاده";
                    prog = C;
                    max = C;
                } else {
                    int d = (int) diff + 1;
                    if (d <= P) {
                        big = fa(String.valueOf(d));
                        sm = "روز پریود" + who;
                        ph = "🩸 پریود";
                    } else {
                        big = fa(String.valueOf(C - diff));
                        sm = "روز تا پریود" + who;
                        ph = d == ov ? "🌸 روز تخمک‌گذاری (تخمینی)" : (d >= ov - 5 && d <= ov + 1) ? "🌱 بازه‌ی باروری (تخمینی)" : d >= C - 5 ? "💜 روزهای PMS" : d < ov - 5 ? "🌤 بعد از پریود" : "🌙 فاز لوتئال";
                    }
                    sub = "روز " + fa(String.valueOf(d)) + " از " + fa(String.valueOf(C));
                    long next = start + (long) C * 86400000L;
                    nx = "🩸 پریود بعدی: " + jal(next, "EEEE d MMMM");
                    if (d < ov) nx += "\n🌸 تخمک‌گذاری: " + fa(String.valueOf(ov - d)) + " روز دیگر";
                    prog = d;
                    max = C;
                }
            }
        } catch (Exception ignored) { }
        return new Object[]{big, sm, sub, ph, nx, prog, max, blue};
    }

    static void render(Context c, AppWidgetManager m, int[] ids) {
        Object[] st = state(c);
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_lc);
            fill(v, st);
            v.setOnClickPendingIntent(R.id.w_root, pi);
            m.updateAppWidget(id, v);
        }
    }

    static void fill(RemoteViews v, Object[] st) {
        v.setInt(R.id.w_root, "setBackgroundResource", (Boolean) st[7] ? R.drawable.wbg_blue : R.drawable.wbg_pink);
        v.setTextViewText(R.id.w_big, (String) st[0]);
        v.setTextViewText(R.id.w_sm, (String) st[1]);
        v.setTextViewText(R.id.w_sub, (String) st[2]);
        v.setTextViewText(R.id.w_ph, (String) st[3]);
        v.setViewVisibility(R.id.w_ph, ((String) st[3]).isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
        int max = (Integer) st[6];
        v.setViewVisibility(R.id.w_bar, max > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        if (max > 0) v.setProgressBar(R.id.w_bar, max, (Integer) st[5], false);
    }
}
