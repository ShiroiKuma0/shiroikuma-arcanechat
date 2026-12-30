package org.thoughtcrime.securesms.calls;

import android.os.Build;
import androidx.annotation.RequiresApi;
import androidx.core.telecom.CallControlScope;

@RequiresApi(api = Build.VERSION_CODES.O)
final class CallSession {
  final int accId;
  Integer callId;
  Integer chatId;
  final boolean isIncoming;
  boolean startsWithVideo;
  String offerSdp;
  boolean answerInProgress;
  boolean hasNotifiedBackend;
  volatile String cachedIceServersJson;

  CallControlScope callControlScope;
  Runnable endpointTask;

  // shiroikuma fork: what the call screen needs to know
  boolean skOfferedVideo;
  boolean skRinging; // a notification of ours is ringing for it
  boolean skSilenced;
  boolean skOnSpeaker; // answered with "On speaker"
  volatile long skConnectedAt; // elapsedRealtime of the first connection; 0 before

  CallSession(int accId, Integer callId, boolean isIncoming) {
    this.accId = accId;
    this.callId = callId;
    this.isIncoming = isIncoming;
  }

  boolean matches(int accId, int callId) {
    return this.accId == accId && this.callId != null && this.callId == callId;
  }
}
