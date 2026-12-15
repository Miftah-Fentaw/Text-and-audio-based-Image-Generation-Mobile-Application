package com.project.imagegeneration.data.media;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;

import androidx.annotation.RequiresApi;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Copies a downloaded image to the photo gallery or to a file other apps can open. Not for the main thread. */
public final class ImageExporter {

    private static final String ALBUM = "Media Hub";

    private ImageExporter() {
    }

    public static void saveToGallery(Context context, File image) throws IOException {
        String mimeType = mimeTypeOf(image);
        String name = "MediaHub_" + System.currentTimeMillis() + "." + extensionOf(mimeType);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(context, image, name, mimeType);
        } else {
            File album = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM);
            if (!album.isDirectory() && !album.mkdirs()) {
                throw new IOException("Cannot create " + album);
            }
            File target = new File(album, name);
            copy(image, new FileOutputStream(target));
            MediaScannerConnection.scanFile(context, new String[]{target.getPath()}, new String[]{mimeType}, null);
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private static void saveWithMediaStore(Context context, File image, String name, String mimeType) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        values.put(MediaStore.Images.Media.MIME_TYPE, mimeType);
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + ALBUM);
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            throw new IOException("The gallery refused the image");
        }
        try {
            copy(image, resolver.openOutputStream(uri));
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING, 0);
            resolver.update(uri, values, null, null);
        } catch (IOException e) {
            resolver.delete(uri, null, null);
            throw e;
        }
    }

    /** Returns a content Uri that can be granted to another app. */
    public static Uri prepareForSharing(Context context, File image) throws IOException {
        return prepareForSharing(context, image, "media_hub");
    }

    /** The same, under a name of its own, so several images can be shared at once. */
    public static Uri prepareForSharing(Context context, File image, String name) throws IOException {
        File folder = new File(context.getCacheDir(), "shared");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new IOException("Cannot create " + folder);
        }
        File target = new File(folder, name + "." + extensionOf(mimeTypeOf(image)));
        copy(image, new FileOutputStream(target));
        return FileProvider.getUriForFile(context, context.getPackageName() + ".files", target);
    }

    private static String mimeTypeOf(File image) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(image.getPath(), options);
        if (options.outMimeType == null) {
            throw new IOException("Not an image");
        }
        return options.outMimeType;
    }

    private static String extensionOf(String mimeType) {
        String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
        return extension != null ? extension : "png";
    }

    private static void copy(File source, OutputStream target) throws IOException {
        if (target == null) {
            throw new IOException("Cannot write the image");
        }
        try (InputStream in = new FileInputStream(source); OutputStream out = target) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }
}
