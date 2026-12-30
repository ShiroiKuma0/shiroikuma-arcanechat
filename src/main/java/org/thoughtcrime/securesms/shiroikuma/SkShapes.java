package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

/**
 * shiroikuma fork: the fork's own shapes, built in code from the colour roles - no XML drawable
 * holds their colours. The rows of the chat list in their six styles, the panels of dialogs and
 * menus, the message bar's frame and the rings of its buttons, of the file chip and of the call
 * screen's controls.
 */
public final class SkShapes {
  private SkShapes() {}

  /** One state of a chat-list row: ground, an optional frame, an optional bar at its start. */
  private static Drawable rowState(
      Context c, @ColorInt int ground, @ColorInt int frame, boolean boxed, boolean bar) {
    float d = c.getResources().getDisplayMetrics().density;
    if (bar) {
      LayerDrawable layers =
          new LayerDrawable(new Drawable[] {new ColorDrawable(frame), new ColorDrawable(ground)});
      layers.setLayerInset(1, Math.round(4 * d), 0, 0, 0);
      return layers;
    }
    GradientDrawable g = new GradientDrawable();
    g.setColor(ground);
    if (boxed) {
      g.setCornerRadius(12 * d);
      g.setStroke(Math.max(1, Math.round(1.5f * d)), frame);
    }
    return g;
  }

  /**
   * The background of a chat-list row: {@code style} is one of the Prefs.CHATLIST_* values. Keeps
   * the tap ripple and the selected tint of multi-select.
   */
  @NonNull
  public static Drawable chatRow(@NonNull Context c, @NonNull String style, boolean pinned) {
    float d = c.getResources().getDisplayMetrics().density;
    boolean filled = "filled".equals(style);
    boolean boxed = filled || "cards".equals(style);
    boolean bar = "accentbar".equals(style);
    int base = SkRoles.get(c, SkRole.CARD_GROUND);
    int ground =
        pinned
            ? SkRoles.get(c, SkRole.PINNED_GROUND)
            : filled ? ColorUtils.compositeColors(SkRoles.get(c, SkRole.CARD_FILL), base) : base;
    int frame = SkRoles.get(c, SkRole.CARD_FRAME);
    int selected = ColorUtils.compositeColors(SkRoles.get(c, SkRole.SELECTION), ground);
    StateListDrawable states = new StateListDrawable();
    states.addState(
        new int[] {android.R.attr.state_selected}, rowState(c, selected, frame, boxed, bar));
    states.addState(new int[] {}, rowState(c, ground, frame, boxed, bar));
    GradientDrawable mask = new GradientDrawable();
    mask.setColor(Color.WHITE);
    if (boxed) mask.setCornerRadius(12 * d);
    return new RippleDrawable(ColorStateList.valueOf(SkRoles.alpha(frame, 0.3f)), states, mask);
  }

  private static int px(@NonNull Context c, float dp) {
    return Math.max(1, Math.round(dp * c.getResources().getDisplayMetrics().density));
  }

  /** A panel that stands free over the screen - a dialog, a menu: ground, 2 dp frame, 8 dp corners. */
  @NonNull
  public static Drawable panel(@NonNull Context c, @NonNull SkRole ground, @NonNull SkRole frame) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(SkRoles.get(c, ground));
    g.setStroke(px(c, 2), SkRoles.get(c, frame));
    g.setCornerRadius(px(c, 8));
    return g;
  }

  /** The message bar: its ground inside a 2 dp frame. */
  @NonNull
  public static Drawable composeBar(@NonNull Context c) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(SkRoles.get(c, SkRole.COMPOSE_GROUND));
    g.setStroke(px(c, 2), SkRoles.get(c, SkRole.COMPOSE_FRAME));
    return g;
  }

  /** A round button that is never filled: the ground inside a ring. */
  @NonNull
  public static Drawable ring(@ColorInt int ground, @ColorInt int ring, int widthPx) {
    GradientDrawable g = new GradientDrawable();
    g.setShape(GradientDrawable.OVAL);
    g.setColor(ground);
    g.setStroke(widthPx, ring);
    return g;
  }

  /** The send and attach button at the end of the message bar. */
  @NonNull
  public static Drawable sendButton(@NonNull Context c) {
    return ring(
        SkRoles.get(c, SkRole.COMPOSE_GROUND), SkRoles.get(c, SkRole.SEND_RING), px(c, 1.5f));
  }

  /** The chip a file's glyph sits in, inside a message. */
  @NonNull
  public static Drawable fileChip(@NonNull Context c) {
    return ring(SkRoles.get(c, SkRole.BACKGROUND), SkRoles.get(c, SkRole.DOC_ICON), px(c, 1.5f));
  }

  /**
   * A control of the call screen: outlined in {@code ringRole}, and filled in the accent while it is
   * on (selected) - only the call screens fill a button (白い熊, 2026-12-30).
   */
  @NonNull
  public static Drawable callControl(@NonNull Context c, @NonNull SkRole ringRole) {
    int ring = SkRoles.get(c, ringRole);
    int on = SkRoles.get(c, SkRole.CALL_ON_GROUND);
    StateListDrawable states = new StateListDrawable();
    states.addState(new int[] {android.R.attr.state_selected}, ring(on, on, 0));
    states.addState(new int[0], ring(SkRoles.get(c, SkRole.CALL_GROUND), ring, px(c, 1.5f)));
    return rippled(states, ring);
  }

  /** Answer, Decline and End: a filled round button. */
  @NonNull
  public static Drawable callDecision(@NonNull Context c, @NonNull SkRole role) {
    int color = SkRoles.get(c, role);
    return rippled(ring(color, color, 0), SkRoles.get(c, SkRole.CALL_HANDSET));
  }

  private static Drawable rippled(Drawable shape, @ColorInt int color) {
    GradientDrawable mask = new GradientDrawable();
    mask.setShape(GradientDrawable.OVAL);
    mask.setColor(Color.WHITE);
    return new RippleDrawable(ColorStateList.valueOf(SkRoles.alpha(color, 0.3f)), shape, mask);
  }
}
