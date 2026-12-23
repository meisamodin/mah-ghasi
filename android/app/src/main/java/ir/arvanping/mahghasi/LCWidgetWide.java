package ir.arvanping.mahghasi;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

// the wide (4×1 / 4×2) home-screen widget: the same numbers as LCWidget plus the next period and ovulation
public class LCWidgetWide extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        render(c, m, ids);
    }

    static void render(Context c, AppWidgetManager m, int[] ids) {
        Object[] st = LCWidget.state(c);
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 8, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_lc_wide);
            LCWidget.fill(v, st);
            String nx = (String) st[4];
            v.setTextViewText(R.id.w_nx, nx);
            v.setViewVisibility(R.id.w_nx, nx.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
            v.setOnClickPendingIntent(R.id.w_root, pi);
            m.updateAppWidget(id, v);
        }
    }
}
