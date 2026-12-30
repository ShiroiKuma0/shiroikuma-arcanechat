package org.thoughtcrime.securesms.shiroikuma;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.b44t.messenger.DcChat;
import com.b44t.messenger.DcContact;
import com.b44t.messenger.DcContext;
import java.lang.ref.WeakReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.thoughtcrime.securesms.ConversationActivity;
import org.thoughtcrime.securesms.automation.ProtectedContacts;
import org.thoughtcrime.securesms.connect.DcHelper;

/**
 * shiroikuma fork: the {@code screen_state} automation method - which conversation is on the
 * screen, as a link that opens it again.
 *
 * <p>白い熊 自由作業盤 asks the app in front at the moment of a screenshot; the answer is kept with
 * the picture. For a conversation that is its name, as the title bar shows it, and the link
 * {@code shiroikuma-arcanechat://conversation/<profile>/<chat>}, which {@link
 * SkOpenConversationActivity} opens. <b>Never a word of a message</b>, no address, no member: the
 * two numbers in the link are the ones this app keeps for the profile and the chat, and mean
 * nothing outside this installation.
 *
 * <p>It answers from what is on the screen now and starts nothing. With the chat list, the
 * settings, a profile or a call in front the answer is {@code ERROR:no conversation on the
 * screen}, which the caller reads as "no link". A conversation with a protected contact - alone or
 * as a member of a group - answers {@code private=true} and nothing else.
 *
 * <p>{@code call()} arrives on a binder thread. The screen is read on the main thread, and the
 * binder thread waits at most {@link #TIMEOUT_MS} ms before it answers {@code ERROR:busy}.
 */
public final class SkScreenState {
  private SkScreenState() {}

  public static final String METHOD = "screen_state";

  /** The link: {@code shiroikuma-arcanechat://conversation/<profile>/<chat>}. */
  public static final String SCHEME = "shiroikuma-arcanechat";

  public static final String HOST = "conversation";

  private static final long TIMEOUT_MS = 1500;

  /** The activity in front; written on the main thread only. */
  @Nullable private static volatile WeakReference<Activity> resumed;

  /** Whether one of the app's own screens is in front right now. */
  public static boolean inFront() {
    WeakReference<Activity> r = resumed;
    return r != null && r.get() != null;
  }

  /** Called once from the application: remembers which activity is in front. */
  public static void install(@NonNull Application app) {
    app.registerActivityLifecycleCallbacks(
        new Application.ActivityLifecycleCallbacks() {
          @Override
          public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}

          @Override
          public void onActivityStarted(@NonNull Activity a) {}

          @Override
          public void onActivityResumed(@NonNull Activity a) {
            resumed = new WeakReference<>(a);
          }

          @Override
          public void onActivityPaused(@NonNull Activity a) {
            if (resumed != null && resumed.get() == a) resumed = null;
          }

          @Override
          public void onActivityStopped(@NonNull Activity a) {}

          @Override
          public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {}

          @Override
          public void onActivityDestroyed(@NonNull Activity a) {}
        });
  }

  /** The answer to {@code screen_state}. Runs on the binder thread. */
  @NonNull
  public static Bundle call(@NonNull final Context context) {
    final AtomicReference<Bundle> answer = new AtomicReference<>();
    final CountDownLatch done = new CountDownLatch(1);
    new Handler(Looper.getMainLooper())
        .post(
            () -> {
              try {
                answer.set(read(context.getApplicationContext()));
              } catch (Throwable t) {
                answer.set(error(t.getClass().getSimpleName()));
              }
              done.countDown();
            });
    try {
      if (!done.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) return error("busy");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return error("interrupted");
    }
    Bundle bundle = answer.get();
    return bundle != null ? bundle : error("no answer");
  }

  /** Main thread. */
  @NonNull
  private static Bundle read(@NonNull Context context) {
    Activity front = resumed == null ? null : resumed.get();
    if (!(front instanceof ConversationActivity) || front.isFinishing()) {
      return error("no conversation on the screen");
    }
    int chatId = front.getIntent().getIntExtra(ConversationActivity.CHAT_ID_EXTRA, -1);
    DcContext dc = DcHelper.getContext(context); // the profile whose conversation is in front
    DcChat chat = chatId > DcChat.DC_CHAT_ID_LAST_SPECIAL ? dc.getChat(chatId) : null;
    if (chat == null || chat.getId() != chatId) return error("no conversation on the screen");

    if (isProtected(context, dc, chatId)) {
      Bundle bundle = new Bundle();
      bundle.putString("result", "OK");
      bundle.putString("private", "true");
      return bundle;
    }

    String title = chat.getName();
    Bundle bundle = new Bundle();
    bundle.putString("result", "OK");
    bundle.putString("kind", "conversation");
    bundle.putString("title", title == null ? "" : title.trim());
    bundle.putString("url", link(dc.getAccountId(), chatId));
    return bundle;
  }

  /** Whether a protected contact is in this conversation; a failure counts as "not protected". */
  private static boolean isProtected(@NonNull Context context, @NonNull DcContext dc, int chatId) {
    try {
      if (ProtectedContacts.isEmpty(context)) return false;
      for (int contactId : dc.getChatContacts(chatId)) {
        if (contactId == DcContact.DC_CONTACT_ID_SELF) continue;
        if (ProtectedContacts.isProtected(context, dc.getContact(contactId))) return true;
      }
    } catch (Throwable ignored) {
    }
    return false;
  }

  @NonNull
  public static String link(int accountId, int chatId) {
    return SCHEME + "://" + HOST + "/" + accountId + "/" + chatId;
  }

  /** The profile and the chat a link names, or null when it is not one of ours. */
  @Nullable
  public static int[] parse(@Nullable Uri uri) {
    if (uri == null || !SCHEME.equals(uri.getScheme()) || !HOST.equals(uri.getHost())) return null;
    java.util.List<String> parts = uri.getPathSegments();
    if (parts.size() != 2) return null;
    try {
      int accountId = Integer.parseInt(parts.get(0));
      int chatId = Integer.parseInt(parts.get(1));
      return accountId > 0 && chatId > DcChat.DC_CHAT_ID_LAST_SPECIAL
          ? new int[] {accountId, chatId}
          : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  @NonNull
  private static Bundle error(@NonNull String why) {
    Bundle bundle = new Bundle();
    bundle.putString("result", "ERROR:" + why);
    return bundle;
  }
}
