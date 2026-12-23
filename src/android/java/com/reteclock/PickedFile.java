package com.reteclock;

import android.content.Context;
import android.net.Uri;

import com.reteclock.core.FontLibrary;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * A file somebody picked, brought into a library without ever being held in memory whole.
 *
 * It may be 32 MB, and gathering it in an array took more than twice that on a phone whose heap is
 * 48 MB (RFC-0020, finding 7). It is copied beside the library first and then moved in, so a copy
 * that fails half way leaves nothing behind there; one cut off by the end of the app is swept with
 * the abandoned uploads.
 */
final class PickedFile {

    static final String PREFIX = "picked-";

    private PickedFile() {
    }

    /** Copies what {@code uri} names into {@code library}, and returns the name it was given. */
    static String into(FontLibrary library, Context context, Uri uri, String name, int maxBytes)
            throws IOException {
        File staged = File.createTempFile(PREFIX, null, context.getCacheDir());
        try {
            copy(context, uri, staged, maxBytes);
            String stored = library.absorb(staged, name);
            if (stored == null) {
                throw new IOException("cannot store " + name);
            }
            return stored;
        } catch (SecurityException refused) {
            // The provider took its permission back.
            throw new IOException("cannot read " + uri);
        } finally {
            staged.delete();
        }
    }

    private static void copy(Context context, Uri uri, File to, int maxBytes) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IOException("cannot open " + uri);
        }
        try {
            OutputStream out = new FileOutputStream(to);
            try {
                byte[] buffer = new byte[8192];
                int read;
                long total = 0;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > maxBytes) {
                        throw new IOException("file larger than " + maxBytes + " bytes");
                    }
                    out.write(buffer, 0, read);
                }
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }
}
