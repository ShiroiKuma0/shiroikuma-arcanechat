package org.thoughtcrime.securesms.shiroikuma

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.preferences.ChatBackgroundActivity
import org.thoughtcrime.securesms.qr.QrActivity

/** What the file dialog is open for. */
enum class SkFileMode { SAVE, OPEN, DIRECTORY }

/**
 * shiroikuma fork: the ways the app asks for a place on the disk - a file to save, files to open, a directory. Each gives
 * the intent of the app's own dialog ([SkFileDialogActivity]), which carries the intent of Android's picker with it for
 * the case that the access to all files is refused. The answer has the shape of Android's own picker - the address in the
 * data, several in the clip data -, or, where a path is wanted, is read with [picked]. Nothing else may open a picker.
 */
object SkFileChoice {
    internal const val MODE = "sk_mode"
    internal const val PURPOSE = "sk_purpose"
    internal const val ENDINGS = "sk_endings"
    internal const val SEVERAL = "sk_several"
    internal const val START = "sk_start"
    internal const val NAME = "sk_name"
    internal const val AS_CONTENT = "sk_as_content"
    internal const val SYSTEM = "sk_system"
    internal const val PATH = "sk_path"

    private fun intent(context: Context, mode: SkFileMode, purpose: Int, start: Uri?, system: Intent): Intent {
        if (Build.VERSION.SDK_INT >= 26 && !system.hasExtra(DocumentsContract.EXTRA_INITIAL_URI)) {
            SkFiles.begin(start)?.let { system.putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        }
        return Intent(context, SkFileDialogActivity::class.java)
            .putExtra(MODE, mode.name)
            .putExtra(PURPOSE, purpose)
            .putExtra(START, SkFiles.directory(start)?.path)
            .putExtra(SYSTEM, system)
    }

    private fun document(type: String, mimes: Array<String>?): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).apply { if (mimes != null) putExtra(Intent.EXTRA_MIME_TYPES, mimes) }

    /**
     * Files to be read as content, for a caller that spoke to Android's picker: [system] is what it asked there, and says
     * by its type and its extras which kinds are wanted and whether several may be taken.
     */
    @JvmStatic
    fun content(activity: Activity, system: Intent, requestPurpose: Int): Intent {
        val mimes = system.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList() ?: listOfNotNull(system.type)
        // the one place that is asked for by name is Android's Downloads
        val start = if (system.hasExtra(DocumentsContract.EXTRA_INITIAL_URI)) Uri.fromFile(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)) else null
        return intent(activity, SkFileMode.OPEN, if (requestPurpose != 0) requestPurpose else purpose(activity, system, mimes), start, system)
            .putExtra(ENDINGS, endings(mimes))
            .putExtra(SEVERAL, system.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
            .putExtra(AS_CONTENT, true)
    }

    private fun purpose(activity: Activity, system: Intent, mimes: List<String>): Int = when {
        activity is QrActivity -> R.string.sk_files_for_qr
        activity is ChatBackgroundActivity -> R.string.sk_files_for_wallpaper
        "application/x-tar" in mimes -> R.string.sk_files_for_import_profile
        mimes.any { it.startsWith("video/") } -> R.string.sk_files_for_gallery
        mimes.any { it.startsWith("image/") } -> R.string.sk_files_for_picture
        else -> R.string.sk_files_for_attachment
    }

    /** What a name must end in to be of one of the [mimes]; null where every file may be taken. */
    private fun endings(mimes: List<String>): Array<String>? {
        val all = LinkedHashSet<String>()
        for (mime in mimes) {
            when {
                mime.startsWith("image/") -> all += SkFoundKind.PICTURES.endings
                mime.startsWith("video/") -> all += SkFoundKind.VIDEOS.endings
                mime == "application/x-tar" -> all += "tar"
                else -> return null
            }
        }
        return all.toTypedArray()
    }

    /** One file of the app's own business; the answer is a path where the app's own dialog gave it. */
    @JvmStatic
    fun file(context: Context, purpose: Int, start: Uri?, endings: Array<String>, vararg mimes: String): Intent =
        intent(context, SkFileMode.OPEN, purpose, start, document("*/*", arrayOf(*mimes))).putExtra(ENDINGS, endings)

    @JvmStatic
    fun directory(context: Context, purpose: Int, start: Uri?): Intent =
        intent(context, SkFileMode.DIRECTORY, purpose, start, Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))

    @JvmStatic
    fun save(context: Context, purpose: Int, start: Uri?, name: String, mime: String): Intent =
        intent(
            context, SkFileMode.SAVE, purpose, start,
            Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name),
        ).putExtra(NAME, name)

    /** The place that was chosen: "file://..." from the app's own dialog, "content://..." from Android's picker. */
    @JvmStatic
    fun picked(answer: Intent?): Uri? = answer?.getStringExtra(PATH)?.let { Uri.fromFile(File(it)) } ?: answer?.data
}
