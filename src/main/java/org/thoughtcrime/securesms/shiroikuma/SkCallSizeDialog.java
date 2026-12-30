package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.util.Prefs;

/** shiroikuma fork: the size of one kind of round button of the call screen, by a slider. */
public final class SkCallSizeDialog {
  private SkCallSizeDialog() {}

  public static void show(
      @NonNull Context context,
      @NonNull String title,
      @NonNull String key,
      @NonNull Runnable changed) {
    LinearLayout root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    int pad = SkPills.dp(context, 20);
    root.setPadding(pad, pad, pad, pad);

    TextView value = new TextView(context);
    value.setGravity(Gravity.CENTER);
    value.setTextSize(18);
    value.setTextColor(SkRoles.get(context, SkRole.DIALOG_TEXT));
    root.addView(value);

    SeekBar seek = new SeekBar(context);
    seek.setMax(Prefs.getCallSizeMax(key) - Prefs.CALL_SIZE_MIN);
    seek.setProgress(Prefs.getCallSize(context, key) - Prefs.CALL_SIZE_MIN);
    root.addView(seek);

    value.setText((seek.getProgress() + Prefs.CALL_SIZE_MIN) + " dp");
    seek.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          @Override
          public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
            value.setText((progress + Prefs.CALL_SIZE_MIN) + " dp");
          }

          @Override
          public void onStartTrackingTouch(SeekBar s) {}

          @Override
          public void onStopTrackingTouch(SeekBar s) {}
        });

    new AlertDialog.Builder(context)
        .setTitle(title)
        .setView(root)
        .setPositiveButton(
            android.R.string.ok,
            (d, w) -> {
              Prefs.setCallSize(context, key, seek.getProgress() + Prefs.CALL_SIZE_MIN);
              changed.run();
            })
        .setNeutralButton(
            R.string.reset,
            (d, w) -> {
              Prefs.setCallSize(context, key, Prefs.getCallSizeDefault(key));
              changed.run();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }
}
