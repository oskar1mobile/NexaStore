package de.oskar1mobile.nexastore;

import java.io.*;
import java.security.*;

final class ApkChecks {
  static final int LIMIT = 512 * 1024 * 1024;

  interface Meter {
    void report(int count);
  }

  static byte[] copy(InputStream in, OutputStream out, int limit, Meter meter) throws Exception {
    MessageDigest d = MessageDigest.getInstance("SHA-256");
    byte[] buffer = new byte[65536];
    int total = 0, n;
    while ((n = in.read(buffer)) != -1) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      if (n > limit - total) throw new IOException("size");
      out.write(buffer, 0, n);
      d.update(buffer, 0, n);
      total += n;
      meter.report(total);
    }
    if (total == 0) throw new IOException("empty");
    return d.digest();
  }

  static String block(
      String cert, String pinned, String existing, long code, long local, int sdk, int min) {
    if (cert == null || cert.isEmpty()) return "Keine eindeutige Signatur gefunden.";
    if (pinned != null && !cert.equals(pinned))
      return "Die Signatur passt nicht zum Store-Eintrag.";
    if (existing != null && !cert.equals(existing))
      return "Die installierte App hat eine andere Signatur.";
    if (local > code) return "Eine neuere Version ist bereits installiert.";
    if (min > sdk) return "Diese App braucht eine neuere Android-Version.";
    return null;
  }
}
