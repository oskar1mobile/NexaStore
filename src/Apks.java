package de.oskar1mobile.nexastore;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public class Apks extends ContentProvider {
  public boolean onCreate() {
    return true;
  }

  private File file(Uri uri) {
    String name = uri.getLastPathSegment();
    if (name == null || !name.matches("[a-f0-9]{64}\\.apk")) throw new IllegalArgumentException();
    return new File(getContext().getCacheDir(), name);
  }

  public String getType(Uri uri) {
    return "application/vnd.android.package-archive";
  }

  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    if (!"r".equals(mode)) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
  }

  public Cursor query(Uri uri, String[] fields, String s, String[] args, String sort) {
    File f = file(uri);
    if (fields == null) fields = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
    MatrixCursor c = new MatrixCursor(fields);
    MatrixCursor.RowBuilder row = c.newRow();
    for (String col : fields) {
      if (OpenableColumns.SIZE.equals(col)) row.add(f.length());
      else if (OpenableColumns.DISPLAY_NAME.equals(col)) row.add(f.getName());
      else row.add(null);
    }
    return c;
  }

  public Uri insert(Uri u, ContentValues v) {
    throw new UnsupportedOperationException();
  }

  public int update(Uri u, ContentValues v, String s, String[] a) {
    throw new UnsupportedOperationException();
  }

  public int delete(Uri u, String s, String[] a) {
    throw new UnsupportedOperationException();
  }
}
