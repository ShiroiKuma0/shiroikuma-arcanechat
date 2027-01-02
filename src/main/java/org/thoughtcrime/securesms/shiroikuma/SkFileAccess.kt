package org.thoughtcrime.securesms.shiroikuma

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import org.thoughtcrime.securesms.ConversationListActivity
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.util.ShareUtil

/**
 * shiroikuma fork: the access to all files is asked for at every start by hand, over the chat list, as long as it is not
 * given (section "All files access is requested at the start" of the black-yellow-theme skill). "Not now" holds until the
 * next start, and so does coming back from Android's page without the access; until then Android's picker stands in for the
 * file dialog. There is no "do not ask again". Opened from the recent apps after its process has ended counts as a start too.
 *
 * It waits for whatever comes first - the welcome page, a permission request, another dialog -: it is asked only while the
 * window of the chat list itself has the focus. What was opened by another app, a notification or a link never leads to it.
 */
object SkFileAccess : Application.ActivityLifecycleCallbacks {
    /** How long the chat list must stand undisturbed: what it opens by itself comes first. */
    private const val CALM_MS = 600L

    /** Refused since the last start. */
    @JvmStatic
    var declined = false

    private var due = false

    /** Android's page for the access was opened from here; what was done there is looked at on the way back. */
    private var sent = false

    /** No activity was made in this process yet. */
    private var fresh = true
    private var dialog: AlertDialog? = null
    private var watched: Activity? = null
    private var focus: ViewTreeObserver.OnWindowFocusChangeListener? = null
    private val look = Runnable { ask() }

    /** Called once from the application. */
    @JvmStatic
    fun install(app: Application) {
        app.registerActivityLifecycleCallbacks(this)
        // up to 2.69.0+007 a refusal was kept for good
        val prefs = PreferenceManager.getDefaultSharedPreferences(app)
        if (prefs.contains("sk_files_refused")) prefs.edit().remove("sk_files_refused").apply()
    }

    /** Opens Android's page for the access; false where there is none. Coming back without the access is a refusal. */
    @JvmStatic
    fun openSettings(context: Context): Boolean {
        sent = SkFiles.openSettings(context)
        return sent
    }

    /** Android's picker stands in until the next start, and nothing asks again before it. */
    fun decline() {
        declined = true
        due = false
    }

    override fun onActivityCreated(a: Activity, state: Bundle?) {
        val first = fresh
        fresh = false
        // brought back by the system into a new process: reopened from the recent apps
        if (first && state != null) {
            due = true
            declined = false
        }
        val intent = a.intent ?: return
        if (state == null && intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            due = true
            declined = false
        }
    }

    override fun onActivityResumed(a: Activity) {
        if (sent) {
            sent = false
            if (!SkFiles.allowed) decline()
        }
        if (!due || a !is ConversationListActivity) return
        val view = a.window.decorView
        watched = a
        focus = ViewTreeObserver.OnWindowFocusChangeListener { has ->
            view.removeCallbacks(look)
            if (has) view.postDelayed(look, CALM_MS)
        }.also { view.viewTreeObserver.addOnWindowFocusChangeListener(it) }
        view.postDelayed(look, CALM_MS)
    }

    override fun onActivityPaused(a: Activity) {
        if (watched !== a) return
        val view = a.window.decorView
        view.removeCallbacks(look)
        focus?.let { view.viewTreeObserver.removeOnWindowFocusChangeListener(it) }
        focus = null
        watched = null
    }

    override fun onActivityDestroyed(a: Activity) {
        // made anew, the chat list asks again: nothing was answered yet
        if (dialog?.ownerActivity === a) {
            dialog?.setOnCancelListener(null)
            dialog?.dismiss()
            dialog = null
        }
    }

    private fun ask() {
        val a = watched ?: return
        if (!due || dialog != null || a.isFinishing || !a.hasWindowFocus() || ShareUtil.isRelayingMessageContent(a)) return
        if (!SkFiles.askable || SkFiles.allowed) {
            due = false
            return
        }
        fun answered(no: Boolean) {
            due = false
            declined = no
            dialog = null
        }
        dialog = AlertDialog.Builder(a)
            .setTitle(R.string.sk_files_access)
            .setMessage(R.string.sk_files_access_start)
            .setPositiveButton(R.string.sk_files_access_yes) { _, _ -> answered(!openSettings(a)) }
            .setNegativeButton(R.string.sk_files_access_later) { _, _ -> answered(true) }
            .setOnCancelListener { answered(true) }
            .create()
            .apply {
                setOwnerActivity(a)
                show()
            }
    }

    override fun onActivityStarted(a: Activity) = Unit
    override fun onActivityStopped(a: Activity) = Unit
    override fun onActivitySaveInstanceState(a: Activity, out: Bundle) = Unit
}
