package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.Chronometer;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.TaskStackBuilder;
import androidx.core.graphics.Insets;
import androidx.core.telecom.CallEndpointCompat;
import com.b44t.messenger.DcChat;
import com.b44t.messenger.DcContact;
import com.b44t.messenger.DcContext;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import org.thoughtcrime.securesms.ConversationActivity;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.calls.CallActivity;
import org.thoughtcrime.securesms.calls.CallCoordinator;
import org.thoughtcrime.securesms.calls.CallViewModel;
import org.thoughtcrime.securesms.connect.DcHelper;
import org.thoughtcrime.securesms.contacts.avatars.ContactPhoto;
import org.thoughtcrime.securesms.mms.GlideApp;
import org.thoughtcrime.securesms.recipients.Recipient;
import org.thoughtcrime.securesms.util.FontUtil;
import org.thoughtcrime.securesms.util.Prefs;

/**
 * shiroikuma fork: what the call screen shows - the look shared with 白い熊 臨電話 (2026-12-30).
 * {@link CallActivity} keeps upstream's logic (permissions, video tracks, picture in picture) and
 * hands everything visible to this class: who the call is with, which app and which profile it is
 * in, what it is doing, and the round buttons ({@link SkCallButton}). Where each part stands is
 * {@link SkCallScreenLayout}'s. Every colour is a role, every font and size a setting.
 */
@RequiresApi(api = Build.VERSION_CODES.O)
public final class SkCallScreen {
  private static final String TAG = "SkCallScreen";
  private static final int MAX_PICTURE_PX = 2048;

  private final CallActivity activity;
  private final CallCoordinator coordinator;

  private final SkCallScreenLayout screen;
  private final ImageView poster;
  private final ImageView standIn;
  private final TextView name;
  private final TextView address;
  private final TextView account;
  private final TextView status;
  private final Chronometer time;
  private final TextView headerName;
  private final TextView headerStatus;
  private final Chronometer headerTime;
  private final View pipOrigin;
  private final View controls;
  private final View incoming;
  private final View active;
  private final View localVideo;

  public final SkCallButton silence;
  public final SkCallButton message;
  public final SkCallButton onSpeaker;
  public final SkCallButton withVideo;
  public final SkCallButton block;
  public final SkCallButton decline;
  public final SkCallButton answer;
  public final SkCallButton mute;
  public final SkCallButton speaker;
  public final SkCallButton video;
  public final SkCallButton more;
  public final SkCallButton end;

  private int accountId = -1;
  private int chatId = -1;
  private int contactId; // the one other party; 0 in a group
  private Insets insets = Insets.NONE;

  public SkCallScreen(@NonNull CallActivity activity) {
    this.activity = activity;
    this.coordinator = CallCoordinator.getInstance(activity);
    screen = activity.findViewById(R.id.sk_call_screen);
    poster = activity.findViewById(R.id.sk_poster);
    standIn = activity.findViewById(R.id.sk_picture_fallback);
    name = activity.findViewById(R.id.sk_call_name);
    address = activity.findViewById(R.id.sk_call_address);
    account = activity.findViewById(R.id.sk_call_account);
    status = activity.findViewById(R.id.sk_call_status);
    time = activity.findViewById(R.id.sk_call_time);
    headerName = activity.findViewById(R.id.sk_call_header_name);
    headerStatus = activity.findViewById(R.id.sk_call_header_status);
    headerTime = activity.findViewById(R.id.sk_call_header_time);
    pipOrigin = activity.findViewById(R.id.sk_call_pip_origin);
    controls = activity.findViewById(R.id.sk_call_controls);
    incoming = activity.findViewById(R.id.sk_call_incoming);
    active = activity.findViewById(R.id.sk_call_active);
    localVideo = activity.findViewById(R.id.local_video_container);

    silence = activity.findViewById(R.id.sk_call_silence);
    message = activity.findViewById(R.id.sk_call_message);
    onSpeaker = activity.findViewById(R.id.sk_call_on_speaker);
    withVideo = activity.findViewById(R.id.sk_call_with_video);
    block = activity.findViewById(R.id.sk_call_block);
    decline = activity.findViewById(R.id.sk_call_decline);
    answer = activity.findViewById(R.id.sk_call_answer);
    mute = activity.findViewById(R.id.sk_call_mute);
    speaker = activity.findViewById(R.id.sk_call_speaker);
    video = activity.findViewById(R.id.sk_call_video);
    more = activity.findViewById(R.id.sk_call_more);
    end = activity.findViewById(R.id.sk_call_end);

    style();
    screen.setOnArranged(this::placeLocalVideo);
    silence.setOnClickListener(
        v -> {
          coordinator.skSilence();
          showSilenced();
        });
    message.setOnClickListener(v -> declineWithMessage());
    block.setOnClickListener(v -> askBlock());
  }

  // ---- the look

  private int color(SkRole role) {
    return SkRoles.get(activity, role);
  }

  private void text(TextView view, SkRole role, @Nullable String font) {
    view.setTextColor(color(role));
    if (font != null) {
      FontUtil.apply(
          view,
          Prefs.getFontFamily(activity, font),
          Prefs.getFontWeight(activity, font),
          Prefs.getFontSize(activity, font));
    }
  }

  private void style() {
    int ground = color(SkRole.CALL_BACKGROUND);
    activity.findViewById(R.id.call_root_view).setBackgroundColor(ground);

    text(name, SkRole.CALL_TEXT, Prefs.FONT_CALL_NAME);
    text(address, SkRole.CALL_ADDRESS, Prefs.FONT_CALL_ADDRESS);
    text(account, SkRole.CALL_ACCOUNT, null);
    text(status, SkRole.CALL_STATUS, Prefs.FONT_CALL_STATUS);
    text(time, SkRole.CALL_STATUS, Prefs.FONT_CALL_STATUS);
    text(headerName, SkRole.CALL_TEXT, null);
    text(headerStatus, SkRole.CALL_STATUS, null);
    text(headerTime, SkRole.CALL_STATUS, null);
    // The name stands over the faded picture; a glow of the ground keeps it readable there.
    float glow = 5 * activity.getResources().getDisplayMetrics().density;
    for (TextView v : new TextView[] {name, address}) v.setShadowLayer(glow, 0, 0, ground);

    // The app the call is in: its own launcher icon, in its own colours.
    for (int id :
        new int[] {
          R.id.sk_call_origin_icon, R.id.sk_call_header_icon, R.id.sk_call_pip_origin_icon
        }) {
      ((ImageView) activity.findViewById(id))
          .setImageDrawable(
              activity.getApplicationInfo().loadIcon(activity.getPackageManager()));
    }
    for (int id : new int[] {R.id.sk_call_origin_name, R.id.sk_call_pip_origin_name}) {
      text(activity.findViewById(id), SkRole.CALL_ORIGIN, null);
    }
    pipOrigin.setBackgroundColor(ground);
  }

  /** The picture runs to the edges of the screen; the text and the buttons keep clear of them. */
  public void setInsets(@NonNull Insets value) {
    insets = value;
    screen.setPaddingInsets(value.top, value.bottom);
    int v = SkPills.dp(activity, 14);
    controls.setPadding(value.left, v, value.right, v + value.bottom);
    int h = SkPills.dp(activity, 16);
    activity
        .findViewById(R.id.sk_call_header)
        .setPadding(h + value.left, value.top + h / 2, h + value.right, h / 2);
  }

  private void placeLocalVideo() {
    int margin = SkPills.dp(activity, 16);
    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) localVideo.getLayoutParams();
    int top = margin + Math.max(insets.top, screen.getVideoTop());
    int end = margin + screen.getPaneWidth();
    if (lp.topMargin == top && lp.getMarginEnd() == end) return;
    lp.topMargin = top;
    lp.setMarginEnd(end);
    localVideo.setLayoutParams(lp);
  }

  /** Picture in picture: the video or the picture, and which app it belongs to. */
  public void setPip(boolean pip) {
    pipOrigin.setVisibility(pip ? View.VISIBLE : View.GONE);
    screen.setFullVideo(pip);
  }

  // ---- who the call is with

  public void setName(@Nullable String value) {
    CharSequence shown =
        value != null && !value.isEmpty() ? value : activity.getText(R.string.unknown);
    name.setText(shown);
    headerName.setText(shown);
    loadParty();
  }

  public void setStandIn(@Nullable Icon icon) {
    if (icon != null) standIn.setImageIcon(icon);
    else standIn.setImageDrawable(SkIcons.drawable(activity, SkIcons.Icon.PERSON, color(SkRole.CALL_GLYPH), 96f));
  }

  /** Address, profile and picture of the call at hand; once for each call. */
  public void loadParty() {
    int[] target = coordinator.skTarget();
    if (target == null || (target[0] == accountId && target[1] == chatId)) return;
    accountId = target[0];
    chatId = target[1];
    contactId = 0;
    poster.setImageDrawable(null);
    poster.setVisibility(View.INVISIBLE);
    standIn.setVisibility(View.VISIBLE);

    DcContext dc = DcHelper.getAccounts(activity).getAccount(accountId);
    DcChat chat = dc.getChat(chatId);
    String addr = null;
    if (!chat.isMultiUser()) {
      for (int id : dc.getChatContacts(chatId)) {
        if (id > DcContact.DC_CONTACT_ID_LAST_SPECIAL) {
          contactId = id;
          addr = dc.getContact(id).getAddr();
          break;
        }
      }
    }
    show(address, addr);
    String own = dc.getConfig("displayname");
    show(account, own != null && !own.isEmpty() ? own : dc.getConfig("addr"));
    block.setVisibility(contactId != 0 ? View.VISIBLE : View.GONE);
    loadPicture(chat, chatId);
  }

  private static void show(TextView view, @Nullable String value) {
    view.setText(value);
    view.setVisibility(value == null || value.isEmpty() ? View.GONE : View.VISIBLE);
  }

  /** The whole picture, never cropped; without one the round stand-in stays. */
  private void loadPicture(DcChat chat, int forChat) {
    Context app = activity.getApplicationContext();
    new Thread(
            () -> {
              try {
                ContactPhoto photo = new Recipient(app, chat).getContactPhoto(app);
                if (photo == null) return;
                Bitmap bitmap =
                    GlideApp.with(app)
                        .asBitmap()
                        .load(photo)
                        .downsample(DownsampleStrategy.CENTER_INSIDE)
                        .dontTransform()
                        .submit(MAX_PICTURE_PX, MAX_PICTURE_PX)
                        .get();
                activity.runOnUiThread(
                    () -> {
                      if (activity.isDestroyed() || chatId != forChat || bitmap == null) return;
                      poster.setImageBitmap(bitmap);
                      poster.setVisibility(View.VISIBLE);
                      standIn.setVisibility(View.INVISIBLE);
                      screen.requestLayout();
                    });
              } catch (Exception e) {
                Log.w(TAG, "No picture for the call screen", e);
              }
            },
            "sk-call-picture")
        .start();
  }

  // ---- what the call is doing

  public void showState(@NonNull CallViewModel.CallState state) {
    loadParty();
    boolean prompting = state == CallViewModel.CallState.PROMPTING_USER_ACCEPT;
    boolean connected = state == CallViewModel.CallState.CONNECTED;
    boolean running =
        connected
            || state == CallViewModel.CallState.RINGING
            || state == CallViewModel.CallState.CONNECTING
            || state == CallViewModel.CallState.RECONNECTING;
    incoming.setVisibility(prompting ? View.VISIBLE : View.GONE);
    active.setVisibility(running ? View.VISIBLE : View.GONE);
    if (prompting) {
      withVideo.setVisibility(coordinator.skOfferedVideo() ? View.VISIBLE : View.GONE);
      withVideo.setOn(coordinator.isStartsWithVideo());
      showSilenced();
    }

    int text = statusText(state);
    status.setText(text);
    headerStatus.setText(text);
    // The status becomes the running time: one or the other, never both.
    long since = coordinator.skConnectedAt();
    if (since == 0) since = SystemClock.elapsedRealtime();
    for (Chronometer c : new Chronometer[] {time, headerTime}) {
      c.setVisibility(connected ? View.VISIBLE : View.GONE);
      if (connected) {
        c.setBase(since);
        c.start();
      } else {
        c.stop();
      }
    }
    status.setVisibility(connected ? View.GONE : View.VISIBLE);
    headerStatus.setVisibility(connected ? View.GONE : View.VISIBLE);
  }

  private static int statusText(CallViewModel.CallState state) {
    switch (state) {
      case PROMPTING_USER_ACCEPT:
        return R.string.sk_call_state_incoming;
      case RINGING:
        return R.string.sk_call_state_ringing;
      case RECONNECTING:
        return R.string.sk_call_state_reconnecting;
      case ANSWERED_ELSEWHERE:
        return R.string.sk_call_state_elsewhere;
      case ENDED:
        return R.string.sk_call_state_ended;
      case ERROR:
        return R.string.sk_call_state_failed;
      default:
        return R.string.sk_call_state_connecting;
    }
  }

  private void showSilenced() {
    boolean silenced = coordinator.skIsSilenced();
    silence.setVisibility(silenced || coordinator.skIsRinging() ? View.VISIBLE : View.GONE);
    silence.setOn(silenced);
    silence.setText(
        activity.getText(silenced ? R.string.sk_call_silenced : R.string.sk_call_silence));
  }

  public void setMicrophone(boolean enabled) {
    mute.setLook(
        enabled ? R.drawable.sk_call_mic : R.drawable.sk_call_mic_off,
        enabled ? R.string.sk_call_mute : R.string.sk_call_muted);
    mute.setOn(!enabled);
  }

  public void setEndpoint(@Nullable CallEndpointCompat endpoint) {
    int type = endpoint == null ? CallEndpointCompat.TYPE_EARPIECE : endpoint.getType();
    if (type == CallEndpointCompat.TYPE_BLUETOOTH) {
      speaker.setLook(R.drawable.sk_call_bluetooth, R.string.sk_call_bluetooth);
    } else if (type == CallEndpointCompat.TYPE_WIRED_HEADSET) {
      speaker.setLook(R.drawable.sk_call_headset, R.string.sk_call_headset);
    } else {
      speaker.setLook(R.drawable.sk_call_speaker, R.string.sk_call_speaker);
    }
    speaker.setOn(
        type == CallEndpointCompat.TYPE_SPEAKER
            || type == CallEndpointCompat.TYPE_BLUETOOTH
            || type == CallEndpointCompat.TYPE_WIRED_HEADSET);
  }

  // ---- what is behind the buttons

  /**
   * The call screen has upstream's Material 3 theme; a menu and a dialog of ours need the app's
   * own one, with the pills.
   */
  private Context themed() {
    ContextThemeWrapper c = new ContextThemeWrapper(activity, R.style.TextSecure_DarkTheme);
    c.getTheme().applyStyle(R.style.ThemeOverlay_Sk, true);
    return c;
  }

  public void showMore(@NonNull Runnable switchCamera, @NonNull Runnable audioOutput) {
    SkPopupMenu menu = new SkPopupMenu(themed(), more);
    if (video.isOn()) {
      menu.getMenu().add(0, R.id.sk_menu_call_camera, 0, R.string.sk_call_switch_camera);
    }
    menu.getMenu().add(0, R.id.sk_menu_call_output, 1, R.string.sk_call_audio_output);
    menu.getMenu().add(0, R.id.sk_menu_call_chat, 2, R.string.sk_call_open_chat);
    menu.setOnMenuItemClickListener(
        item -> {
          int id = item.getItemId();
          if (id == R.id.sk_menu_call_camera) switchCamera.run();
          else if (id == R.id.sk_menu_call_output) audioOutput.run();
          else if (id == R.id.sk_menu_call_chat) {
            activity.skEnterPip();
            openChat();
          }
          return true;
        });
    menu.show();
  }

  private void openChat() {
    if (chatId <= 0) return;
    Intent open = new Intent(activity, ConversationActivity.class);
    open.putExtra(ConversationActivity.ACCOUNT_ID_EXTRA, accountId);
    open.putExtra(ConversationActivity.CHAT_ID_EXTRA, chatId);
    // From the application: a task of its own, not on top of the call's.
    TaskStackBuilder.create(activity.getApplicationContext())
        .addNextIntentWithParentStack(open)
        .startActivities();
  }

  /** Message: the call is declined and the conversation opens, to say something back. */
  private void declineWithMessage() {
    openChat();
    decline();
  }

  private void decline() {
    coordinator.endCall(false);
    activity.finish();
  }

  /** Block: quiet at once, then the question; the call is declined only with a yes. */
  private void askBlock() {
    if (contactId == 0) return;
    coordinator.skSilence();
    showSilenced();
    int acc = accountId;
    int who = contactId;
    AlertDialog dialog =
        new AlertDialog.Builder(themed())
            .setTitle(name.getText())
            .setMessage(R.string.ask_block_contact)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(
                R.string.sk_call_block,
                (d, w) -> {
                  DcHelper.getAccounts(activity).getAccount(acc).blockContact(who, 1);
                  decline();
                })
            .create();
    dialog.show();
  }
}
