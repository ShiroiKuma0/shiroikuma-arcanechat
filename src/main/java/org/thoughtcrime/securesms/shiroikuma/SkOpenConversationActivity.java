package org.thoughtcrime.securesms.shiroikuma;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.core.app.TaskStackBuilder;
import com.b44t.messenger.DcAccounts;
import com.b44t.messenger.DcChat;
import com.b44t.messenger.DcContext;
import org.thoughtcrime.securesms.ConversationActivity;
import org.thoughtcrime.securesms.ConversationListActivity;
import org.thoughtcrime.securesms.connect.DcHelper;

/**
 * shiroikuma fork: opens one conversation from its link, {@code
 * shiroikuma-arcanechat://conversation/<profile>/<chat>} - the link {@link SkScreenState} gives
 * for a screenshot, and the way a filed picture leads back to its conversation.
 *
 * <p>It only OPENS: it reads two numbers, shows that conversation exactly as a tap on its
 * notification would (switching the profile where needed), and can send, change or reveal nothing.
 * It has no screen of its own. A link whose profile or chat is gone - after a restore, or once the
 * chat was deleted - opens the chat list, as does anything that is not such a link.
 */
public class SkOpenConversationActivity extends Activity {

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    try {
      int[] target = SkScreenState.parse(getIntent() == null ? null : getIntent().getData());
      if (target != null && exists(target[0], target[1])) {
        Intent open = new Intent(this, ConversationActivity.class);
        open.putExtra(ConversationActivity.ACCOUNT_ID_EXTRA, target[0]);
        open.putExtra(ConversationActivity.CHAT_ID_EXTRA, target[1]);
        TaskStackBuilder.create(this).addNextIntentWithParentStack(open).startActivities();
      } else {
        openList();
      }
    } catch (Throwable t) {
      try {
        openList();
      } catch (Throwable ignored) {
      }
    }
    finish();
  }

  private boolean exists(int accountId, int chatId) {
    DcAccounts accounts = DcHelper.getAccounts(this);
    boolean known = false;
    for (int id : accounts.getAll()) known |= id == accountId;
    if (!known) return false;
    DcContext dc = accounts.getAccount(accountId);
    if (dc == null || dc.isConfigured() != 1) return false;
    DcChat chat = dc.getChat(chatId);
    return chat != null && chat.getId() == chatId;
  }

  private void openList() {
    Intent list = new Intent(this, ConversationListActivity.class);
    list.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    startActivity(list);
  }
}
