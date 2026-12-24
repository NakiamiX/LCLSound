package com.lclsound.player;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Zero-dependency ContentProvider serving only downloaded update APKs from
 * {@code <cacheDir>/updates/} for Android 7.0+ (API 24+) package installation.
 */
public final class UpdateApkProvider extends ContentProvider {
    private static final String SUBDIR = "updates";
    private static final String MIME_APK = "application/vnd.android.package-archive";

    public static Uri getUriForApk(Context ctx, File apkFile) {
        return new Uri.Builder()
                .scheme("content")
                .authority(ctx.getPackageName() + ".updateprovider")
                .appendPath(SUBDIR)
                .appendPath(apkFile.getName())
                .build();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    private File resolveSafeFile(Uri uri) throws FileNotFoundException {
        Context ctx = getContext();
        if (ctx == null || uri == null) throw new FileNotFoundException("Invalid URI");
        String fileName = uri.getLastPathSegment();
        if (fileName == null || fileName.isEmpty() || !fileName.endsWith(".apk")) {
            throw new FileNotFoundException("Only APK files are exposed");
        }
        File baseDir = new File(ctx.getCacheDir(), SUBDIR);
        File target = new File(baseDir, fileName);
        try {
            String baseCanon = baseDir.getCanonicalPath() + File.separator;
            String targetCanon = target.getCanonicalPath();
            if (!targetCanon.startsWith(baseCanon) || !target.isFile()) {
                throw new FileNotFoundException("Disallowed path: " + fileName);
            }
            return target;
        } catch (IOException e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Read-only provider");
        File file = resolveSafeFile(uri);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return MIME_APK;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File file;
        try {
            file = resolveSafeFile(uri);
        } catch (FileNotFoundException e) {
            return null;
        }
        String[] cols = (projection != null && projection.length > 0)
                ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                row[i] = file.getName();
            } else if (OpenableColumns.SIZE.equals(cols[i])) {
                row[i] = file.length();
            } else {
                row[i] = null;
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
