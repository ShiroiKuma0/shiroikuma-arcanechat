package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.util.FontUtil;
import org.thoughtcrime.securesms.util.Prefs;

/**
 * shiroikuma fork: one round, labelled button of the call screen. A control is outlined, and
 * filled in the accent while it is ON; Answer is filled green, Decline and End red - the call
 * screens are the one place where a button is filled (白い熊, 2026-12-30). Colours, sizes and the
 * label's font are the settings of the section "Call screen" of the UI page.
 */
public class SkCallButton extends LinearLayout {
  private static final int CONTROL = 0;
  private static final int SMALL = 1;
  private static final int BLOCK = 2;
  private static final int ANSWER = 3;
  private static final int END = 4;

  private final int kind;
  private final AppCompatImageButton round;
  private final AppCompatTextView label;
  private boolean on;

  public SkCallButton(@NonNull Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    setOrientation(VERTICAL);
    setGravity(Gravity.CENTER_HORIZONTAL);

    TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.SkCallButton);
    kind = a.getInt(R.styleable.SkCallButton_skCallKind, CONTROL);
    int icon = a.getResourceId(R.styleable.SkCallButton_skCallIcon, 0);
    CharSequence text = a.getText(R.styleable.SkCallButton_skCallLabel);
    a.recycle();

    int size = SkPills.dp(context, Prefs.getCallSize(context, sizeKey()));
    int pad = size * 27 / 100;
    round = new AppCompatImageButton(context);
    round.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
    round.setBackground(background());
    round.setPadding(pad, pad, pad, pad);
    round.setStateListAnimator(null);
    addView(round, new LayoutParams(size, size));

    int max = Prefs.getFontSize(context, Prefs.FONT_CALL_LABEL);
    if (max <= 0) max = 16;
    max = Math.max(max, 10);
    label = new AppCompatTextView(context);
    label.setTypeface(Typeface.DEFAULT_BOLD);
    FontUtil.apply(
        label,
        Prefs.getFontFamily(context, Prefs.FONT_CALL_LABEL),
        Prefs.getFontWeight(context, Prefs.FONT_CALL_LABEL),
        0);
    label.setTextColor(SkRoles.get(context, SkRole.CALL_LABEL));
    label.setGravity(Gravity.CENTER);
    label.setMaxLines(1);
    label.setEllipsize(TextUtils.TruncateAt.END);
    label.setIncludeFontPadding(false);
    label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
        label, 9, max, 1, TypedValue.COMPLEX_UNIT_SP);
    LayoutParams lp =
        new LayoutParams(
            LayoutParams.MATCH_PARENT, SkPills.dp(context, Math.max(22, max * 22 / 16f)));
    lp.topMargin = SkPills.dp(context, 4);
    addView(label, lp);

    if (icon != 0) round.setImageResource(icon);
    if (text != null) setText(text);
    tint();
  }

  @NonNull
  private String sizeKey() {
    if (kind == ANSWER || kind == END) return Prefs.CALL_SIZE_DECISION;
    return kind == CONTROL ? Prefs.CALL_SIZE_CONTROL : Prefs.CALL_SIZE_SMALL;
  }

  private android.graphics.drawable.Drawable background() {
    Context c = getContext();
    switch (kind) {
      case ANSWER:
        return SkShapes.callDecision(c, SkRole.CALL_ANSWER);
      case END:
        return SkShapes.callDecision(c, SkRole.CALL_DECLINE);
      case BLOCK:
        return SkShapes.callControl(c, SkRole.CALL_BLOCK);
      default:
        return SkShapes.callControl(c, SkRole.CALL_RING);
    }
  }

  private void tint() {
    SkRole role;
    if (kind == ANSWER || kind == END) role = SkRole.CALL_HANDSET;
    else if (on) role = SkRole.CALL_ON_GLYPH;
    else role = kind == BLOCK ? SkRole.CALL_BLOCK : SkRole.CALL_GLYPH;
    round.setImageTintList(ColorStateList.valueOf(SkRoles.get(getContext(), role)));
  }

  public void setText(@NonNull CharSequence text) {
    label.setText(text);
    round.setContentDescription(text);
  }

  public void setLook(@DrawableRes int icon, @StringRes int text) {
    round.setImageResource(icon);
    setText(getContext().getText(text));
  }

  /** On is filled in the accent with an icon in the ground's colour; off is outlined. */
  public void setOn(boolean value) {
    on = value;
    round.setSelected(value);
    ViewCompat.setStateDescription(
        round, getContext().getString(value ? R.string.on : R.string.off));
    tint();
  }

  public boolean isOn() {
    return on;
  }

  /** The round part is what is pressed; the label is not. */
  @Override
  public void setOnClickListener(@Nullable OnClickListener l) {
    round.setOnClickListener(l);
  }

  @Override
  public void setOnLongClickListener(@Nullable OnLongClickListener l) {
    round.setOnLongClickListener(l);
  }
}
