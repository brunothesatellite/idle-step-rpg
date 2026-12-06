package com.brunothesatellite.idlesteprpg.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.brunothesatellite.idlesteprpg.MainActivity
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.data.SettingsStore
import com.brunothesatellite.idlesteprpg.ui.AppLocale
import java.text.NumberFormat

private const val WIDGET_MAX_SCALE = 2.2f

class MarcheWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MarcheWidgetProvider::class.java)
            )
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun updateOne(
            context: Context,
            manager: AppWidgetManager,
            id: Int
        ) {
            val prefs = context.getSharedPreferences("widget", Context.MODE_PRIVATE)
            val steps = prefs.getInt("steps", 0)
            val bank = prefs.getInt("bank", 0).coerceAtLeast(0)
            val level = prefs.getInt("level", 1)
            val floor = prefs.getInt("floor", 1)
            val gold = prefs.getInt("gold", 0)
            val views = RemoteViews(context.packageName, R.layout.widget_marche)
            val format = NumberFormat.getIntegerInstance(AppLocale.current)

            // Le widget suit le réglage de l'app, cumulé à l'échelle Android et
            // plafonné à 2,2 comme le reste de l'interface. Les tailles sont
            // posées en pixels pour que le cumul soit exact et borné.
            val appScale = SettingsStore(context).textScale
            val systemScale = context.resources.configuration.fontScale
                .takeIf { it > 0f } ?: 1f
            val effective = (appScale * systemScale).coerceAtMost(WIDGET_MAX_SCALE)
            val density = context.resources.displayMetrics.density
            fun px(base: Float) = base * effective * density

            views.setTextViewTextSize(R.id.widget_floor, TypedValue.COMPLEX_UNIT_PX, px(8f))
            views.setTextViewTextSize(R.id.widget_steps, TypedValue.COMPLEX_UNIT_PX, px(16f))
            views.setTextViewTextSize(R.id.widget_steps_label, TypedValue.COMPLEX_UNIT_PX, px(7f))
            views.setTextViewTextSize(R.id.widget_level_gold, TypedValue.COMPLEX_UNIT_PX, px(8f))
            views.setTextViewTextSize(R.id.widget_today, TypedValue.COMPLEX_UNIT_PX, px(7.5f))

            // Les informations bonus (niveau/or, pas du jour) restent visibles
            // jusqu'à « Grand ». Au-delà, on garde l'essentiel : palier, réserve
            // et paper doll, qui doivent rester lisibles.
            val showBonus = effective <= 1.6f
            views.setViewVisibility(
                R.id.widget_level_gold,
                if (showBonus) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.widget_today,
                if (showBonus) View.VISIBLE else View.GONE
            )

            val heroSig = prefs.getString("hero_sig", "").orEmpty()
            val pngSig = prefs.getString("hero_png_sig", null)
            val cachedHero = if (pngSig != null && pngSig == heroSig) {
                WidgetHero.load(context)
            } else {
                null
            }
            val hero = cachedHero ?: WidgetHero.renderLayers(
                context,
                prefs.getString("hero_layers", "")
                    .orEmpty()
                    .split("|")
                    .filter { it.isNotBlank() }
            )
            if (hero != null) {
                views.setImageViewBitmap(R.id.widget_hero, hero)
                views.setViewVisibility(R.id.widget_hero, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_hero, View.GONE)
            }

            // Les textes du layout sont résolus par le lanceur (locale système) :
            // on les repose ici avec les ressources de l'app pour suivre sa langue.
            views.setTextViewText(
                R.id.widget_floor,
                context.getString(R.string.widget_floor, floor)
            )
            views.setTextViewText(R.id.widget_steps, format.format(bank))
            views.setTextViewText(
                R.id.widget_steps_label,
                context.getString(R.string.widget_reserve)
            )
            views.setTextViewText(
                R.id.widget_level_gold,
                context.getString(R.string.widget_level_gold, level, format.format(gold))
            )
            views.setTextViewText(
                R.id.widget_today,
                context.getString(R.string.widget_today, format.format(steps))
            )

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
