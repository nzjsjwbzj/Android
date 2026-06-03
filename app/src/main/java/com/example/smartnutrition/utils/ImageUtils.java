package com.example.smartnutrition.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Utility methods for image compression and encoding.
 */
public class ImageUtils {

    private static final String TAG = "ImageUtils";
    // Reduce max dimension to keep upload size small (Dify limit ~10MB)
    private static final int MAX_WIDTH = 512;
    private static final int MAX_HEIGHT = 512;
    private static final int JPEG_QUALITY = 70;

    /**
     * Load a bitmap from a URI, compress+resize, return JPEG bytes.
     *
     * @param context  Application context
     * @param imageUri URI of the image (from camera or gallery)
     * @return JPEG byte array, or null on failure
     */
    public static byte[] uriToBytes(Context context, Uri imageUri) {
        try {
            Bitmap bitmap = loadSampledBitmap(context, imageUri, MAX_WIDTH, MAX_HEIGHT);
            if (bitmap == null) return null;

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos);
            byte[] bytes = baos.toByteArray();

            bitmap.recycle();
            baos.close();

            Log.d(TAG, "Image compressed: " + bytes.length + " bytes");
            return bytes;
        } catch (IOException e) {
            Log.e(TAG, "Image encoding failed", e);
            return null;
        }
    }

    /**
     * Load a bitmap from a URI, compress+resize, encode to base64.
     * Used as fallback when file upload fails.
     */
    public static String uriToBase64(Context context, Uri imageUri) {
        byte[] bytes = uriToBytes(context, imageUri);
        if (bytes == null) return null;
        String base64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
        Log.d(TAG, "Base64 length: " + base64.length());
        return base64;
    }

    // ==================== Internals ====================

    private static Bitmap loadSampledBitmap(Context context, Uri uri,
                                            int maxWidth, int maxHeight) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, options);
        }

        options.inSampleSize = calculateInSampleSize(options, maxWidth, maxHeight);
        options.inJustDecodeBounds = false;

        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options,
                                             int reqWidth, int reqHeight) {
        int height = options.outHeight;
        int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
