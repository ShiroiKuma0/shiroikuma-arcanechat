package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.util.AttributeSet;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.xmlpull.v1.XmlPullParser;

/**
 * shiroikuma fork: the two panels a theme names - the window of a dialog and the window of a
 * menu. The platform builds them from the theme before any code of ours runs, so they cannot be
 * set on a view; instead each is a drawable class of its own, named by a one-line stub in
 * {@code drawable-v24/} ({@code <drawable class="...">}, which Android 7 and later can read), and
 * draws itself from the colour roles ({@link SkShapes#panel}). Below Android 7 the file of the
 * same name in {@code drawable/} stands in, an XML shape that names the role resources.
 *
 * <p>Kept by name: nothing but a resource file refers to these classes. Never cached: without a
 * constant state the platform builds a new one each time, so a changed role shows in the next
 * dialog.
 */
public final class SkPanels {
  private SkPanels() {}

  private static Drawable[] layers(@NonNull SkRole ground, @NonNull SkRole frame) {
    Context c = SkPalette.app();
    return c == null ? new Drawable[0] : new Drawable[] {SkShapes.panel(c, ground, frame)};
  }

  private abstract static class Panel extends LayerDrawable {
    Panel(@NonNull SkRole ground, @NonNull SkRole frame) {
      super(layers(ground, frame));
    }

    @Override
    public void inflate(
        @NonNull Resources r,
        @NonNull XmlPullParser parser,
        @NonNull AttributeSet attrs,
        @Nullable Resources.Theme theme) {
      // The stub has no attributes and no children: the shape was built in the constructor.
    }

    @Nullable
    @Override
    public ConstantState getConstantState() {
      return null;
    }

    @NonNull
    @Override
    public Drawable mutate() {
      return this;
    }
  }

  /** {@code drawable-v24/sk_dialog_panel.xml}. */
  @Keep
  public static final class Dialog extends Panel {
    public Dialog() {
      super(SkRole.DIALOG_GROUND, SkRole.DIALOG_FRAME);
    }
  }

  /** {@code drawable-v24/sk_menu_panel.xml}. */
  @Keep
  public static final class Menu extends Panel {
    public Menu() {
      super(SkRole.MENU_GROUND, SkRole.MENU_FRAME);
    }
  }
}
