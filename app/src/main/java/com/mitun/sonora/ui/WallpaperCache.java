package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;

/** One private 96×54 bundled-scene blur, read/written only by the wallpaper worker. */
public final class WallpaperCache {
    private WallpaperCache() { }

    private static AtomicFile file(Context context) {
        return new AtomicFile(new File(context.getCacheDir(), "wallpaper-preview"));
    }

    public static synchronized Bitmap read(Context context, String key) {
        try (DataInputStream stream = new DataInputStream(file(context).openRead())) {
            if (!key.equals(stream.readUTF())) return null;
            byte[] bytes = new byte[32768];
            int length = 0;
            int count;
            while (length < bytes.length && (count = stream.read(bytes, length, bytes.length - length)) > 0) {
                length += count;
            }
            if (stream.read() != -1) return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, length, bounds);
            if (bounds.outWidth != 96 || bounds.outHeight != 54) return null;
            return BitmapFactory.decodeByteArray(bytes, 0, length);
        } catch (java.io.FileNotFoundException missing) {
            return null;
        } catch (Exception | OutOfMemoryError error) {
            android.util.Log.w("Sonora", "Wallpaper cache read failed (" + error.getClass().getSimpleName() + ")");
            return null;
        }
    }

    public static synchronized void write(Context context, String key, Bitmap blur) {
        AtomicFile cache = file(context);
        FileOutputStream output = null;
        try {
            output = cache.startWrite();
            DataOutputStream stream = new DataOutputStream(output);
            stream.writeUTF(key);
            if (!blur.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw new java.io.IOException("Preview encoding failed");
            }
            stream.flush();
            cache.finishWrite(output);
        } catch (Exception | OutOfMemoryError error) {
            android.util.Log.w("Sonora", "Wallpaper cache write failed (" + error.getClass().getSimpleName() + ")");
            if (output != null) cache.failWrite(output);
        }
    }
}
