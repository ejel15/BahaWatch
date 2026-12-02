package com.dlsu.bahawatch;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.api.LocationService;
import com.dlsu.bahawatch.api.OpenMeteoService;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.WeatherData;
import com.dlsu.bahawatch.util.AlertNotifier;
import com.dlsu.bahawatch.util.ImageLoader;
import com.dlsu.bahawatch.views.FloodPhotoView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.Random;

/**
 * Submit Flood Report screen featuring real CameraX live preview + JPEG capture,
 * gallery photo import, real GPS + reverse geocoding, MMDA flood depth picker,
 * and automatic nearby-place notification triggering upon submission.
 */
public class SubmitReportActivity extends AppCompatActivity {

    private final MaterialCardView[] depthCards = new MaterialCardView[Depth.COUNT];
    private int selectedDepth = -1;
    private boolean photoTaken = false;
    private boolean capturedViaLiveCamera = false;
    private String capturedPhotoPath = null;
    private boolean cameraBound = false;

    private double reportLat;
    private double reportLng;
    private String reportStreet;
    private String reportArea;

    private PreviewView cameraPreview;
    private ImageCapture imageCapture;
    private ImageView ivCapturedPhoto;
    private FloodPhotoView photoPreview;
    private View viewfinder, flash, shutter;
    private MaterialButton btnRetake, btnSubmit, btnGallery;
    private TextView tvSubmitHint, tvLocation, tvLocationMeta, tvCameraStatus;
    private TextInputEditText etNote;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCameraX();
                else tvCameraStatus.setText("Camera permission denied · use Gallery or simulated shutter");
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> refreshGps());

    private final ActivityResultLauncher<String> galleryPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePickedImage);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_report);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        cameraPreview = findViewById(R.id.camera_preview);
        ivCapturedPhoto = findViewById(R.id.iv_captured_photo);
        photoPreview = findViewById(R.id.photo_preview);
        photoPreview.setCornerRadiusDp(0);
        viewfinder = findViewById(R.id.layout_viewfinder);
        flash = findViewById(R.id.v_flash);
        shutter = findViewById(R.id.btn_shutter);
        btnRetake = findViewById(R.id.btn_retake);
        btnSubmit = findViewById(R.id.btn_submit);
        btnGallery = findViewById(R.id.btn_pick_gallery);
        tvSubmitHint = findViewById(R.id.tv_submit_hint);
        tvLocation = findViewById(R.id.tv_location);
        tvLocationMeta = findViewById(R.id.tv_location_meta);
        tvCameraStatus = findViewById(R.id.tv_camera_status);
        etNote = findViewById(R.id.et_note);

        // Initialize location from current cache then fetch live GPS
        reportLat = BahaWatchRepository.getUserLat();
        reportLng = BahaWatchRepository.getUserLng();
        reportStreet = BahaWatchRepository.getUserStreet();
        reportArea = BahaWatchRepository.getUserArea();
        bindLocationCard(BahaWatchRepository.getGpsAccuracyMeters(), BahaWatchRepository.isUsingLiveGps());

        findViewById(R.id.btn_refresh_gps).setOnClickListener(v -> {
            if (!LocationService.hasLocationPermission(this)) {
                locationPermissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            } else {
                refreshGps();
            }
        });

        shutter.setOnClickListener(v -> capturePhoto());
        btnRetake.setOnClickListener(v -> retakePhoto());
        btnGallery.setOnClickListener(v -> galleryPicker.launch("image/*"));

        buildDepthOptions();
        btnSubmit.setOnClickListener(v -> submit());
        updateSubmitState();

        // Start CameraX if permission granted, else prompt once
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCameraX();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }

        refreshGps();
        // Pre-warm live Open-Meteo weather in case user opened Report Flood before Home finished loading
        OpenMeteoService.fetchWeather(reportLat, reportLng, reportArea, false, data -> { });
    }

    private void startCameraX() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                CameraSelector selector = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                        ? CameraSelector.DEFAULT_BACK_CAMERA
                        : CameraSelector.DEFAULT_FRONT_CAMERA;

                provider.unbindAll();
                provider.bindToLifecycle(this, selector, preview, imageCapture);
                cameraBound = true;
                if (!photoTaken) {
                    cameraPreview.setVisibility(View.VISIBLE);
                    viewfinder.setVisibility(View.GONE);
                }
            } catch (Exception e) {
                cameraBound = false;
                cameraPreview.setVisibility(View.GONE);
                viewfinder.setVisibility(View.VISIBLE);
                tvCameraStatus.setText("No camera hardware · tap shutter or pick from Gallery");
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void capturePhoto() {
        triggerFlash();
        if (cameraBound && imageCapture != null) {
            File photoFile = createPhotoFile();
            ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(photoFile).build();
            shutter.setEnabled(false);
            imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this),
                    new ImageCapture.OnImageSavedCallback() {
                        @Override
                        public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                            shutter.setEnabled(true);
                            showCapturedRealPhoto(photoFile.getAbsolutePath(), true);
                        }

                        @Override
                        public void onError(@NonNull ImageCaptureException exc) {
                            shutter.setEnabled(true);
                            showFallbackPhoto();
                        }
                    });
        } else {
            showFallbackPhoto();
        }
    }

    private void handlePickedImage(Uri uri) {
        if (uri == null) return;
        File dest = createPhotoFile();
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) return;
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            showCapturedRealPhoto(dest.getAbsolutePath(), false);
        } catch (Exception e) {
            Toast.makeText(this, "Could not load selected photo.", Toast.LENGTH_SHORT).show();
        }
    }

    private File createPhotoFile() {
        File dir = new File(getFilesDir(), "report_photos");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, "flood_" + System.currentTimeMillis() + ".jpg");
    }

    private void showCapturedRealPhoto(String path, boolean fromLiveCamera) {
        capturedPhotoPath = path;
        capturedViaLiveCamera = fromLiveCamera;
        photoTaken = true;
        cameraPreview.setVisibility(View.GONE);
        viewfinder.setVisibility(View.GONE);
        photoPreview.setVisibility(View.GONE);
        ivCapturedPhoto.setVisibility(View.VISIBLE);
        ImageLoader.loadInto(ivCapturedPhoto, path, 900, 700);
        shutter.setVisibility(View.GONE);
        btnRetake.setVisibility(View.VISIBLE);
        updateSubmitState();
    }

    private void showFallbackPhoto() {
        capturedPhotoPath = null;
        capturedViaLiveCamera = false;
        photoTaken = true;
        cameraPreview.setVisibility(View.GONE);
        viewfinder.setVisibility(View.GONE);
        ivCapturedPhoto.setVisibility(View.GONE);
        photoPreview.setSeed(System.currentTimeMillis());
        photoPreview.setDepth(selectedDepth >= 0 ? selectedDepth : Depth.KNEE);
        photoPreview.setVisibility(View.VISIBLE);
        shutter.setVisibility(View.GONE);
        btnRetake.setVisibility(View.VISIBLE);
        updateSubmitState();
    }

    private void retakePhoto() {
        photoTaken = false;
        capturedViaLiveCamera = false;
        capturedPhotoPath = null;
        ivCapturedPhoto.setVisibility(View.GONE);
        photoPreview.setVisibility(View.GONE);
        if (cameraBound) {
            cameraPreview.setVisibility(View.VISIBLE);
            viewfinder.setVisibility(View.GONE);
        } else {
            cameraPreview.setVisibility(View.GONE);
            viewfinder.setVisibility(View.VISIBLE);
        }
        shutter.setVisibility(View.VISIBLE);
        btnRetake.setVisibility(View.GONE);
        updateSubmitState();
    }

    private void triggerFlash() {
        flash.setAlpha(0.85f);
        flash.animate().alpha(0f).setDuration(220).start();
    }

    private void refreshGps() {
        LocationService.fetchCurrentLocation(this, loc -> {
            if (isFinishing() || isDestroyed()) return;
            reportLat = loc.latitude;
            reportLng = loc.longitude;
            reportStreet = loc.street;
            reportArea = loc.area;
            bindLocationCard(loc.accuracyMeters, loc.liveGps);
        });
    }

    private void bindLocationCard(float accuracyMeters, boolean liveGps) {
        tvLocation.setText(reportStreet + ", " + reportArea);
        String prefix = liveGps
                ? String.format(Locale.US, "Live GPS · ±%.0f m", accuracyMeters)
                : "Metro Manila GPS · DLSU fallback";
        tvLocationMeta.setText(String.format(Locale.US, "%s · (%.4f, %.4f)", prefix, reportLat, reportLng));
    }

    private void buildDepthOptions() {
        LinearLayout row1 = findViewById(R.id.depth_row_1);
        LinearLayout row2 = findViewById(R.id.depth_row_2);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int d = 0; d < Depth.COUNT; d++) {
            LinearLayout row = d < 2 ? row1 : row2;
            MaterialCardView card = (MaterialCardView) inflater.inflate(R.layout.item_depth_option, row, false);
            card.findViewById(R.id.v_option_dot).setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Depth.color(this, d)));
            ((TextView) card.findViewById(R.id.tv_option_title)).setText(Depth.label(d));
            ((TextView) card.findViewById(R.id.tv_option_desc)).setText(Depth.description(d));
            final int depth = d;
            card.setOnClickListener(v -> selectDepth(depth));
            row.addView(card);
            depthCards[d] = card;
        }
    }

    private void selectDepth(int depth) {
        selectedDepth = depth;
        float dp = getResources().getDisplayMetrics().density;
        for (int d = 0; d < Depth.COUNT; d++) {
            MaterialCardView card = depthCards[d];
            boolean on = d == depth;
            card.setStrokeColor(on ? Depth.color(this, d) : ContextCompat.getColor(this, R.color.divider));
            card.setStrokeWidth((int) ((on ? 2.5f : 1f) * dp));
            card.setCardBackgroundColor(on
                    ? (Depth.color(this, d) & 0x00FFFFFF) | 0x26000000
                    : ContextCompat.getColor(this, R.color.surface));
        }
        if (photoTaken && capturedPhotoPath == null) photoPreview.setDepth(depth);
        updateSubmitState();
    }

    private void updateSubmitState() {
        boolean ready = photoTaken && selectedDepth >= 0;
        btnSubmit.setEnabled(ready);
        btnSubmit.setAlpha(ready ? 1.0f : 0.45f);
        if (!photoTaken && selectedDepth < 0) {
            tvSubmitHint.setText("Capture or choose a photo and select the flood depth");
        } else if (!photoTaken) {
            tvSubmitHint.setText("Add a flood photo as visual proof");
        } else if (selectedDepth < 0) {
            tvSubmitHint.setText("Choose how deep the flood is");
        } else {
            tvSubmitHint.setText("GPS coordinates & timestamp will be saved to BahaWatch");
        }
    }

    private void submit() {
        // 1. Anti-spam cooldown guard
        long waitSec = BahaWatchRepository.getRemainingCooldownSeconds();
        if (waitSec > 0) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Anti-Spam Cooldown")
                    .setMessage("To prevent fake flood spam, please wait " + waitSec
                            + " seconds before submitting another flood report.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        // 2. Live Open-Meteo weather cross-check (warn if reporting flood during dry weather)
        WeatherData weather = OpenMeteoService.getCachedWeather();
        float rainfall = weather != null ? weather.rainfallMmH : -1f;
        if (weather != null && weather.rainfallMmH < 0.5f) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Dry Weather Cross-Check")
                    .setMessage(String.format(
                            Locale.US,
                            "Live Open-Meteo weather shows %.1f mm/h (%s) right now.\n\n"
                                    + "Posting false flood alerts can get your report flagged and hidden by the community. "
                                    + "Is there genuinely standing floodwater at this location?",
                            weather.rainfallMmH, weather.condition
                    ))
                    .setPositiveButton("Yes, Flood Is Real", (d, w) -> persistAndFinish(rainfall))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }

        persistAndFinish(rainfall);
    }

    private void persistAndFinish(float rainfallMmH) {
        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        double lat = reportLat;
        double lng = reportLng;
        if (!BahaWatchRepository.isUsingLiveGps()) {
            Random rnd = new Random();
            lat += (rnd.nextDouble() - 0.5) * 0.0025;
            lng += (rnd.nextDouble() - 0.5) * 0.0025;
        }

        FloodReport report = BahaWatchRepository.submitReport(
                selectedDepth, note, capturedPhotoPath,
                capturedViaLiveCamera, rainfallMmH,
                lat, lng, reportStreet, reportArea
        );

        AlertNotifier.checkAndNotifyForReport(this, report);
        Toast.makeText(this, "Flood report posted. Nearby users can now verify it.", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        startActivity(intent);
        finish();
    }
}
