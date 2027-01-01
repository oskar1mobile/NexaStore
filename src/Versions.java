package de.oskar1mobile.nexastore;

final class Versions {
  static boolean wifiChannel(String id, String tag, boolean preview) {
    if ("app.wifianalyzer".equals(id)) return !preview && !tag.startsWith("nexa-");
    if (!"app.wifianalyzer.beta".equals(id)) return true;
    String version = release(tag, preview, true);
    return version != null && (tag.startsWith("nexa-v") ? !newer("0.7.1", version) : preview && !newer("0.4.0", version));
  }

  static int percent(int received, long total) {
    return total <= 0 ? -1 : (int) Math.min(100, 100L * received / total);
  }

  static String release(String tag, boolean preview, boolean enabled) {
    if (preview && !enabled) return null;
    String number = tag.replaceFirst("^(nexa-)?v", "");
    if (preview) number = number.replaceFirst("-beta$", "");
    return number.matches("[0-9]{1,8}(\\.[0-9]{1,8}){0,3}") ? number : null;
  }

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
