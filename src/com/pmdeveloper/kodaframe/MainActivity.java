package com.pmdeveloper.kodaframe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.kodaframe.KodaCanvasViews.KodaBackdropView;
import com.pmdeveloper.kodaframe.KodaCanvasViews.KodaPreviewView;
import com.pmdeveloper.kodaframe.KodaModels.EditConfig;
import com.pmdeveloper.kodaframe.KodaModels.ExifMeta;
import com.pmdeveloper.kodaframe.KodaModels.FilmPreset;
import com.pmdeveloper.kodaframe.KodaModels.FrameStyle;
import com.pmdeveloper.kodaframe.KodaRenderer.LoadedPhoto;

import java.io.File;

public class MainActivity extends Activity {

    private static final int REQ_PICK_PHOTO = 501;

    private KodaTheme theme;
    private boolean isThai;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private Bitmap sourceBitmap;
    private Bitmap renderedPreview;
    private ExifMeta activeExif = new ExifMeta();
    private final EditConfig editConfig = new EditConfig();

    private KodaPreviewView previewView;
    private TextView statusPill;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, price, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopPill();
        });
        adManager.initAndRequestConsent(this);

        handleIncoming(getIntent());
        rebuildUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncoming(intent);
    }

    private void handleIncoming(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) loadPhoto(uri);
        }
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new KodaTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new KodaBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        int pad = KodaTheme.dp(this, 14f);
        outer.setPadding(pad, KodaTheme.dp(this, 12f), pad, KodaTheme.dp(this, 12f));

        outer.addView(buildTopBar());
        outer.addView(buildPreviewCard(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(buildStyleBar());
        outer.addView(buildActionDock());

        root.addView(outer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        refreshTopPill();
        refreshPreviewBitmap();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = KodaTheme.dp(this, 10f);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(KodaTheme.dp(this, 36f), KodaTheme.dp(this, 36f));
        lLp.rightMargin = KodaTheme.dp(this, 9f);
        bar.addView(logo, lLp);

        TextView title = new TextView(this);
        title.setText("KodaFrame");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        statusPill.setPadding(KodaTheme.dp(this, 10f), KodaTheme.dp(this, 5f), KodaTheme.dp(this, 10f), KodaTheme.dp(this, 5f));
        statusPill.setOnClickListener(v -> showProOrRewardDialog());
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.rightMargin = KodaTheme.dp(this, 8f);
        bar.addView(statusPill, sLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = KodaTheme.dp(this, 42f);
        ImageView mIc = new ImageView(this);
        mIc.setImageResource(R.drawable.ic_menu);
        mIc.setColorFilter(theme.ink);
        menuBtn.addView(mIc, new FrameLayout.LayoutParams(KodaTheme.dp(this, 22f), KodaTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildPreviewCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = KodaTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.bottomMargin = KodaTheme.dp(this, 10f);
        card.setLayoutParams(lp);

        previewView = new KodaPreviewView(this);
        card.addView(previewView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private LinearLayout buildStyleBar() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = KodaTheme.dp(this, 8f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = KodaTheme.dp(this, 8f);
        card.setLayoutParams(lp);

        LinearLayout frameBtn = theme.buildSatinButton(this, R.drawable.ic_cards,
                isThai ? editConfig.frameStyle.labelTh : editConfig.frameStyle.labelEn, false);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = KodaTheme.dp(this, 6f);
        frameBtn.setOnClickListener(v -> openFramePicker());
        card.addView(frameBtn, lp1);

        LinearLayout filmBtn = theme.buildSatinButton(this, R.drawable.ic_photo,
                isThai ? editConfig.filmPreset.labelTh : editConfig.filmPreset.labelEn, false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.rightMargin = KodaTheme.dp(this, 6f);
        filmBtn.setOnClickListener(v -> openFilmPicker());
        card.addView(filmBtn, lp2);

        LinearLayout capBtn = theme.buildSatinButton(this, R.drawable.ic_text,
                AppLang.t(isThai, "EXIF/ชื่อกล้อง", "EXIF Stamp"), false);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f);
        capBtn.setOnClickListener(v -> openCaptionPrompt());
        card.addView(capBtn, lp3);
        return card;
    }

    private LinearLayout buildActionDock() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout pickBtn = theme.buildSatinButton(this, R.drawable.ic_camera,
                AppLang.t(isThai, "เลือกรูปภาพ", "Pick Photo"), true);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = KodaTheme.dp(this, 6f);
        pickBtn.setOnClickListener(v -> pickPhoto());
        row.addView(pickBtn, lp1);

        LinearLayout expBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "บันทึก PNG ไร้ลายน้ำ", "Export Clean PNG"), false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f);
        lp2.leftMargin = KodaTheme.dp(this, 6f);
        expBtn.setOnClickListener(v -> exportPhoto());
        row.addView(expBtn, lp2);
        return row;
    }

    private void pickPhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_PICK_PHOTO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            loadPhoto(data.getData());
        }
    }

    private void loadPhoto(Uri uri) {
        try {
            LoadedPhoto loaded = KodaRenderer.loadPhotoAndExif(this, uri);
            if (sourceBitmap != null && !sourceBitmap.isRecycled()) sourceBitmap.recycle();
            sourceBitmap = loaded.bitmap;
            activeExif = loaded.exif;
            refreshPreviewBitmap();
        } catch (Exception ex) {
            Toast.makeText(this, "Load failed: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void refreshPreviewBitmap() {
        if (previewView == null) return;
        String hint = AppLang.t(isThai, "แตะ 'เลือกรูปภาพ' เพื่อใส่กรอบฟิล์ม & ค่ากล้อง EXIF",
                "Tap 'Pick Photo' to add film frame & real EXIF");
        if (sourceBitmap == null) {
            previewView.setPreview(null, hint);
            return;
        }
        if (renderedPreview != null && !renderedPreview.isRecycled()) renderedPreview.recycle();
        renderedPreview = KodaRenderer.renderFramedOutput(sourceBitmap, activeExif, editConfig, false);
        previewView.setPreview(renderedPreview, hint);
    }

    private void openFramePicker() {
        FrameStyle[] styles = FrameStyle.values();
        String[] labels = new String[styles.length];
        for (int i = 0; i < styles.length; i++) {
            String base = isThai ? styles[i].labelTh : styles[i].labelEn;
            labels[i] = styles[i].proOnly ? (base + " [PRO / Ad]") : base;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกสไตล์กรอบฟิล์ม", "Select Frame Style"))
                .setItems(labels, (d, idx) -> {
                    FrameStyle chosen = styles[idx];
                    if (chosen.proOnly && !proManager.canUseProPresetsOr4k()) {
                        showProOrRewardDialog();
                        return;
                    }
                    editConfig.frameStyle = chosen;
                    rebuildUi();
                })
                .show();
    }

    private void openFilmPicker() {
        FilmPreset[] presets = FilmPreset.values();
        String[] labels = new String[presets.length];
        for (int i = 0; i < presets.length; i++) {
            String base = isThai ? presets[i].labelTh : presets[i].labelEn;
            labels[i] = presets[i].proOnly ? (base + " [PRO / Ad]") : base;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกโทนฟิล์ม", "Select Analog Film Look"))
                .setItems(labels, (d, idx) -> {
                    FilmPreset chosen = presets[idx];
                    if (chosen.proOnly && !proManager.canUseProPresetsOr4k()) {
                        showProOrRewardDialog();
                        return;
                    }
                    editConfig.filmPreset = chosen;
                    rebuildUi();
                })
                .show();
    }

    private void openCaptionPrompt() {
        EditText et = new EditText(this);
        et.setText(editConfig.customCaption);
        et.setHint(KodaCore.buildExifCameraLine(activeExif, null));
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ชื่อกล้อง / ข้อความใต้ภาพ", "Custom Camera Label or Caption"))
                .setView(et)
                .setNeutralButton(editConfig.showExifFooter
                        ? AppLang.t(isThai, "ซ่อน EXIF", "Hide EXIF")
                        : AppLang.t(isThai, "แสดง EXIF", "Show EXIF"), (d, w) -> {
                    editConfig.showExifFooter = !editConfig.showExifFooter;
                    refreshPreviewBitmap();
                })
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "ตกลง", "Apply"), (d, w) -> {
                    editConfig.customCaption = et.getText().toString().trim();
                    refreshPreviewBitmap();
                })
                .show();
    }

    private void exportPhoto() {
        if (sourceBitmap == null) {
            Toast.makeText(this, AppLang.t(isThai, "กรุณาเลือกรูปภาพก่อน", "Pick a photo first"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            boolean use4k = proManager.canUseProPresetsOr4k();
            Bitmap high = KodaRenderer.renderFramedOutput(sourceBitmap, activeExif, editConfig, use4k);
            File out = KodaRenderer.savePngExport(this, high);
            high.recycle();

            Uri uri = KodaShareProvider.buildUri(out.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "แชร์รูปกรอบฟิล์มไร้ลายน้ำ", "Share Clean Photo")));
        } catch (Exception ex) {
            Toast.makeText(this, "Export error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, editConfig.grainEnabled
                ? AppLang.t(isThai, "ปิดเกรนฟิล์ม", "Disable Film Grain")
                : AppLang.t(isThai, "เปิดเกรนฟิล์ม", "Enable Film Grain"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "สลับธีม: สว่าง / มืด", "Toggle Light / Dark"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "ปลดล็อกฟิล์ม Pro & 4K (" + proManager.getPriceLabel(true) + ")",
                "Unlock Pro Film & 4K (" + proManager.getPriceLabel(false) + ")"));
        popup.getMenu().add(0, 5, 4, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: editConfig.grainEnabled = !editConfig.grainEnabled; refreshPreviewBitmap(); return true;
                case 2: AppLang.toggleLang(this); rebuildUi(); return true;
                case 3: AppLang.toggleDark(this); rebuildUi(); return true;
                case 4: showProOrRewardDialog(); return true;
                case 5: proManager.restorePurchases(true); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void showProOrRewardDialog() {
        if (proManager.isPro()) {
            Toast.makeText(this, "KodaFrame Pro active", Toast.LENGTH_SHORT).show();
            return;
        }
        String price = proManager.getPriceLabel(isThai);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ปลดล็อกกรอบ 35mm + โทนฟิล์ม Pro & 4K", "Unlock Pro Films, 35mm & 4K"))
                .setMessage(AppLang.t(isThai,
                        "ดูโฆษณาสั้น 1 ครั้งเพื่อใช้ฟิล์ม Pro + กรอบ 35mm + ส่งออก 4K ฟรี 24 ชม. หรือซื้อถาวรเพียง " + price,
                        "Watch 1 short ad to unlock all Pro films, 35mm frame & 4K export for 24h, or unlock forever for " + price))
                .setNegativeButton(AppLang.t(isThai, "ซื้อถาวร " + price, "Unlock Pro " + price),
                        (d, w) -> proManager.launchPurchaseFlow(this, isThai))
                .setPositiveButton(AppLang.t(isThai, "ดูโฆษณา 24 ชม.", "Watch Ad (24h)"), (d, w) ->
                        adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                            @Override
                            public void onRewardGranted() {
                                proManager.grant24hProPass();
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "ปลดล็อก 24 ชม. แล้ว", "24h Pro Pass Active"),
                                        Toast.LENGTH_SHORT).show();
                                refreshTopPill();
                            }

                            @Override
                            public void onAdUnavailable() {
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "โฆษณากำลังโหลด โปรดลองอีกครั้ง", "Ad loading"),
                                        Toast.LENGTH_SHORT).show();
                            }
                        }))
                .show();
    }

    private void refreshTopPill() {
        if (statusPill == null) return;
        if (proManager.isPro()) statusPill.setText("PRO 4K");
        else if (proManager.canUseProPresetsOr4k()) statusPill.setText("24H PASS");
        else statusPill.setText(AppLang.t(isThai, "ไร้ลายน้ำ", "No Watermark"));
    }

    @Override
    protected void onDestroy() {
        if (proManager != null) proManager.destroy();
        if (sourceBitmap != null && !sourceBitmap.isRecycled()) sourceBitmap.recycle();
        if (renderedPreview != null && !renderedPreview.isRecycled()) renderedPreview.recycle();
        super.onDestroy();
    }
}
