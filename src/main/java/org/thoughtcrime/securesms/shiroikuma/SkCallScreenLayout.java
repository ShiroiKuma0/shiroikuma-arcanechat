package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import org.thoughtcrime.securesms.R;

/**
 * shiroikuma fork: the one arrangement of the call screen, the same as in 白い熊 臨電話
 * (2026-12-30).
 *
 * <p>Narrow (one panel): the picture runs from the top to both sides and fades into the ground,
 * the name stands over its lower end, the controls at the bottom. Wide (from 600 dp, or a screen
 * on its side): the picture at the left, the name and the controls in a pane at the right. It is
 * worked out from the size this view is given, so there is one layout for the folded and the
 * unfolded screen.
 *
 * <p>With video in the narrow arrangement there is no room for the text: a slim header line, name
 * and status, stands over the video instead.
 */
public class SkCallScreenLayout extends ViewGroup {
  /** From this width on, the picture and the controls stand side by side. */
  private static final float WIDE_DP = 600;

  private static final float PANE_DP = 420;
  private static final float PANE_GAP_DP = 28;

  /** How far the name reaches up over the faded end of the picture. */
  private static final float OVERLAP_DP = 48;

  private static final float MAX_OVERLAP_DP = 120;

  /** How far the faded right end of the picture reaches in under the pane. */
  private static final float BLEED_DP = 28;

  private static final float STAND_IN_DP = 200;

  private final Map<View, Rect> places = new HashMap<>();
  private boolean fullVideo;
  private int paneWidth;
  private int videoTop;
  private int topInset;
  private int bottomInset;
  @Nullable private Runnable onArranged;

  private View poster;
  private View fallback;
  private View video;
  private View text;
  private View header;
  private View controls;
  private View pipOrigin;

  public SkCallScreenLayout(@NonNull Context context) {
    this(context, null);
  }

  public SkCallScreenLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
  }

  @Override
  protected void onFinishInflate() {
    super.onFinishInflate();
    poster = findViewById(R.id.sk_poster);
    fallback = findViewById(R.id.sk_picture_fallback);
    video = findViewById(R.id.remote_video_view);
    text = findViewById(R.id.sk_call_text);
    header = findViewById(R.id.sk_call_header);
    controls = findViewById(R.id.sk_call_controls);
    pipOrigin = findViewById(R.id.sk_call_pip_origin);
  }

  /** Picture in picture: the video, or the picture, and nothing else. */
  public void setFullVideo(boolean value) {
    if (fullVideo == value) return;
    fullVideo = value;
    requestLayout();
  }

  /** What the system bars cover: the picture runs under them, the text does not. */
  public void setPaddingInsets(int top, int bottom) {
    if (top == topInset && bottom == bottomInset) return;
    topInset = top;
    bottomInset = bottom;
    requestLayout();
  }

  /** The width of the pane at the right; 0 when everything is stacked. */
  public int getPaneWidth() {
    return paneWidth;
  }

  /** Where the video begins, below the header line. */
  public int getVideoTop() {
    return videoTop;
  }

  /** Told after every layout, for what stands outside this view and has to follow it. */
  public void setOnArranged(@Nullable Runnable listener) {
    onArranged = listener;
  }

  private int dp(float value) {
    return Math.round(value * getResources().getDisplayMetrics().density);
  }

  private void place(View view, int left, int top, int width, int height) {
    places.put(view, new Rect(left, top, left + Math.max(0, width), top + Math.max(0, height)));
  }

  /** The height {@code view} wants at {@code width}. */
  private int heightOf(View view, int width, int limit) {
    if (view.getVisibility() == GONE) return 0;
    view.measure(
        MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
    return view.getMeasuredHeight();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int w = MeasureSpec.getSize(widthMeasureSpec);
    int h = MeasureSpec.getSize(heightMeasureSpec);
    setMeasuredDimension(w, h);
    places.clear();
    paneWidth = 0;
    videoTop = 0;

    boolean showsVideo = video.getVisibility() == VISIBLE;
    if (fullVideo) {
      if (showsVideo) place(video, 0, 0, w, h);
      else placePicture(w, h, true);
      int originH = heightOf(pipOrigin, w, h);
      place(pipOrigin, 0, h - originH, w, originH);
    } else if (w >= dp(WIDE_DP) || w > h) {
      arrangeSideBySide(w, h, showsVideo);
    } else {
      arrangeStacked(w, h, showsVideo);
    }

    for (int i = 0; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() == GONE) continue;
      Rect r = places.get(child);
      child.measure(
          MeasureSpec.makeMeasureSpec(r == null ? 0 : r.width(), MeasureSpec.EXACTLY),
          MeasureSpec.makeMeasureSpec(r == null ? 0 : r.height(), MeasureSpec.EXACTLY));
    }
  }

  private void arrangeStacked(int w, int h, boolean showsVideo) {
    int controlsH = heightOf(controls, w, h);
    int controlsTop = h - controlsH;
    place(controls, 0, controlsTop, w, controlsH);

    if (showsVideo) {
      int headerH = heightOf(header, w, h);
      place(header, 0, 0, w, headerH);
      videoTop = headerH;
      place(video, 0, headerH, w, controlsTop - headerH);
      return;
    }
    // The name reaches up over the faded end of the picture - further where the screen is short,
    // so that the picture can still run to both sides.
    int textH = heightOf(text, w, h);
    int free = controlsTop - textH;
    boolean picture = hasPicture();
    int end = placePicture(w, Math.min(h, free + (picture ? dp(MAX_OVERLAP_DP) : 0)), false);
    place(text, 0, Math.min(picture ? end - dp(OVERLAP_DP) : end, free), w, textH);
  }

  private void arrangeSideBySide(int w, int h, boolean showsVideo) {
    int pane = Math.min(dp(PANE_DP), w / 2);
    int left = w - pane;
    paneWidth = pane;
    int controlsH = heightOf(controls, pane, h);
    int gap = dp(PANE_GAP_DP);
    int textH = heightOf(text, pane, h);
    int total = textH + gap + controlsH;
    boolean picture = hasPicture();
    int pictureBottom = h;

    if (total + topInset <= h) {
      int start = Math.max(topInset, (h - total) / 2);
      place(text, left, start, pane, textH);
      place(controls, left, start + textH + gap, pane, controlsH);
    } else {
      // A low, wide screen: the name goes under the picture, the pane is the controls'.
      place(controls, left, Math.max(0, h - controlsH), pane, Math.min(controlsH, h));
      textH = heightOf(text, left, h);
      int textTop = Math.max(0, h - bottomInset - textH);
      place(text, 0, textTop, left, textH);
      pictureBottom = textTop + (picture && !showsVideo ? dp(OVERLAP_DP) : 0);
    }
    if (showsVideo) place(video, 0, 0, left, pictureBottom);
    else placePicture(left + (picture ? dp(BLEED_DP) : 0), pictureBottom, true);
  }

  private boolean hasPicture() {
    Drawable d = ((ImageView) poster).getDrawable();
    return d != null && d.getIntrinsicWidth() > 0 && d.getIntrinsicHeight() > 0;
  }

  /**
   * Fit the picture, or the stand-in, into the box from the top left corner, {@code w} wide and
   * {@code h} high. Answers where it ends. {@code centred}: in the middle of the box; otherwise
   * from its top.
   */
  private int placePicture(int w, int h, boolean centred) {
    h = Math.max(0, h);
    if (!hasPicture()) {
      int size = Math.min(dp(STAND_IN_DP), Math.min(w * 7 / 10, h * 7 / 10));
      place(fallback, (w - size) / 2, (h - size) / 2, size, size);
      return h;
    }
    Drawable d = ((ImageView) poster).getDrawable();
    float scale =
        Math.min((float) w / d.getIntrinsicWidth(), (float) h / d.getIntrinsicHeight());
    int pw = Math.min(w, Math.round(d.getIntrinsicWidth() * scale));
    int ph = Math.min(h, Math.round(d.getIntrinsicHeight() * scale));
    int px = (w - pw) / 2;
    int py = centred ? (h - ph) / 2 : 0;
    place(poster, px, py, pw, ph);
    int slack = dp(1);
    ((SkPosterView) poster)
        .setEdges(
            px > slack,
            py > slack,
            px + pw < getMeasuredWidth() - slack,
            py + ph < getMeasuredHeight() - slack);
    return py + ph;
  }

  @Override
  protected void onLayout(boolean changed, int l, int t, int r, int b) {
    for (int i = 0; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (child.getVisibility() == GONE) continue;
      Rect p = places.get(child);
      if (p == null) child.layout(0, 0, 0, 0);
      else child.layout(p.left, p.top, p.right, p.bottom);
    }
    // Posted: what follows this view may ask for a layout of its own.
    if (onArranged != null) post(onArranged);
  }
}
