import com.pmdeveloper.kodaframe.KodaCore;
import com.pmdeveloper.kodaframe.KodaModels.EditConfig;
import com.pmdeveloper.kodaframe.KodaModels.ExifMeta;
import com.pmdeveloper.kodaframe.KodaModels.FilmPreset;
import com.pmdeveloper.kodaframe.KodaModels.FrameStyle;

public class HostKodaLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        ExifMeta meta = new ExifMeta();
        meta.cameraMakeModel = "Fujifilm X-T5";
        meta.focalLength = "35mm";
        meta.aperture = "f/1.4";
        meta.shutter = "1/500s";
        meta.iso = "ISO 160";

        // 1. EXIF spec formatting
        String spec = KodaCore.buildExifSpecLine(meta);
        check(spec.contains("35mm") && spec.contains("f/1.4") && spec.contains("ISO 160"), "EXIF spec formatted");

        // 2. Caption override vs camera fallback
        EditConfig cfg = new EditConfig();
        check("FUJIFILM X-T5".equals(KodaCore.buildExifCameraLine(meta, cfg)), "upper camera line");
        cfg.customCaption = "Kyoto Autumn";
        check("Kyoto Autumn".equals(KodaCore.buildExifCameraLine(meta, cfg)), "custom caption override");

        // 3. Free vs Pro gating
        cfg.frameStyle = FrameStyle.LEICA_EXIF;
        cfg.filmPreset = FilmPreset.PORTRA_400;
        check(!KodaCore.requiresProUnlock(cfg), "Leica + Portra free");
        cfg.frameStyle = FrameStyle.FILM_35MM;
        check(KodaCore.requiresProUnlock(cfg), "35mm frame requires unlock");

        // 4. ColorMatrix lengths valid for all presets
        for (FilmPreset p : FilmPreset.values()) {
            check(KodaCore.colorMatrixFor(p).length == 20, "20-element 4x5 color matrix for " + p);
        }

        System.out.println("HostKodaLogicTest: ALL 4 TESTS PASSED");
    }
}
