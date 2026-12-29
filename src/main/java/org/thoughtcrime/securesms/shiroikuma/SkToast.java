package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.content.res.Resources;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;

/**
 * shiroikuma fork: the app's toasts in their own colour roles - a pill with a ground, a frame and
 * a text colour, in place of the system's grey one.
 *
 * <p>No call site names this class in the sources. The build rewrites every {@code
 * Toast.makeText(...)} of the app's own code to the method of the same shape here (the
 * {@code SkToastRewire} pass at the end of {@code build.gradle}), so upstream's files stay as
 * upstream wrote them and a toast upstream adds later is covered by itself.
 *
 * <p>A toast with a view of its own is shown by the system only while the app is in front. From
 * the background - a service, a receiver - the system's own toast is used, as before.
 */
public final class SkToast {
  private SkToast() {}

  @NonNull
  public static Toast makeText(Context context, CharSequence text, int duration) {
    try {
      if (context != null && SkScreenState.inFront()) {
        float d = context.getResources().getDisplayMetrics().density;
        TextView label = new TextView(context);
        label.setId(android.R.id.message); // Toast.setText looks for it
        label.setText(text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        label.setTextColor(SkRoles.get(context, SkRole.TOAST_TEXT));
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(6);
        int h = Math.round(20 * d), v = Math.round(10 * d);
        label.setPadding(h, v, h, v);
        label.setBackground(
            SkPills.frame(
                context,
                SkPills.REGULAR_DP,
                SkRoles.get(context, SkRole.TOAST_FRAME),
                SkRoles.get(context, SkRole.TOAST_GROUND)));
        Toast toast = new Toast(context);
        toast.setView(label);
        toast.setDuration(duration);
        return toast;
      }
    } catch (Throwable ignore) {
    }
    return Toast.makeText(context, text, duration);
  }

  @NonNull
  public static Toast makeText(Context context, int resId, int duration)
      throws Resources.NotFoundException {
    return makeText(context, context.getResources().getText(resId), duration);
  }
}
