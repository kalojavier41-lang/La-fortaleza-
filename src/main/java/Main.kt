package com.fortaleza.juegos

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class Main : Activity() {
    private val prefs by lazy { getSharedPreferences("f", MODE_PRIVATE) }
    private var onCover = true

    override fun onCreate(b: Bundle?) { super.onCreate(b); cover() }
    override fun onNewIntent(i: Intent?) { super.onNewIntent(i); cover() }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (!onCover) cover() }

    private fun games() = prefs.getStringSet("games", emptySet())!!.toSet()
    private fun apps() = packageManager.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName != packageName }
        .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

    private fun box() = GradientDrawable().apply {
        setColor(Color.rgb(27, 16, 86)); setStroke(5, Color.rgb(34, 230, 255)); cornerRadius = 36f
    }
    private fun text(t: String, size: Float) = TextView(this).apply {
        text = t; textSize = size; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(16, 24, 16, 24)
    }
    private fun button(t: String, action: () -> Unit) = text(t, 18f).apply {
        background = box(); setOnClickListener { action() }
    }
    private fun show(vararg views: View) {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(32, 48, 32, 48)
        }
        views.forEach { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 12, 0, 12) }) }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.rgb(2, 3, 10)); isFillViewport = true; addView(col)
        })
    }

    private fun cover() {
        onCover = true
        show(text("🎮", 120f), text("LA FORTALEZA", 30f), button("Entrar") { deck() })
    }

    private fun deck() {
        onCover = false
        val row = LinearLayout(this)
        apps().filter { it.activityInfo.packageName in games() }.forEach { app ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = box()
                setOnClickListener { open(app) }
            }
            card.addView(ImageView(this).apply { setImageDrawable(app.loadIcon(packageManager)) }, 300, 300)
            card.addView(text(app.loadLabel(packageManager).toString(), 20f))
            row.addView(card, LinearLayout.LayoutParams(520, 700).apply { setMargins(16, 0, 16, 0) })
        }
        val cards: View = if (row.childCount == 0) text("Tu baraja está vacía", 20f)
            else HorizontalScrollView(this).apply { addView(row) }
        show(cards, button("Elegir mis juegos") { choose() }, button("Otras apps") { others() })
    }

    private fun choose() {
        val all = apps().distinctBy { it.activityInfo.packageName }
        val ids = all.map { it.activityInfo.packageName }
        val picked = games().toMutableSet()
        AlertDialog.Builder(this).setTitle("Elige tus juegos")
            .setMultiChoiceItems(all.map { it.loadLabel(packageManager) }.toTypedArray(),
                BooleanArray(ids.size) { ids[it] in picked }) { _, i, on ->
                if (on) picked.add(ids[i]) else picked.remove(ids[i])
            }
            .setPositiveButton("Guardar") { _, _ -> prefs.edit().putStringSet("games", picked).apply(); deck() }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun others() {
        onCover = false
        val list = apps().filter { it.activityInfo.packageName !in games() }
            .map { app -> button(app.loadLabel(packageManager).toString()) { open(app) } }
        show(button("Volver") { deck() }, *list.toTypedArray())
    }

    private fun open(app: ResolveInfo) {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.activityInfo.packageName, app.activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
