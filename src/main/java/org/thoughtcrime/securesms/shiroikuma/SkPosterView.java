package org.thoughtcrime.securesms.shiroikuma;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.util.AttributeSet;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * shiroikuma fork: the other party's picture on the call screen, as a poster - whole, never
 * cropped, without a frame, and fading into the ground at the edges that do not lie on the edge of
 * the screen. {@link SkCallScreenLayout} gives the view exactly the picture's own proportions and
 * says which edges fade. The same look as in 白い熊 臨電話 (2026-12-30).
 */
public class SkPosterView extends AppCompatImageView {
  private boolean fadeLeft;
  private boolean fadeTop;
  private boolean fadeRight;
  private boolean fadeBottom;

  private final Paint mask = new Paint();

  public SkPosterView(@NonNull Context context) {
    this(context, null);
  }

  public SkPosterView(@NonNull Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
  }

  void setEdges(boolean left, boolean top, boolean right, boolean bottom) {
    fadeLeft = left;
    fadeTop = top;
    fadeRight = right;
    fadeBottom = bottom;
    invalidate();
  }

  @Override
  protected void onDraw(@NonNull Canvas canvas) {
    if (getDrawable() == null || getWidth() == 0 || getHeight() == 0) return;
    float w = getWidth();
    float h = getHeight();
    int layer = canvas.saveLayer(0, 0, w, h, null);
    super.onDraw(canvas);
    if (fadeBottom) fade(canvas, 0, h * 0.93f, 0, h * 0.45f);
    if (fadeTop) fade(canvas, 0, 0, 0, h * 0.14f);
    if (fadeLeft) fade(canvas, 0, 0, w * 0.22f, 0);
    if (fadeRight) fade(canvas, w, 0, w * 0.68f, 0);
    canvas.restoreToCount(layer);
  }

  /** Clear at the first point, opaque from the second one on. */
  private void fade(Canvas canvas, float x0, float y0, float x1, float y1) {
    // Not colours: the two ends of an alpha mask.
    mask.setShader(
        new LinearGradient(x0, y0, x1, y1, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
    canvas.drawRect(0, 0, getWidth(), getHeight(), mask);
  }
}
