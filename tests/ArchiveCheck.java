package de.oskar1mobile.nexastore;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

public class ArchiveCheck {
  static int count;

  static void expect(boolean ok) {
    if (!ok) throw new AssertionError();
    count++;
  }

  static void test(String ext, byte[] apk, int expected, String... names) throws Exception {
    File archive = File.createTempFile("example-", ext);
    try {
      try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(archive))) {
        for (String name : names) {
          zip.putNextEntry(new ZipEntry(name));
          zip.write(apk);
          zip.closeEntry();
        }
      }
      File dir;
      try (Archive a = new Archive()) {
        try {
          File file = a.unpack(archive);
          expect(
              expected > 0
                  && a.files.size() == expected
                  && a.total == apk.length * expected
                  && file.isDirectory() == (expected > 1));
        } catch (IOException e) {
          expect(expected < 0);
        }
        dir = a.dir;
      }
      expect(dir == null || !dir.exists());
    } finally {
      archive.delete();
    }
  }

  public static void main(String[] args) throws Exception {
    File f = new File(args[0]);
    byte[] apk = Files.readAllBytes(f.toPath());
    try (Archive a = new Archive()) {
      expect(a.unpack(f).equals(f));
    }
    test(".apks", apk, 2, "base.apk", "splits/config.apk");
    test(".apkm", apk, 1, "base.apk");
    test(".xapk", apk, 1, "manifest.json", "app.apk");
    test(".xapk", apk, -1, "app.apk", "data.obb");
    test(".apks", apk, -1, "../app.apk");
    test(".apkm", apk, -1, "app.apk", "APP.apk");
    test(".apkm", apk, -1, "meta.json");
    test(".apks", new byte[] {1, 2, 3}, -1, "fake.apk");
    expect("owner/name".equals(Archive.repo("https://github.com/owner/name.git")));
    expect("owner/name".equals(Archive.repo("owner/name/")));
    for (String s :
        new String[] {"x/..", "x/.", "https://bad.example/x/y", "a/b/c", "a/b?x", "a/%2F"})
      expect(Archive.repo(s) == null);
    System.out.println(count + " archive and source checks passed");
  }
}
