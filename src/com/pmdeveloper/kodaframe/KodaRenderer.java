package com.pmdeveloper.kodaframe;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.ExifInterface;
import android.net.Uri;

import com.pmdeveloper.kodaframe.KodaModels.EditConfig;
import com.pmdeveloper.kodaframe.KodaModels.ExifMeta;
import com.pmdeveloper.kodaframe.KodaModels.FrameStyle;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Random;

/**
 * Loads SAF photos, extracts real EXIF metadata, applies analog ColorMatrix LUTs + gallery/35mm borders,
 * and exports clean zero-watermark PNGs at 1080p or 4K resolution.
 */
public final class KodaRenderer {

    public static final class LoadedPhoto {
        public Bitmap bitmap;
        public ExifMeta exif;
    }

    private KodaRenderer() {}

    public static LoadedPhoto loadPhotoAndExif(Context ctx, Uri uri) throws Exception {
        LoadedPhoto res = new LoadedPhoto();
        res.exif = new ExifMeta();

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is != null) {
                ExifInterface exif = new ExifInterface(is);
                orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                String model = exif.getAttribute(ExifInterface.TAG_MODEL);
                String make = exif.getAttribute(ExifInterface.TAG_MAKE);
                if (model != null && !model.trim().isEmpty()) {
                    res.exif.cameraMakeModel = (make != null && !model.toLowerCase().contains(make.toLowerCase()))
                            ? (make.trim() + " " + model.trim()) : model.trim();
                }
                String fNum = exif.getAttribute(ExifInterface.TAG_F_NUMBER);
                if (fNum != null && !fNum.isEmpty()) res.exif.aperture = "f/" + fNum;
                String exp = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME);
                if (exp != null && !exp.isEmpty()) {
                    try {
                        double sec = Double.parseDouble(exp);
                        if (sec > 0 && sec < 1.0) res.exif.shutter = "1/" + Math.round(1.0 / sec) + "s";
                        else res.exif.shutter = exp + "s";
                    } catch (Throwable ignored) {}
                }
                String iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS);
                if (iso != null && !iso.isEmpty()) res.exif.iso = "ISO " + iso;
                String focal = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH);
                if (focal != null && focal.contains("/")) {
                    try {
                        String[] p = focal.split("/");
                        double mm = Double.parseDouble(p[0]) / Math.max(1.0, Double.parseDouble(p[1]));
                        res.exif.focalLength = Math.round(mm) + "mm";
                    } catch (Throwable ignored) {}
                } else if (focal != null && !focal.isEmpty()) {
                    res.exif.focalLength = focal + "mm";
                }
            }
        } catch (Throwable ignored) {}

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, bounds);
        }
        int sample = 1;
        while ((bounds.outWidth / sample) > 2160 || (bounds.outHeight / sample) > 2160) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap raw;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            raw = BitmapFactory.decodeStream(is, null, opts);
        }
        if (raw == null) throw new IllegalStateException("Cannot decode selected image");

        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90f); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180f); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270f); break;
            default:
                res.bitmap = raw;
                return res;
        }
        Bitmap rot = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
        if (rot != raw) raw.recycle();
        res.bitmap = rot;
        return res;
    }

    public static Bitmap renderFramedOutput(Bitmap src, ExifMeta meta, EditConfig cfg, boolean highRes4k) {
        int targetMax = highRes4k ? 2160 : 1280;
        float scale = Math.min(1f, targetMax / (float) Math.max(src.getWidth(), src.getHeight()));
        int imgW = Math.max(320, Math.round(src.getWidth() * scale));
        int imgH = Math.max(320, Math.round(src.getHeight() * scale));

        FrameStyle fs = cfg.frameStyle;
        boolean darkMatte = (fs == FrameStyle.FILM_35MM || fs == FrameStyle.INSTANT_DARK);

        float sidePad = fs == FrameStyle.GALLERY_MATTE ? imgW * 0.11f : imgW * 0.065f;
        float topPad = fs == FrameStyle.FILM_35MM ? imgW * 0.13f : sidePad;
        float botPad = (fs == FrameStyle.POLAROID || fs == FrameStyle.LEICA_EXIF || fs == FrameStyle.INSTANT_DARK)
                ? imgW * 0.22f
                : (fs == FrameStyle.FILM_35MM ? imgW * 0.16f : imgW * 0.14f);

        int outW = Math.round(imgW + sidePad * 2f);
        int outH = Math.round(imgH + topPad + botPad);

        Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(darkMatte ? 0xFF141210 : 0xFFFCFBF8);

        // Apply Film Preset ColorMatrix
        Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        ColorMatrix cm = new ColorMatrix(KodaCore.colorMatrixFor(cfg.filmPreset));
        imgPaint.setColorFilter(new ColorMatrixColorFilter(cm));

        RectF photoRect = new RectF(sidePad, topPad, sidePad + imgW, topPad + imgH);
        c.drawBitmap(src, null, photoRect, imgPaint);

        // Optional subtle analog grain dots
        if (cfg.grainEnabled && cfg.grainAmount > 0.01f) {
            Paint gPaint = new Paint();
            gPaint.setColor(0x16FFFFFF);
            gPaint.setStrokeWidth(1.5f);
            Random r = new Random(42L);
            int dots = Math.min(2400, Math.round(imgW * 1.1f));
            for (int i = 0; i < dots; i++) {
                float gx = sidePad + r.nextFloat() * imgW;
                float gy = topPad + r.nextFloat() * imgH;
                c.drawPoint(gx, gy, gPaint);
            }
        }

        // 35mm Film Sprockets
        if (fs == FrameStyle.FILM_35MM) {
            Paint holeP = new Paint(Paint.ANTI_ALIAS_FLAG);
            holeP.setColor(0xFFFAF6F0);
            float hw = topPad * 0.34f;
            float hh = topPad * 0.48f;
            for (float x = sidePad; x < outW - sidePad - hw; x += hw * 1.85f) {
                c.drawRoundRect(new RectF(x, topPad * 0.26f, x + hw, topPad * 0.26f + hh), 4f, 4f, holeP);
                c.drawRoundRect(new RectF(x, outH - topPad * 0.74f, x + hw, outH - topPad * 0.74f + hh), 4f, 4f, holeP);
            }
        }

        // Clean EXIF / Camera Spec Footer (ZERO app watermark)
        if (cfg.showExifFooter) {
            Paint camP = new Paint(Paint.ANTI_ALIAS_FLAG);
            camP.setColor(darkMatte ? 0xFFF5EFE6 : 0xFF1C1917);
            camP.setTextAlign(Paint.Align.CENTER);
            camP.setTextSize(Math.max(18f, outW * 0.026f));
            camP.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

            Paint specP = new Paint(Paint.ANTI_ALIAS_FLAG);
            specP.setColor(darkMatte ? 0xFFA8A29E : 0xFF78716C);
            specP.setTextAlign(Paint.Align.CENTER);
            specP.setTextSize(Math.max(14f, outW * 0.019f));

            float centerY = topPad + imgH + botPad * 0.44f;
            c.drawText(KodaCore.buildExifCameraLine(meta, cfg), outW * 0.5f, centerY, camP);
            c.drawText(KodaCore.buildExifSpecLine(meta) + "  •  " + cfg.filmPreset.labelEn,
                    outW * 0.5f, centerY + camP.getTextSize() * 1.35f, specP);
        }

        return out;
    }

    public static File savePngExport(Context ctx, Bitmap rendered) throws Exception {
        File out = new File(KodaShareProvider.getExportsDir(ctx),
                "kodaframe_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            rendered.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        }
        return out;
    }
}
