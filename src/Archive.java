package de.oskar1mobile.nexastore;

import java.io.*;
import java.util.*;
import java.util.zip.*;

final class Archive implements AutoCloseable {
  final List<File> files = new ArrayList<>();
  final List<byte[]> digests = new ArrayList<>();
  File dir;
  long total;

  static String repo(String raw) {
    String r =
        raw.trim()
            .replaceFirst("^https://github[.]com/", "")
            .replaceFirst("/$", "")
            .replaceFirst("[.]git$", "");
    return r.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}")
            && !r.endsWith("/.")
            && !r.endsWith("/..")
        ? r
        : null;
  }

  File unpack(File source) throws Exception {
    try (ZipFile zip = new ZipFile(source)) {
      if (zip.getEntry("AndroidManifest.xml") != null) return source;
      if (zip.size() > 512) throw new IOException("entries");
      Set<String> seen = new HashSet<>();
      Enumeration<? extends ZipEntry> entries = zip.entries();
      while (entries.hasMoreElements()) {
        ZipEntry e = entries.nextElement();
        String n = e.getName().toLowerCase(Locale.ROOT);
        if (n.startsWith("/") || n.contains("../") || n.contains("\\") || !seen.add(n))
          throw new IOException("path");
        if (e.isDirectory()) continue;
        if (n.endsWith(".obb")) throw new IOException("obb");
        if (!n.endsWith(".apk")) continue;
        if (files.size() >= 64 || e.getSize() <= 0 || e.getSize() > ApkChecks.LIMIT - total)
          throw new IOException("size");
        if (dir == null)
          dir =
              java.nio.file.Files.createTempDirectory(source.getParentFile().toPath(), "parts-")
                  .toFile();
        File f = new File(dir, "part" + files.size() + ".apk");
        files.add(f);
        try (InputStream in = zip.getInputStream(e);
            OutputStream out = new FileOutputStream(f)) {
          digests.add(ApkChecks.copy(in, out, ApkChecks.LIMIT - (int) total, x -> {}));
        }
        if (f.length() != e.getSize()) throw new IOException();
        total += f.length();
        try (ZipFile apk = new ZipFile(f)) {
          if (apk.getEntry("AndroidManifest.xml") == null) throw new IOException();
        }
      }
      if (files.isEmpty()) throw new IOException();
      return files.size() == 1 ? files.get(0) : dir;
    } catch (Exception e) {
      close();
      throw e;
    }
  }

  public void close() {
    for (File f : files) f.delete();
    if (dir != null) dir.delete();
  }
}
