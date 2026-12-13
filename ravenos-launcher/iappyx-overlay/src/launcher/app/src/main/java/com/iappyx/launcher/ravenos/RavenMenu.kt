package com.iappyx.launcher.ravenos

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.iappyx.launcher.LauncherActivity
import java.lang.ref.WeakReference

/** Explicit launcher escape hatch; gestures remain optional shortcuts. */
object RavenMenu {
    private const val TAG = "ravenos_edge_menu"
    private const val CHAT_TAG = "ravenos_chatos_edge"
    private var tabRef: WeakReference<TextView>? = null

    fun attach(activity: LauncherActivity) {
        attachChat(activity)
        val content = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        val existing = content.findViewWithTag<View>(TAG) as? TextView
        if (existing != null) {
            tabRef = WeakReference(existing)
            return
        }
        val density = activity.resources.displayMetrics.density
        val tab = TextView(activity).apply {
            tag = TAG
            text = "R"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            elevation = 18f * density
            background = GradientDrawable().apply {
                cornerRadius = 18f * density
                setColor(0xC51A111B.toInt())
                setStroke((1.2f * density).toInt().coerceAtLeast(1), 0xFFFF4FA3.toInt())
            }
            contentDescription = "Open RavenOS menu"
            setOnClickListener { open(activity) }
            setOnLongClickListener {
                RavenGesturePrefs.showDialog(activity)
                true
            }
        }
        content.addView(
            tab,
            FrameLayout.LayoutParams((42 * density).toInt(), (48 * density).toInt(), Gravity.START or Gravity.CENTER_VERTICAL).apply {
                marginStart = (-6 * density).toInt()
            },
        )
        tabRef = WeakReference(tab)
    }

    /** Direct local ChatOS entry, shared by Home and Studio. No cross-app overlay or new permission. */
    fun attachChat(activity: AppCompatActivity) {
        val content = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        if (content.findViewWithTag<View>(CHAT_TAG) != null) return
        val density = activity.resources.displayMetrics.density
        val tab = TextView(activity).apply {
            tag = CHAT_TAG
            text = "CHAT"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            elevation = 20f * density
            background = GradientDrawable().apply {
                cornerRadius = 18f * density
                setColor(0xE51A111B.toInt())
                setStroke((1.2f * density).toInt().coerceAtLeast(1), 0xFFFF4FA3.toInt())
            }
            contentDescription = "Open local ChatOS member chooser"
            isFocusable = true
            setOnClickListener { RavenLocalChatDialog.choose(activity) }
        }
        content.addView(tab, FrameLayout.LayoutParams((48 * density).toInt(), (48 * density).toInt(),
            Gravity.END or Gravity.CENTER_VERTICAL))
    }

    fun open(activity: LauncherActivity) {
        val items = arrayOf(
            "👁  Whole-phone senses",
            "⚡  Quick Deck",
            "⌂  Home",
            "▦  Apps",
            "⌕  Search",
            "⚙  System / Studio",
            "↕  Gesture controls",
            "✦  Cycle haunt intensity",
            "◎  Office auto",
            "☾  Sleep office",
            "✦  ChatOS · local text pilot",
        )
        AlertDialog.Builder(activity)
            .setTitle("RavenOS")
            .setMessage(RavenGesturePrefs.summary(activity))
            .setItems(items) { _, which ->
                when (which) {
                    0 -> RavenWholePhonePanel.show(activity)
                    1 -> RavenQuickControls.show(activity)
                    2 -> activity.ravenOpenHome()
                    3 -> activity.ravenOpenApps()
                    4 -> activity.ravenOpenSearch()
                    5 -> activity.ravenOpenSystemDeck()
                    6 -> RavenGesturePrefs.showDialog(activity)
                    7 -> RavenOfficeBarService.cycleHaunt(activity)
                    8 -> RavenOfficeBarService.auto(activity)
                    9 -> RavenOfficeBarService.disable(activity)
                    10 -> RavenLocalChatDialog.choose(activity)
                }
            }
            .setNegativeButton("Close", null)
            .show()
        RavenOfficeBarService.signal(activity, "NAVIGATION", "raven-menu")
    }
}
