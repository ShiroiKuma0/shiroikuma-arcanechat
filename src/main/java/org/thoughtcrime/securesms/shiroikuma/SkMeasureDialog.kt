package org.thoughtcrime.securesms.shiroikuma

import android.content.Context
import android.view.Gravity
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import org.thoughtcrime.securesms.R

/** shiroikuma fork: one measure of the UI page, by a slider. */
object SkMeasureDialog {
    fun interface Taken {
        fun take(value: Int)
    }

    @JvmStatic
    fun show(context: Context, title: String, min: Int, max: Int, default: Int, now: Int, taken: Taken) {
        val box = column(context).apply { setPadding(dp(20f), dp(20f), dp(20f), dp(20f)) }
        val value = words(context, 18f, SkRole.DIALOG_TEXT, "$now dp").apply { gravity = Gravity.CENTER }
        // the least value of a slider is a later invention than Android 5
        val slider = SeekBar(context).apply {
            this.max = max - min
            progress = now - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    value.text = "${progress + min} dp"
                }

                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        box.addView(value, lp(FILL, WRAP))
        box.addView(slider, lp(FILL, WRAP))
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ -> taken.take(slider.progress + min) }
            .setNeutralButton(R.string.sk_reset) { _, _ -> taken.take(default) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
