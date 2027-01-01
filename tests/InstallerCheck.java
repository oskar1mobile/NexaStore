package de.oskar1mobile.nexastore;

import java.io.*;
import java.util.Arrays;

public class InstallerCheck {
  static void check(boolean ok) {
    if (!ok) throw new AssertionError();
  }

  static void reject(byte[] input, int limit) throws Exception {
    try {
      ApkChecks.copy(new ByteArrayInputStream(input), new ByteArrayOutputStream(), limit, n -> {});
      throw new AssertionError();
    } catch (IOException expected) {
    }
  }

  public static void main(String[] args) throws Exception {
    check(ApkChecks.block("A", "A", "A", 4, 3, 35, 29) == null);
    check(ApkChecks.block("A", null, null, 1, -1, 29, 29) == null);
    check(ApkChecks.block("A", null, "A", 3, 3, 35, 29) == null);
    check(ApkChecks.block("A", "B", null, 3, -1, 35, 29) != null);
    check(ApkChecks.block("A", null, "B", 3, 2, 35, 29) != null);
    check(ApkChecks.block("A", null, "A", 2, 3, 35, 29) != null);
    check(ApkChecks.block("", null, null, 2, -1, 35, 29) != null);
    check(ApkChecks.block("A", null, null, 2, -1, 29, 30) != null);
    reject(new byte[0], 100);
    reject(new byte[65537], 65536);
    byte[] input = new byte[65537];
    input[65536] = 3;
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    int[] progress = {0};
    byte[] digest =
        ApkChecks.copy(new ByteArrayInputStream(input), output, input.length, n -> progress[0] = n);
    check(progress[0] == input.length);
    check(Arrays.equals(output.toByteArray(), input));
    check(Arrays.equals(digest, java.security.MessageDigest.getInstance("SHA-256").digest(input)));
    System.out.println("13 installer checks passed");
    for (String path : args) {
      try (FileInputStream in = new FileInputStream(path)) {
        byte[] result = ApkChecks.copy(in, new ByteArrayOutputStream(), ApkChecks.LIMIT, n -> {});
        for (byte b : result) System.out.printf("%02x", b & 255);
        System.out.println("  " + path);
      }
    }
  }
}
