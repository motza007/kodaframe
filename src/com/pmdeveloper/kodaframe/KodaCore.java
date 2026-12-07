package com.pmdeveloper.kodaframe;

import com.pmdeveloper.kodaframe.KodaModels.EditConfig;
import com.pmdeveloper.kodaframe.KodaModels.ExifMeta;
import com.pmdeveloper.kodaframe.KodaModels.FilmPreset;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java EXIF formatting, film LUT ColorMatrix parameters, and Pro gate evaluation.
 */
public final class KodaCore {

    private KodaCore() {}

    public static String buildExifSpecLine(ExifMeta meta) {
        if (meta == null) return "35mm • f/1.8 • ISO 200";
        List<String> parts = new ArrayList<>();
        if (nonEmpty(meta.focalLength)) parts.add(meta.focalLength.trim());
        if (nonEmpty(meta.aperture)) parts.add(meta.aperture.trim());
        if (nonEmpty(meta.shutter)) parts.add(meta.shutter.trim());
        if (nonEmpty(meta.iso)) parts.add(meta.iso.trim());
        if (parts.isEmpty()) return "35mm • f/2.0 • ISO 400";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append("  •  ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    public static String buildExifCameraLine(ExifMeta meta, EditConfig cfg) {
        if (cfg != null && nonEmpty(cfg.customCaption)) {
            return cfg.customCaption.trim();
        }
        if (meta != null && nonEmpty(meta.cameraMakeModel)) {
            return meta.cameraMakeModel.trim().toUpperCase();
        }
        return "KODAFRAME FILM STUDIO";
    }

    public static boolean requiresProUnlock(EditConfig cfg) {
        if (cfg == null) return false;
        return cfg.frameStyle.proOnly || cfg.filmPreset.proOnly;
    }

    /** Returns 20-float 4x5 Android ColorMatrix array for authentic analog film looks */
    public static float[] colorMatrixFor(FilmPreset preset) {
        if (preset == null || preset == FilmPreset.ORIGINAL) {
            return new float[]{
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
            };
        }
        switch (preset) {
            case PORTRA_400:
                return new float[]{
                        1.06f, 0.02f, 0.00f, 0f, 8f,
                        0.00f, 1.03f, 0.01f, 0f, 4f,
                        0.00f, 0.02f, 0.94f, 0f, -2f,
                        0f, 0f, 0f, 1f, 0f
                };
            case FUJI_VELVIA:
                return new float[]{
                        1.15f, -0.04f, -0.02f, 0f, -6f,
                        -0.02f, 1.14f, -0.03f, 0f, -4f,
                        -0.02f, -0.02f, 1.16f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                };
            case KODAK_GOLD:
                return new float[]{
                        1.10f, 0.04f, -0.02f, 0f, 10f,
                        0.02f, 1.04f, -0.02f, 0f, 6f,
                        -0.03f, 0.00f, 0.88f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                };
            case TRIX_BW:
                return new float[]{
                        0.36f, 0.62f, 0.14f, 0f, -10f,
                        0.36f, 0.62f, 0.14f, 0f, -10f,
                        0.36f, 0.62f, 0.14f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                };
            case CINESTILL_800T:
                return new float[]{
                        0.96f, 0.02f, 0.02f, 0f, -4f,
                        0.00f, 1.02f, 0.05f, 0f, 2f,
                        0.04f, 0.08f, 1.14f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f
                };
            case PRO_CHROME:
            default:
                return new float[]{
                        1.08f, 0.01f, -0.01f, 0f, -4f,
                        0.00f, 1.07f, 0.01f, 0f, -3f,
                        0.02f, 0.03f, 1.08f, 0f, 2f,
                        0f, 0f, 0f, 1f, 0f
                };
        }
    }

    private static boolean nonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
