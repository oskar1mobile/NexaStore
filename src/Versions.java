package de.oskar1mobile.nexastore;

final class Versions {
  static boolean newer(String left, String right) {
    if (left == null
        || right == null
        || !left.matches("[0-9]{1,8}(\\.[0-9]{1,8}){0,3}")
        || !right.matches("[0-9]{1,8}(\\.[0-9]{1,8}){0,3}")) return false;
    String[] l = left.split("\\."), r = right.split("\\.");
    for (int i = 0; i < Math.max(l.length, r.length); i++) {
      int a = i < l.length ? Integer.parseInt(l[i]) : 0,
          b = i < r.length ? Integer.parseInt(r[i]) : 0;
      if (a != b) return a > b;
    }
    return false;
  }
}
