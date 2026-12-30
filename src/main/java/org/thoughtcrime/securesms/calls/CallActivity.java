package org.thoughtcrime.securesms.calls;

import android.Manifest;
import android.app.KeyguardManager;
import android.app.PictureInPictureParams;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.util.Rational;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.telecom.CallEndpointCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModelProvider;
import java.util.ArrayList;
import java.util.List;
import org.thoughtcrime.securesms.BuildConfig;
import org.thoughtcrime.securesms.EglUtils;
import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.permissions.LocalNetworkPermission;
import org.thoughtcrime.securesms.shiroikuma.SkCallScreen;
import org.thoughtcrime.securesms.util.Prefs;
import org.webrtc.RendererCommon;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoTrack;

/** Full-screen call activity for VoIP calls */
@RequiresApi(api = Build.VERSION_CODES.O)
public class CallActivity extends AppCompatActivity {

  private static final String TAG = "CallActivity";
  private static final int MIC_PERMISSION_REQUEST_CODE = 1001;
  private static final int CAMERA_PERMISSION_REQUEST_CODE = 1002;
  private static final int CAMERA_MID_CALL_PERMISSION_REQUEST_CODE = 1003;
  private static final int LOCAL_NETWORK_PERMISSION_REQUEST_CODE = 1004;

  public static final String ACTION_ANSWER_CALL = BuildConfig.APPLICATION_ID + ".ANSWER_CALL";
  public static final String ACTION_DECLINE_CALL = BuildConfig.APPLICATION_ID + ".DECLINE_CALL";
  public static final String ACTION_HANGUP_CALL = BuildConfig.APPLICATION_ID + ".HANGUP_CALL";
  public static final String ACTION_CALL_BACK = BuildConfig.APPLICATION_ID + ".CALL_BACK";
  public static final String EXTRA_STARTS_WITH_VIDEO = "starts_with_video";

  // Views

  private CallViewModel viewModel;

  private SurfaceViewRenderer localVideoView;
  private SurfaceViewRenderer remoteVideoView;

  // shiroikuma fork: everything visible of the screen - who, what, and the round buttons
  private SkCallScreen screen;
  private CardView localVideoContainer;

  /** shiroikuma fork: whether the call screen is up; see CallCoordinator.skRaiseScreen. */
  private static volatile boolean skShown;

  static boolean skIsShown() {
    return skShown;
  }

  private final MediatorLiveData<Boolean> videoConfigChanged = new MediatorLiveData<>();

  // Misc

  private PowerManager.WakeLock proximityWakeLock;

  // States
  private boolean awaitingPermissionResult = false;
  private boolean pausedWhileAwaitingPermission = false;
  private boolean intentHandled = false;
  private boolean doNotAutoFinish = false;
  private boolean localNetworkAsked = false;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    // Destructive actions need nothing
    String action = getIntent() != null ? getIntent().getAction() : null;
    if (ACTION_DECLINE_CALL.equals(action) || ACTION_HANGUP_CALL.equals(action)) {
      Log.d(TAG, "Handling " + action + " action from notification");
      CallCoordinator.getInstance(getApplication()).endCall(false);
      finish();
      return;
    }

    // shiroikuma fork: this activity is not a BaseActionBarActivity, so DynamicTheme never runs
    // for it and ?attr/colorAccent would resolve to the Material3 default. Layer the chosen accent
    // preset on before inflating, so the call controls are yellow (or whatever accent is set).
    org.thoughtcrime.securesms.shiroikuma.SkPalette.apply(this);
    getTheme().applyStyle(R.style.ThemeOverlay_Sk_Colors, true);

    setContentView(R.layout.activity_call);

    setupWindowFlags();

    setVolumeControlStream(AudioManager.STREAM_VOICE_CALL);

    initializeViews();

    setupInsets();

    initializeProximityWakeLock();

    // PiP listener
    addOnPictureInPictureModeChangedListener(
        pipModeInfo -> {
          screen.setPip(pipModeInfo.isInPictureInPictureMode());

          layoutVideos();
          updateProximityWakeLock();
        });

    initializeViewModel();

    // Intent handling needs permissions
    if (!hasMicrophonePermission()) {
      awaitingPermissionResult = true;
      ActivityCompat.requestPermissions(
          this, new String[] {Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION_REQUEST_CODE);
      return;
    }

    if (shouldRequestCameraPermission()) {
      awaitingPermissionResult = true;
      ActivityCompat.requestPermissions(
          this, new String[] {Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
      return;
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
        && maybeAskLocalNetworkPermission()) {
      return;
    }

    handleIntents(getIntent());
    intentHandled = true;
  }

  private void handleIntents(Intent intent) {
    if (intent == null) {
      return;
    }

    CallCoordinator coordinator = CallCoordinator.getInstance(getApplication());

    String action = intent.getAction();
    Log.d(TAG, "handleIntents: action=" + action);

    if (ACTION_DECLINE_CALL.equals(action) || ACTION_HANGUP_CALL.equals(action)) {
      Log.d(TAG, "Handling " + action + " action");
      if (viewModel != null) {
        viewModel.endCall();
      } else {
        coordinator.endCall(false);
      }
      finish();
      return;
    }

    if (viewModel == null) {
      return;
    }

    if (!coordinator.hasActiveCall()) {
      Log.e(TAG, "No active call exists, cannot proceed");
      finish();
      return;
    }

    if (ACTION_ANSWER_CALL.equals(action)) {
      Log.d(TAG, "Handling ANSWER_CALL action from notification");
      viewModel.handleNotificationAnswer();
      return;
    }

    if (coordinator.hasOngoingCall()) {
      Log.d(TAG, "Resuming existing call");
    } else if (!coordinator.isIncomingCall()) {
      Log.d(TAG, "Starting outgoing call");
      coordinator.ensureServiceStarted();
      viewModel.startOutgoingCallWhenReady();
    } else if (coordinator.isAnswerInProgress()) {
      if (!hasMicrophonePermission()) {
        Log.d(TAG, "Headset answered but mic permission missing");
        awaitingPermissionResult = true;
        ActivityCompat.requestPermissions(
            this, new String[] {Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION_REQUEST_CODE);
        return;
      }
      Log.d(TAG, "Completing answer after permission grant");
      coordinator.answerAfterPermissions();
    }
  }

  private void setupInsets() {
    View rootView = findViewById(R.id.call_root_view);

    ViewCompat.setOnApplyWindowInsetsListener(
        rootView,
        (v, windowInsets) -> {
          screen.setInsets(windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()));

          return windowInsets;
        });
  }

  private void setupWindowFlags() {
    WindowCompat.enableEdgeToEdge(getWindow());

    // Show when locked
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true);
      setTurnScreenOn(true);

      KeyguardManager keyguardManager =
          (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
      if (keyguardManager != null) {
        keyguardManager.requestDismissKeyguard(this, null);
      }
    } else {
      getWindow()
          .addFlags(
              WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                  | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                  | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
    }

    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    // Control status bar icon colors
    WindowInsetsControllerCompat controller =
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    controller.setAppearanceLightStatusBars(false);
    controller.setAppearanceLightNavigationBars(false);
  }

  private void initializeProximityWakeLock() {
    PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);

    if (powerManager == null) {
      Log.w(TAG, "PowerManager not available");
      return;
    }

    if (powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
      proximityWakeLock =
          powerManager.newWakeLock(
              PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "DeltaChat:ProximityLock");
      proximityWakeLock.setReferenceCounted(false);
      Log.d(TAG, "Proximity wake lock initialized");
    } else {
      Log.w(TAG, "Proximity wake lock not supported on this device");
    }
  }

  private void initializeViews() {
    localVideoContainer = findViewById(R.id.local_video_container);
    localVideoView = findViewById(R.id.local_video_view);
    remoteVideoView = findViewById(R.id.remote_video_view);
    screen = new SkCallScreen(this);

    initializeVideoRenderers();
    setupButtonListeners();
  }

  private void initializeVideoRenderers() {
    // Local video (the small one)
    localVideoView.init(EglUtils.getEglBase().getEglBaseContext(), null);
    localVideoView.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT);
    localVideoView.setZOrderMediaOverlay(true);
    localVideoView.setEnableHardwareScaler(true);

    // Remote video (full screen one)
    remoteVideoView.init(EglUtils.getEglBase().getEglBaseContext(), null);
    remoteVideoView.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
    remoteVideoView.setEnableHardwareScaler(true);

    Log.d(TAG, "Video renderers initialized");
  }

  private void setupButtonListeners() {
    screen.answer.setOnClickListener(
        v -> {
          if (viewModel != null) {
            viewModel.answerCall();
          }
        });

    screen.decline.setOnClickListener(
        v -> {
          if (viewModel != null) {
            viewModel.endCall();
          }
          finish();
        });

    screen.end.setOnClickListener(
        v -> {
          if (viewModel != null) {
            viewModel.endCall();
          }
          finish();
        });

    screen.mute.setOnClickListener(
        v -> {
          if (viewModel != null) {
            viewModel.toggleAudio();
          }
        });

    screen.video.setOnClickListener(
        v -> {
          if (viewModel != null) {
            Boolean currentEnabled = viewModel.getVideoEnabled().getValue();
            boolean needToEnable = currentEnabled == null || !currentEnabled;

            if (needToEnable && !hasCameraPermission()) {
              awaitingPermissionResult = true;
              ActivityCompat.requestPermissions(
                  this,
                  new String[] {Manifest.permission.CAMERA},
                  CAMERA_MID_CALL_PERMISSION_REQUEST_CODE);
              return;
            }

            viewModel.toggleVideo();
          }
        });

    // shiroikuma fork: a tap flips speaker <-> earpiece directly instead of opening the endpoint
    // picker; the picker stays reachable with a long press (bluetooth / wired headset).
    screen.speaker.setOnClickListener(
        v -> {
          if (viewModel != null) {
            toggleSpeakerphone();
          }
        });

    screen.speaker.setOnLongClickListener(
        v -> {
          if (viewModel != null) {
            showAudioDevicePicker();
          }
          return true;
        });

    screen.more.setOnClickListener(
        v -> screen.showMore(() -> viewModel.switchCamera(), this::showAudioDevicePicker));

    screen.onSpeaker.setOnClickListener(
        v -> {
          CallCoordinator.getInstance(getApplication()).skAnswerOnSpeaker();
          CallCoordinator.getInstance(getApplication()).ensureServiceStartedFromForeground();
        });

    // Shown for a video call only: answer it with the camera on, or without.
    screen.withVideo.setOnClickListener(
        v -> {
          boolean withVideo = !screen.withVideo.isOn();
          screen.withVideo.setOn(withVideo);
          viewModel.setStartsWithVideo(withVideo);
          viewModel.switchToEarpiece(!withVideo);
        });

    getOnBackPressedDispatcher()
        .addCallback(
            this,
            new OnBackPressedCallback(true) {
              @Override
              public void handleOnBackPressed() {
                CallViewModel.CallState state = viewModel.getCallState().getValue();

                if (isDeviceLocked() || state == null) {
                  finish();
                  return;
                }

                switch (state) {
                  case RINGING:
                  case CONNECTING:
                  case CONNECTED:
                  case RECONNECTING:
                    enterPictureInPictureMode(createPipParams());
                    break;

                  case INITIALIZING:
                  case PROMPTING_USER_ACCEPT:
                  case ENDED:
                  case ANSWERED_ELSEWHERE:
                  case ERROR:
                  default:
                    finish();
                    break;
                }
              }
            });
  }

  private void initializeViewModel() {
    viewModel = new ViewModelProvider(this).get(CallViewModel.class);

    observeViewModel();

    viewModel.initialize();

    Log.d(TAG, "CallViewModel initialized");
  }

  private void observeViewModel() {
    // Call state
    viewModel.getCallState().observe(this, this::updateUIForState);

    // Display info
    viewModel
        .getDisplayName()
        .observe(
            this,
            name -> screen.setName(name));

    viewModel.getDisplayIcon().observe(this, icon -> screen.setStandIn(icon));

    // Audio/video state
    viewModel.getAudioEnabled().observe(this, enabled -> screen.setMicrophone(enabled));

    viewModel.getVideoEnabled().observe(this, enabled -> screen.video.setOn(enabled));

    viewModel
        .getCurrentAudioEndpoint()
        .observe(
            this,
            endpoint -> {
              screen.setEndpoint(endpoint);
              updateProximityWakeLock();
            });

    viewModel
        .getAvailableAudioEndpoints()
        .observe(
            this,
            endpoints -> {
              // Need observe to trigger flow emit
              Log.d(
                  TAG,
                  "Available endpoints updated, count: "
                      + (endpoints != null ? endpoints.size() : 0));
            });

    // Errors
    viewModel
        .getErrorMessage()
        .observe(
            this,
            error -> {
              if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
              }
            });

    // Relay usage
    viewModel
        .getIsRelayUsed()
        .observe(
            this,
            isRelayUsed -> {
              if (isRelayUsed != null) {
                Log.d(TAG, "TURN relay is " + (isRelayUsed ? "being used" : "NOT being used"));
              }
            });

    // Set up LiveData sources
    videoConfigChanged.addSource(viewModel.getCallState(), v -> videoConfigChanged.setValue(true));
    videoConfigChanged.addSource(
        viewModel.getLocalVideoTrack(), v -> videoConfigChanged.setValue(true));
    videoConfigChanged.addSource(
        viewModel.getRemoteVideoTrack(), v -> videoConfigChanged.setValue(true));
    videoConfigChanged.addSource(
        viewModel.getVideoEnabled(), v -> videoConfigChanged.setValue(true));
    videoConfigChanged.addSource(
        viewModel.getRemoteVideoEnabled(), v -> videoConfigChanged.setValue(true));
    videoConfigChanged.addSource(
        viewModel.getIsFrontCamera(), v -> videoConfigChanged.setValue(true));

    // Video layout
    videoConfigChanged.observe(
        this,
        changed -> {
          if (!isFinishing() && !isDestroyed()) {
            layoutVideos();
          }
        });
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    handleIntents(intent);
    Log.d(TAG, "onNewIntent called - activity reused");
  }

  private void updateUIForState(CallViewModel.CallState state) {
    Log.d(TAG, "Call state: " + state);

    screen.showState(state);

    switch (state) {
      case ANSWERED_ELSEWHERE:
        finishSoon(1500);
        break;
      case ENDED:
        if (!doNotAutoFinish) {
          finish();
        }
        break;
      case ERROR:
        finishSoon(2500);
        break;
      default:
        break;
    }

    updateProximityWakeLock();
  }

  private void finishSoon(long delayMs) {
    new Handler(Looper.getMainLooper())
        .postDelayed(
            () -> {
              if (!isFinishing() && !doNotAutoFinish) {
                finish();
              }
            },
            delayMs);
  }

  /** shiroikuma fork: "Open chat" keeps the call in a small window over the conversation. */
  public void skEnterPip() {
    try {
      enterPictureInPictureMode(createPipParams());
    } catch (IllegalStateException e) {
      Log.w(TAG, "No picture in picture", e);
    }
  }

  /**
   * shiroikuma fork: plain speaker/earpiece toggle for the speaker button. Anything that is not
   * the speaker (earpiece, bluetooth, wired headset) counts as "not on speaker", so the first tap
   * always goes to the speaker and the next one back to the earpiece.
   */
  private void toggleSpeakerphone() {
    List<CallEndpointCompat> endpoints = viewModel.getAvailableAudioEndpoints().getValue();

    if (endpoints == null || endpoints.isEmpty()) {
      Log.w(TAG, "No audio endpoints available, cannot toggle speaker");
      return;
    }

    CallEndpointCompat current = viewModel.getCurrentAudioEndpoint().getValue();
    boolean onSpeaker = current != null && current.getType() == CallEndpointCompat.TYPE_SPEAKER;

    int wantedType =
        onSpeaker ? CallEndpointCompat.TYPE_EARPIECE : CallEndpointCompat.TYPE_SPEAKER;

    CallEndpointCompat target = findEndpointByType(endpoints, wantedType);

    if (target == null) {
      Log.w(TAG, "No endpoint of type " + wantedType + " available");
      return;
    }

    viewModel.selectAudioDevice(target);
  }

  @Nullable
  private static CallEndpointCompat findEndpointByType(
      List<CallEndpointCompat> endpoints, int type) {
    for (CallEndpointCompat endpoint : endpoints) {
      if (endpoint.getType() == type) {
        return endpoint;
      }
    }
    return null;
  }

  private void showAudioDevicePicker() {
    List<CallEndpointCompat> endpoints = viewModel.getAvailableAudioEndpoints().getValue();
    CallEndpointCompat currentEndpoint = viewModel.getCurrentAudioEndpoint().getValue();

    if (endpoints == null || endpoints.isEmpty()) {
      Log.w(TAG, "No audio endpoints available");
      Toast.makeText(this, R.string.sk_call_no_devices, Toast.LENGTH_SHORT).show();
      return;
    }

    // Create and show BottomSheetDialog
    AudioDevicePickerDialog dialog =
        new AudioDevicePickerDialog(
            this,
            endpoints,
            currentEndpoint,
            selectedEndpoint -> {
              viewModel.selectAudioDevice(selectedEndpoint);
            });

    dialog.show();
  }

  private void updateProximityWakeLock() {
    if (proximityWakeLock == null) {
      return;
    }

    boolean shouldHoldLock = shouldHoldLock();

    // Acquire or release based on conditions
    if (shouldHoldLock && !proximityWakeLock.isHeld()) {
      proximityWakeLock.acquire(10 * 60 * 1000L);
      Log.d(TAG, "Proximity wake lock acquired");
    } else if (!shouldHoldLock && proximityWakeLock.isHeld()) {
      // Prevent screen from turning on immediately if phone is still near face
      proximityWakeLock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY);
      Log.d(TAG, "Proximity wake lock released with wait flag");
    }
  }

  private boolean shouldHoldLock() {
    CallViewModel.CallState state = viewModel.getCallState().getValue();
    CallEndpointCompat endpoint = viewModel.getCurrentAudioEndpoint().getValue();

    return (state == CallViewModel.CallState.CONNECTED
            || state == CallViewModel.CallState.RINGING
            || state == CallViewModel.CallState.CONNECTING
            || state == CallViewModel.CallState.RECONNECTING)
        && endpoint != null
        && endpoint.getType() == CallEndpointCompat.TYPE_EARPIECE
        && !isInPictureInPictureMode();
  }

  private void layoutVideos() {
    if (isFinishing() || isDestroyed()) return;
    if (viewModel == null) return;

    CallViewModel.CallState state = viewModel.getCallState().getValue();
    if (state == CallViewModel.CallState.ENDED || state == CallViewModel.CallState.ERROR) return;

    detachAllTracks();

    Boolean videoEnabled = viewModel.getVideoEnabled().getValue();
    Boolean remoteVideoEnabled = viewModel.getRemoteVideoEnabled().getValue();
    CallCoordinator coordinator = CallCoordinator.getInstance(getApplication());
    VideoTrack localTrack = viewModel.getLocalVideoTrack().getValue();
    VideoTrack remoteTrack = viewModel.getRemoteVideoTrack().getValue();

    boolean isFront = Boolean.TRUE.equals(viewModel.getIsFrontCamera().getValue());
    boolean active =
        state == CallViewModel.CallState.CONNECTED || state == CallViewModel.CallState.RECONNECTING;
    boolean showFullScreen = false;

    if (active && remoteTrack != null && Boolean.TRUE.equals(remoteVideoEnabled)) {
      remoteVideoView.setMirror(false);
      remoteTrack.addSink(remoteVideoView);
      showFullScreen = true;
    } else if (!coordinator.isIncomingCall()
        && (state == CallViewModel.CallState.RINGING || state == CallViewModel.CallState.CONNECTING)
        && localTrack != null
        && Boolean.TRUE.equals(videoEnabled)) {
      remoteVideoView.setMirror(isFront);
      localTrack.addSink(remoteVideoView);
      showFullScreen = true;
    }

    remoteVideoView.setVisibility(showFullScreen ? View.VISIBLE : View.GONE);

    boolean showCorner =
        active
            && localTrack != null
            && Boolean.TRUE.equals(videoEnabled)
            && !isInPictureInPictureMode();

    if (showCorner) {
      localVideoView.setMirror(isFront);
      localTrack.addSink(localVideoView);
    }

    localVideoContainer.setVisibility(showCorner ? View.VISIBLE : View.GONE);
  }

  private void detachAllTracks() {
    VideoTrack localTrack = viewModel.getLocalVideoTrack().getValue();
    VideoTrack remoteTrack = viewModel.getRemoteVideoTrack().getValue();

    // Clear all sinks first
    if (localTrack != null) {
      localTrack.removeSink(localVideoView);
      localTrack.removeSink(remoteVideoView);
    }
    if (remoteTrack != null) {
      remoteTrack.removeSink(remoteVideoView);
    }
  }

  // Permissions

  private boolean hasMicrophonePermission() {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        == PackageManager.PERMISSION_GRANTED;
  }

  private boolean hasCameraPermission() {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        == PackageManager.PERMISSION_GRANTED;
  }

  private boolean shouldRequestCameraPermission() {
    CallCoordinator coordinator = CallCoordinator.getInstance(getApplication());
    return coordinator.isStartsWithVideo() && !hasCameraPermission();
  }

  private void handleMicPermissionDenied() {
    CallCoordinator coordinator = CallCoordinator.getInstance(getApplication());

    if (coordinator.hasActiveCall() && !coordinator.hasOngoingCall()) {
      coordinator.endCall(false);
    }

    if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
      doNotAutoFinish = true;
      showPermissionSettingsDialog(
          getString(R.string.call_requires_mic_permission),
          () -> {
            doNotAutoFinish = false;
            if (!isFinishing()) finish();
          });
    } else {
      Toast.makeText(this, R.string.call_requires_mic_permission, Toast.LENGTH_LONG).show();
      finish();
    }
  }

  private void proceedAfterPermissions() {
    if (intentHandled) return;

    if (shouldRequestCameraPermission()) {
      awaitingPermissionResult = true;
      ActivityCompat.requestPermissions(
          this, new String[] {Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
      return;
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
        && maybeAskLocalNetworkPermission()) {
      return;
    }

    handleIntents(getIntent());
    intentHandled = true;
  }

  @RequiresApi(api = Build.VERSION_CODES.CINNAMON_BUN)
  private boolean maybeAskLocalNetworkPermission() {
    if (localNetworkAsked
        || LocalNetworkPermission.hasPermission(this)
        || Prefs.getBooleanPreference(this, Prefs.ASKED_FOR_LOCAL_NETWORK_PERMISSION, false)) {
      return false;
    }
    localNetworkAsked = true;
    Prefs.setBooleanPreference(this, Prefs.ASKED_FOR_LOCAL_NETWORK_PERMISSION, true);
    new AlertDialog.Builder(this)
        .setMessage(R.string.perm_explain_local_network_denied)
        .setPositiveButton(R.string.perm_continue, null)
        .setOnDismissListener(
            dialog -> {
              if (isFinishing() || isDestroyed()) return;
              awaitingPermissionResult = true;
              ActivityCompat.requestPermissions(
                  this,
                  new String[] {Manifest.permission.ACCESS_LOCAL_NETWORK},
                  LOCAL_NETWORK_PERMISSION_REQUEST_CODE);
            })
        .show();
    return true;
  }

  @Override
  public void onRequestPermissionsResult(
      int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);

    awaitingPermissionResult = false;
    pausedWhileAwaitingPermission = false;

    CallCoordinator coordinator = CallCoordinator.getInstance(getApplication());

    if (requestCode == CAMERA_MID_CALL_PERMISSION_REQUEST_CODE) {
      boolean cameraGranted =
          grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

      if (cameraGranted && viewModel != null) {
        viewModel.toggleVideo();
      } else {
        if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
          showPermissionSettingsDialog(getString(R.string.call_requires_camera_permission), null);
        } else {
          Toast.makeText(this, R.string.call_requires_camera_permission, Toast.LENGTH_SHORT).show();
        }
      }
      return;
    }

    if (requestCode == LOCAL_NETWORK_PERMISSION_REQUEST_CODE) {
      proceedAfterPermissions();
      return;
    }

    if (requestCode == MIC_PERMISSION_REQUEST_CODE) {
      boolean micGranted =
          grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

      if (!micGranted) {
        handleMicPermissionDenied();
        return;
      }

      if (coordinator.isAnswerInProgress()) {
        coordinator.answerAfterPermissions();
        return;
      }
    } else if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
      boolean cameraGranted =
          grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

      if (!cameraGranted) {
        Log.w(TAG, "Camera permission denied, switching to audio-only");
        if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
          Toast.makeText(
                  this,
                  "Camera permission permanently denied. Enable in app settings for video calls.",
                  Toast.LENGTH_LONG)
              .show();
        } else {
          Toast.makeText(
                  this, "Starting audio-only call (camera permission denied)", Toast.LENGTH_SHORT)
              .show();
        }
        coordinator.setStartsWithVideo(false);
      }
    }

    proceedAfterPermissions();
  }

  private void showPermissionSettingsDialog(String message, @Nullable Runnable onDismissAction) {
    if (isFinishing() || isDestroyed()) {
      if (onDismissAction != null) onDismissAction.run();
      return;
    }

    new AlertDialog.Builder(this)
        .setTitle("Permission Required")
        .setMessage(message)
        .setPositiveButton(
            "Open Settings",
            (dialog, which) -> {
              Intent intent =
                  new Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.fromParts("package", getPackageName(), null));
              startActivity(intent);
            })
        .setNegativeButton(android.R.string.cancel, null)
        .setOnDismissListener(
            dialog -> {
              if (onDismissAction != null) {
                onDismissAction.run();
              }
            })
        .show();
  }

  // Picture-in-Picture

  @Override
  public void onUserLeaveHint() {
    super.onUserLeaveHint();

    // Do not finish activity when a permission request is pending
    if (awaitingPermissionResult) {
      return;
    }

    // Enter PiP mode when user presses home button during active call
    if (viewModel != null) {
      CallViewModel.CallState state = viewModel.getCallState().getValue();

      if (state != null) {
        switch (state) {
          case RINGING:
          case CONNECTING:
          case CONNECTED:
          case RECONNECTING:
            enterPictureInPictureMode(createPipParams());
            break;

          case INITIALIZING:
          case PROMPTING_USER_ACCEPT:
            // Let's just ignore the hint in these cases, as it's most likely
            // unwanted, and caused issues on some setups.
            break;

          case ENDED:
          case ANSWERED_ELSEWHERE:
          case ERROR:
          default:
            finish();
            break;
        }
      }
    } else {
      Log.w(TAG, "No View Model exists");
    }
  }

  private PictureInPictureParams createPipParams() {
    Rational aspectRatio = new Rational(9, 16);
    PictureInPictureParams.Builder builder =
        new PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)
            .setActions(new ArrayList<>());

    // FIXME: PiP currently shows media controls.
    // Will fix later: to fix this, we may need changes to audio playback implementation.

    return builder.build();
  }

  // Helper

  private boolean isDeviceLocked() {
    KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
    if (keyguardManager != null) {
      return keyguardManager.isKeyguardLocked();
    }
    return false;
  }

  // Cleanup

  @Override
  protected void onStart() {
    super.onStart();
    skShown = true;
  }

  @Override
  protected void onStop() {
    super.onStop();
    skShown = false;
  }

  @Override
  protected void onPause() {
    super.onPause();

    if (awaitingPermissionResult) {
      pausedWhileAwaitingPermission = true;
    }

    if (proximityWakeLock != null && proximityWakeLock.isHeld()) {
      proximityWakeLock.release();
      Log.d(TAG, "Proximity wake lock released in onPause");
    }
  }

  @Override
  protected void onResume() {
    super.onResume();

    // Fallback for Android 16 bug: onRequestPermissionsResult not called
    if (awaitingPermissionResult && pausedWhileAwaitingPermission) {
      Log.w(TAG, "Permission result callback not received, handling in onResume");

      awaitingPermissionResult = false;
      pausedWhileAwaitingPermission = false;

      if (!hasMicrophonePermission()) {
        handleMicPermissionDenied();
        return;
      }

      // Mic was granted without callback
      if (shouldRequestCameraPermission()) {
        awaitingPermissionResult = true;
        ActivityCompat.requestPermissions(
            this, new String[] {Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        return;
      }

      proceedAfterPermissions();
    }

    CallCoordinator.getInstance(this).ensureServiceStartedFromForeground();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();

    if (viewModel != null) {
      detachAllTracks();
    }

    // Release video renderers
    if (localVideoView != null) {
      localVideoView.release();
    }
    if (remoteVideoView != null) {
      remoteVideoView.release();
    }

    Log.d(TAG, "CallActivity destroyed");
  }
}
