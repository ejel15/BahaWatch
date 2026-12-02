package com.dlsu.bahawatch.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight asynchronous image loader with EXIF orientation correction and
 * in-memory LRU caching for locally captured CameraX and gallery flood photos.
 */
public final class ImageLoader {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE;

    static {
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSizeKb = Math.max(4096, maxKb / 8);
        CACHE = new LruCache<String, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    private ImageLoader() { }

    public static boolean hasValidPhoto(@Nullable String path) {
        if (path == null || path.trim().isEmpty()) return false;
        File f = new File(path);
        return f.exists() && f.length() > 0;
    }

    /** Loads a local JPEG/PNG into an ImageView off the UI thread with downsampling. */
    public static void loadInto(ImageView target, String path, int reqWidth, int reqHeight) {
        if (!hasValidPhoto(path)) return;
        String key = path + "_" + reqWidth + "x" + reqHeight;
        target.setTag(key);

        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }

        EXECUTOR.execute(() -> {
            Bitmap bmp = decodeSampledWithExif(path, reqWidth, reqHeight);
            if (bmp == null) return;
            CACHE.put(key, bmp);
            MAIN.post(() -> {
                if (key.equals(target.getTag())) {
                    target.setImageBitmap(bmp);
                }
            });
        });
    }

    @Nullable
    public static Bitmap decodeSampledWithExif(String path, int reqWidth, int reqHeight) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, opts);
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null;

        opts.inSampleSize = calculateInSampleSize(opts, reqWidth, reqHeight);
        opts.inJustDecodeBounds = false;
        Bitmap raw = BitmapFactory.decodeFile(path, opts);
        if (raw == null) return null;

        int rotation = readExifRotation(path);
        if (rotation == 0) return raw;

        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), matrix, true);
        if (rotated != raw) raw.recycle();
        return rotated;
    }

    private static int readExifRotation(String path) {
        try {
            ExifInterface exif = new ExifInterface(path);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException ignored) {
            return 0;
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options opts, int reqW, int reqH) {
        int height = opts.outHeight;
        int width = opts.outWidth;
        int inSampleSize = 1;
        if (height > reqH || width > reqW) {
            int halfH = height / 2;
            int halfW = width / 2;
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
