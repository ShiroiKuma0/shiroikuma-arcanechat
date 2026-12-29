package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import org.thoughtcrime.securesms.ProfileAdapter;
import org.thoughtcrime.securesms.R;

/**
 * shiroikuma fork: the icons of list rows upstream draws itself - the action rows of a profile
 * and the rows of the profile switcher. Each icon is drawn in code ({@link SkIcons}), as tall as
 * the row's label, in the colour of what the row does.
 */
public final class SkRowIcons {
  private SkRowIcons() {}

  /** An action row of a profile: called after upstream has set the row's label. */
  public static void profile(@NonNull View row, int viewType) {
    try {
      TextView label = row.findViewById(R.id.label);
      if (label == null) return;
      Context c = row.getContext();
      SkIcons.Icon icon;
      SkIcons.Does does;
      boolean opens = true;
      switch (viewType) {
        case ProfileAdapter.ITEM_EMAIL: // a tap copies the address
          icon = SkIcons.Icon.MAIL;
          does = SkIcons.Does.SHARE;
          opens = false;
          break;
        case ProfileAdapter.ITEM_ALL_MEDIA_BUTTON:
          icon = SkIcons.Icon.IMAGE;
          does = SkIcons.Does.VIEW;
          break;
        case ProfileAdapter.ITEM_SEND_MESSAGE_BUTTON:
          icon = SkIcons.Icon.BUBBLE;
          does = SkIcons.Does.MESSAGE;
          break;
        default:
          return;
      }
      SkIcons.onLabel(
          label, icon, SkIcons.color(c, does), opens, SkRoles.get(c, SkRole.LIST_SECONDARY));
    } catch (Throwable ignore) {
    }
  }

  /** A muted chat's name in the chat list: the glyph before it, where upstream put a grey bitmap. */
  public static void muted(@NonNull TextView name, boolean muted) {
    if (!muted) return;
    try {
      Context c = name.getContext();
      Drawable[] d = name.getCompoundDrawables();
      Drawable glyph =
          SkIcons.drawable(c, SkIcons.Icon.MUTE, SkIcons.color(c, SkIcons.Does.BLOCK), 18f);
      name.setCompoundDrawables(glyph, d[1], d[2], d[3]);
    } catch (Throwable ignore) {
    }
  }

  /**
   * A row of the profile switcher: a person for a profile, the muted bell in place of it when the
   * profile is muted, a plus for the row that adds one.
   */
  public static void account(@NonNull TextView name, boolean adds, boolean muted) {
    try {
      Context c = name.getContext();
      SkIcons.Icon icon = adds ? SkIcons.Icon.ADD : muted ? SkIcons.Icon.MUTE : SkIcons.Icon.PERSON;
      SkIcons.Does does =
          adds ? SkIcons.Does.CONNECT : muted ? SkIcons.Does.BLOCK : SkIcons.Does.CONTACT;
      SkIcons.onLabel(name, icon, SkIcons.color(c, does), false, 0);
    } catch (Throwable ignore) {
    }
  }
}
