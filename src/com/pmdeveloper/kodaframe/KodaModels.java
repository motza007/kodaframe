package com.pmdeveloper.kodaframe;

/**
 * Pure-Java domain models for KodaFrame retro film borders, real EXIF specs, and analog film looks.
 */
public final class KodaModels {

    public enum FrameStyle {
        POLAROID("Polaroid", "โพลารอยด์", false),
        LEICA_EXIF("Leica EXIF", "แถบ EXIF หรู", false),
        GALLERY_MATTE("Gallery Matte", "กรอบแกลเลอรี", false),
        FILM_35MM("35mm Film", "ฟิล์ม 35mm", true),
        INSTANT_DARK("Instant Dark", "ฟิล์มดำ", true);

        public final String labelEn;
        public final String labelTh;
        public final boolean proOnly;

        FrameStyle(String labelEn, String labelTh, boolean proOnly) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
            this.proOnly = proOnly;
        }
    }

    public enum FilmPreset {
        ORIGINAL("Original", "ต้นฉบับ", false),
        PORTRA_400("Portra 400", "Portra 400", false),
        FUJI_VELVIA("Velvia 50", "Velvia สด", false),
        KODAK_GOLD("Gold 200", "Gold อุ่น", false),
        TRIX_BW("Tri-X B&W", "ขาวดำคลาสสิก", true),
        CINESTILL_800T("800T Night", "800T กลางคืน", true),
        PRO_CHROME("Pro Chrome", "Chrome ใส", true);

        public final String labelEn;
        public final String labelTh;
        public final boolean proOnly;

        FilmPreset(String labelEn, String labelTh, boolean proOnly) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
            this.proOnly = proOnly;
        }
    }

    public static final class ExifMeta {
        public String cameraMakeModel = "KODA 35MM CAMERA";
        public String aperture = "f/1.8";
        public String shutter = "1/250s";
        public String focalLength = "35mm";
        public String iso = "ISO 200";
        public String dateText = "";
    }

    public static final class EditConfig {
        public FrameStyle frameStyle = FrameStyle.LEICA_EXIF;
        public FilmPreset filmPreset = FilmPreset.PORTRA_400;
        public boolean showExifFooter = true;
        public boolean grainEnabled = true;
        public float grainAmount = 0.28f;
        public String customCaption = "";
    }

    private KodaModels() {}
}
