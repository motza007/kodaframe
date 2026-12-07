package com.pmdeveloper.kodaframe;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

public final class KodaCanvasViews {

    private KodaCanvasViews() {}

    public static final class KodaBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public KodaBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF120E0A : 0xFFFDF8F2);

            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(w * 0.14f, h * 0.14f, r1,
                    new int[]{dark ? 0x55D97706 : 0x44F59E0B, 0x00D97706}, null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.14f, h * 0.14f, r1, orbPaint);

            float r2 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(w * 0.88f, h * 0.48f, r2,
                    new int[]{dark ? 0x44EA580C : 0x3DFB923C, 0x00EA580C}, null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.88f, h * 0.48f, r2, orbPaint);
        }
    }

    public static final class KodaPreviewView extends View {
        private Bitmap previewBmp;
        private String emptyHint = "Tap Pick Photo";
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF dst = new RectF();

        public KodaPreviewView(Context ctx) {
            super(ctx);
            bgPaint.setColor(0x18D97706);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(3f);
            strokePaint.setColor(0x66D97706);
            strokePaint.setPathEffect(new DashPathEffect(new float[]{14f, 10f}, 0f));
            hintPaint.setColor(0xFF6B5E53);
            hintPaint.setTextAlign(Paint.Align.CENTER);
            hintPaint.setTextSize(38f);
        }

        public void setPreview(Bitmap bmp, String hint) {
            this.previewBmp = bmp;
            if (hint != null) this.emptyHint = hint;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            if (previewBmp == null || previewBmp.isRecycled()) {
                RectF r = new RectF(18f, 18f, w - 18f, h - 18f);
                c.drawRoundRect(r, 22f, 22f, bgPaint);
                c.drawRoundRect(r, 22f, 22f, strokePaint);
                c.drawText(emptyHint, w * 0.5f, h * 0.52f, hintPaint);
                return;
            }

            float pad = 12f;
            float scale = Math.min((w - pad * 2f) / previewBmp.getWidth(), (h - pad * 2f) / previewBmp.getHeight());
            float dw = previewBmp.getWidth() * scale;
            float dh = previewBmp.getHeight() * scale;
            float ox = (w - dw) * 0.5f;
            float oy = (h - dh) * 0.5f;
            dst.set(ox, oy, ox + dw, oy + dh);
            c.drawBitmap(previewBmp, null, dst, null);
        }
    }
}
