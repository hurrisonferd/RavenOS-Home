package com.iappyx.launcher.ravenos

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/** Native presentation primitives; no navigation, sensing or permission authority. */
internal object RavenSurfaceStyle {
    val ink = 0xFF16131E.toInt()
    val panel = 0xFF241F2D.toInt()
    val raised = 0xFF302435.toInt()
    val edge = 0xFF504356.toInt()
    val rose = 0xFFEF86BC.toInt()
    val pearl = 0xFFF8F2FA.toInt()
    val muted = 0xFFCBC0D0.toInt()

    fun dp(context: Context, n: Int): Int = (n * context.resources.displayMetrics.density + .5f).toInt()

    fun surface(context: Context, fill: Int = panel, radius: Int = 20, stroke: Int = edge): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dp(context, radius).toFloat()
            setColor(fill)
            if (stroke != 0) setStroke(dp(context, 1).coerceAtLeast(1), stroke)
        }

    fun touch(context: Context, fill: Int = raised, radius: Int = 14, stroke: Int = edge): RippleDrawable =
        RippleDrawable(ColorStateList.valueOf(0x33EF86BC), surface(context, fill, radius, stroke),
            surface(context, -1, radius, 0))

    fun menu(activity: AppCompatActivity, heading: String, items: List<String>, select: (Int) -> Unit) {
        val title = TextView(activity).apply {
            text = heading
            textSize = 22f
            setTextColor(pearl)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(activity, 22), dp(activity, 22), dp(activity, 22), dp(activity, 10))
        }
        val rows = object : ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, items) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = (convertView as? TextView) ?: TextView(activity).apply {
                    textSize = 15f
                    minHeight = dp(activity, 48)
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(dp(activity, 22), dp(activity, 8), dp(activity, 22), dp(activity, 8))
                    setTextColor(pearl)
                }
                row.text = getItem(position)
                return row
            }
        }
        val dialog = AlertDialog.Builder(activity)
            .setCustomTitle(title)
            .setAdapter(rows) { _, which -> select(which) }
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawable(surface(activity, ink, 24))
        dialog.listView.divider = null
        dialog.listView.dividerHeight = 0
    }
}
