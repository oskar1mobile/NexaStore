package de.oskar1mobile.nexastore;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class Main extends Activity {
  static final String ROOT = "https://github.com/oskar1mobile/", SELF = "de.oskar1mobile.nexastore";
  static final int LIME = 0xffbefa74,
      BG = 0xff0d1014,
      PANEL = 0xff1a1e25,
      SOFT = 0xff2a3039,
      MUTED = 0xffbac4cf,
      WHITE = 0xfff6f7fa;

  static class App {
    final String repo, id, name, desc, cert;
    volatile String url, hash, version;
    boolean preview;
    int code;

    App(String r, String i, String n, String d, String v, int c, String h, String s, String path) {
      repo = r;
      id = i;
      name = n;
      desc = d;
      version = v;
      code = c;
      hash = h;
      cert = s;
      url = ROOT + r + path;
    }
  }

  App[] apps = {
    new App(
        "Schnittfix",
        "de.schnittfix.local",
        "Schnittfix",
        "Video · Stille und Pausen aus MP4-Clips entfernen.",
        "0.2",
        2,
        "c60703182ad304632827fdd1e808f951ff3b3744cdc6f96acf7b49de2d7e39fc",
        "9081c07f307558bc220d6818ee6791e9869b3a61b8c86efc3c3b75c0f274ed87",
        "/raw/refs/heads/main/downloads/Schnittfix-0.2.apk"),
    new App(
        "Wifi-Analyzer",
        "app.wifianalyzer",
        "WLAN-Analyzer",
        "Netzwerk · Signalstärke und Funkkanäle vergleichen.",
        "0.1.0",
        1,
        "37dbd6aa1dd635f331a4c23b66108daaae9f615656bfb94a0a05acfd2fbae09d",
        "bf4e723c41179dc109cfa393c1c17d5d8ae043121351fc3e6e6ea6d83ea619da",
        "/releases/download/v0.1.0/WLAN-Analyzer.apk"),
    new App(
        "NexaStore",
        SELF,
        "NexaStore",
        "Store · Deine Android-Apps verwalten.",
        "0.3",
        3,
        "",
        "",
        "")
  };
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  LinearLayout list, tabs;
  TextView status;
  ProgressBar progress;
  CheckBox beta;
  final String[] originalVersions = {apps[0].version, apps[1].version, apps[2].version};
  final String[] originalUrls = {apps[0].url, apps[1].url, apps[2].url};
  final String[] originalHashes = {apps[0].hash, apps[1].hash, apps[2].hash};
  final int[] originalCodes = {apps[0].code, apps[1].code, apps[2].code};
  EditText search;
  int filter;
  boolean running, visible;
  App pending, ready;
  String report = "Lokaler Katalog";

  int dp(int value) {
    return Math.round(value * getResources().getDisplayMetrics().density);
  }

  GradientDrawable shape(int color, int r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(r));
    return g;
  }

  LinearLayout box(LinearLayout parent, boolean row, int gap) {
    LinearLayout b = new LinearLayout(this);
    b.setOrientation(row ? 0 : 1);
    b.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = dp(gap);
    if (parent != null) parent.addView(b, lp);
    return b;
  }

  TextView label(LinearLayout b, String str, int size, int color, boolean bold) {
    TextView v = new TextView(this);
    v.setText(str);
    v.setTextSize(size);
    v.setTextColor(color);
    if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setPadding(0, dp(3), 0, dp(3));
    b.addView(v);
    return v;
  }

  void grow(View v) {
    v.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
  }

  TextView button(LinearLayout b, String s, boolean active, Runnable action) {
    TextView v = label(b, s, 14, active ? BG : WHITE, true);
    grow(v);
    v.setGravity(Gravity.CENTER);
    v.setMinHeight(dp(48));
    v.setPadding(dp(3), dp(6), dp(3), dp(6));
    ((LinearLayout.LayoutParams) v.getLayoutParams()).setMargins(dp(2), 0, dp(2), 0);
    v.setBackground(shape(active ? LIME : SOFT, 24));
    v.setFocusable(true);
    v.setOnClickListener(x -> action.run());
    return v;
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(BG);
    scroll.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              i.getSystemWindowInsetLeft(),
              i.getSystemWindowInsetTop(),
              i.getSystemWindowInsetRight(),
              i.getSystemWindowInsetBottom());
          return i;
        });
    LinearLayout page = box(null, false, 0);
    scroll.addView(page);
    page.setPadding(dp(18), dp(16), dp(18), dp(28));
    LinearLayout top = box(page, true, 0);
    ImageView logo = new ImageView(this);
    logo.setImageResource(getApplicationInfo().icon);
    top.addView(logo, dp(44), dp(44));
    grow(label(top, " NexaStore", 26, WHITE, true));
    label(top, "DEV  0.3", 13, LIME, true);
    search = new EditText(this);
    search.setHint("Apps suchen");
    search.setHintTextColor(MUTED);
    search.setTextColor(WHITE);
    search.setSingleLine(true);
    search.setBackground(shape(PANEL, 18));
    search.setPadding(dp(18), dp(13), dp(18), dp(13));
    box(page, false, 18).addView(search);
    tabs = box(page, true, 14);
    status = label(page, "", 14, MUTED, false);
    status.setPadding(dp(4), dp(16), dp(4), 0);
    progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    progress.setProgressTintList(android.content.res.ColorStateList.valueOf(LIME));
    progress.setVisibility(View.GONE);
    page.addView(progress, -1, dp(14));
    list = box(page, false, 0);
    beta = new CheckBox(this);
    beta.setText("Auch Beta-Versionen suchen");
    beta.setTextColor(WHITE);
    beta.setMinHeight(dp(48));
    beta.setChecked(getPreferences(0).getBoolean("beta", false));
    beta.setOnCheckedChangeListener(
        (v, enabled) -> {
          getPreferences(0).edit().putBoolean("beta", enabled).apply();
          check();
        });
    box(page, false, 14).addView(beta);
    button(box(page, true, 18), "Nach Updates suchen", false, () -> check());
    label(
        page,
        "Beim Start fragt NexaStore GitHub nach neuen Releases. Downloads starten nur auf deinen"
            + " Wunsch. Alle drei Apps verwenden Testschlüssel.",
        14,
        MUTED,
        false);
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            draw();
          }
        });
    setContentView(scroll);
    page.setFocusableInTouchMode(true);
    page.requestFocus();
    check();
  }

  protected void onResume() {
    super.onResume();
    visible = true;
    draw();
    if (pending != null) {
      App a = pending;
      pending = null;
      if (getPackageManager().canRequestPackageInstalls()) install(a);
      else message("Installation wurde nicht erlaubt.");
    } else if (ready != null) {
      App a = ready;
      ready = null;
      confirm(a);
    }
  }

  protected void onPause() {
    visible = false;
    super.onPause();
  }

  protected void onDestroy() {
    worker.shutdownNow();
    super.onDestroy();
  }

  PackageInfo installed(App a) {
    try {
      return getPackageManager().getPackageInfo(a.id, PackageManager.GET_SIGNING_CERTIFICATES);
    } catch (PackageManager.NameNotFoundException e) {
      return null;
    }
  }

  static String hex(byte[] bytes) {
    StringBuilder b = new StringBuilder();
    for (byte v : bytes) b.append(String.format(Locale.ROOT, "%02x", v & 255));
    return b.toString();
  }

  String signer(PackageInfo p) {
    try {
      android.content.pm.Signature[] s = p.signingInfo.getApkContentsSigners();
      if (s.length == 1)
        return hex(MessageDigest.getInstance("SHA-256").digest(s[0].toByteArray()));
    } catch (Exception ignored) {
    }
    return "";
  }

  boolean trusted(App a, PackageInfo p) {
    String expect = a.id.equals(SELF) ? signer(installed(a)) : a.cert;
    return !expect.isEmpty() && expect.equals(signer(p));
  }

  void draw() {
    beta.setEnabled(!running);
    tabs.removeAllViews();
    list.removeAllViews();
    status.setText(report);
    String[] names = {"Alle", "Installiert", "Updates"};
    for (int j = 0; j < 3; j++) {
      final int k = j;
      button(
          tabs,
          names[j],
          filter == j,
          () -> {
            filter = k;
            draw();
          });
    }
    String term = search.getText().toString().trim().toLowerCase(Locale.ROOT);
    for (App a : apps) {
      PackageInfo pi = installed(a);
      boolean update =
          pi != null
              && (a.code > 0
                  ? pi.getLongVersionCode() < a.code
                  : Versions.newer(a.version, pi.versionName));
      if ((filter == 1 && pi == null)
          || (filter == 2 && !update)
          || !(a.name + " " + a.desc).toLowerCase(Locale.ROOT).contains(term)) continue;
      LinearLayout card = box(list, false, 14);
      card.setBackground(shape(a == apps[0] ? 0xff1c2b23 : PANEL, 22));
      card.setPadding(dp(16), dp(14), dp(16), dp(16));
      LinearLayout row = box(card, true, 0);
      if (pi != null && pi.applicationInfo != null) {
        ImageView installedIcon = new ImageView(this);
        installedIcon.setImageDrawable(pi.applicationInfo.loadIcon(getPackageManager()));
        row.addView(installedIcon, dp(50), dp(50));
      } else {
        TextView icon = label(row, a == apps[0] ? "✂" : a == apps[1] ? "Wi" : "N", 22, BG, true);
        icon.setBackground(shape(a == apps[1] ? 0xff80caff : LIME, 15));
        icon.setGravity(Gravity.CENTER);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(50)));
      }
      LinearLayout title = box(row, false, 0);
      grow(title);
      title.setPadding(dp(12), 0, 0, 0);
      label(title, a.name, 19, WHITE, true);
      label(
          title,
          pi == null
              ? "Version " + a.version
              : update ? pi.versionName + "  →  " + a.version : "Installiert · " + pi.versionName,
          14,
          LIME,
          false);
      label(card, a.desc, 15, MUTED, false);
      if (a.preview) label(card, "Vorabversion · Beta", 14, 0xffffba96, true);
      boolean valid = pi == null || trusted(a, pi);
      if (!valid) label(card, "Andere Signatur · Update gesperrt", 14, 0xffffba96, true);
      LinearLayout buttons = box(card, true, 10);
      if (valid && (pi == null || update)) {
        TextView get = button(buttons, update ? "Update" : "Laden", true, () -> download(a));
        get.setEnabled(!running);
        get.setAlpha(running ? .55f : 1f);
      } else if (pi != null && a != apps[2]) {
        button(
            buttons,
            "Öffnen",
            true,
            () -> launch(getPackageManager().getLaunchIntentForPackage(a.id)));
      }
      button(buttons, "Details", false, () -> detail(a));
      if (pi != null)
        button(
            buttons,
            "App-Info",
            false,
            () ->
                launch(
                    new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.id))));
    }
    if (list.getChildCount() == 0)
      label(
          list,
          term.isEmpty() ? "Keine Updates im geladenen Katalog." : "Keine Treffer.",
          16,
          WHITE,
          false);
  }

  void detail(App a) {
    new AlertDialog.Builder(this)
        .setTitle(a.name)
        .setMessage(
            a.desc
                + "\n\n"
                + a.id
                + "\nVersion "
                + a.version
                + (a.hash.isEmpty() ? "" : "\n\nSHA-256 der APK\n" + a.hash)
                + "\n\n"
                + "Testsignatur · Ein späterer Schlüsselwechsel kann eine Neuinstallation"
                + " erfordern.")
        .setPositiveButton("Schließen", null)
        .setNeutralButton(
            "GitHub", (d, w) -> launch(new Intent(Intent.ACTION_VIEW, Uri.parse(ROOT + a.repo))))
        .show();
  }

  void message(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  void launch(Intent i) {
    try {
      if (i == null) throw new ActivityNotFoundException();
      startActivity(i);
    } catch (Exception e) {
      message("Aktion auf diesem Gerät nicht verfügbar.");
    }
  }

  void fetch(String url, OutputStream out, int limit, App download) throws Exception {
    for (int redirects = 0; redirects < 6; redirects++) {
      URL u = new URL(url);
      String h = u.getHost();
      if (!"https".equals(u.getProtocol())
          || !(h.equals("github.com")
              || h.equals("api.github.com")
              || h.endsWith(".githubusercontent.com"))) throw new IOException();
      HttpURLConnection c = (HttpURLConnection) u.openConnection();
      try {
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "NexaStore-Android/0.3");
        int rc = c.getResponseCode();
        if (rc == 404) throw new FileNotFoundException();
        if (rc >= 300 && rc < 400) {
          url = new URL(u, c.getHeaderField("Location")).toString();
          continue;
        }
        if (rc != 200) throw new IOException();
        try (InputStream in = c.getInputStream()) {
          byte[] buffer = new byte[16384];
          int n, received = 0;
          long total = c.getContentLengthLong(), last = -1;
          while ((n = in.read(buffer)) != -1) {
            if ((limit -= n) < 0 || Thread.currentThread().isInterrupted()) throw new IOException();
            out.write(buffer, 0, n);
            received += n;
            if (download != null) {
              final int percent = Versions.percent(received, total);
              long mark = percent < 0 ? received / 262144 : percent;
              if (mark != last) {
                last = mark;
                final int size = received;
                runOnUiThread(
                    () -> {
                      if (isDestroyed()) return;
                      progress.setIndeterminate(percent < 0);
                      if (percent >= 0) progress.setProgress(percent);
                      report =
                          download.name
                              + " · "
                              + (percent < 0 ? ((size + 1023) / 1024) + " KiB" : percent + " %");
                      status.setText(report);
                    });
              }
            }
          }
        }
        return;
      } finally {
        c.disconnect();
      }
    }
    throw new IOException();
  }

  void check() {
    if (running) {
      message("Bitte warte, bis der laufende Vorgang beendet ist.");
      return;
    }
    running = true;
    final boolean includeBeta = beta.isChecked();
    for (int i = 0; i < apps.length; i++) {
      App a = apps[i];
      a.preview = false;
      a.url = originalUrls[i];
      a.hash = originalHashes[i];
      a.code = originalCodes[i];
      a.version = originalVersions[i];
    }
    report = "GitHub-Releases werden geprüft …";
    draw();
    worker.execute(
        () -> {
          int errors = 0, missing = 0;
          for (App a : apps) {
            try {
              ByteArrayOutputStream data = new ByteArrayOutputStream();
              fetch(
                  "https://api.github.com/repos/oskar1mobile/"
                      + a.repo
                      + (includeBeta ? "/releases?per_page=20" : "/releases/latest"),
                  data,
                  2097152,
                  null);
              String json = data.toString("UTF-8");
              JSONArray candidates =
                  includeBeta ? new JSONArray(json) : new JSONArray().put(new JSONObject(json));
              JSONObject release = null;
              String best = a.version;
              for (int k = 0; k < candidates.length(); k++) {
                JSONObject item = candidates.getJSONObject(k);
                if (item.optBoolean("draft")) continue;
                String candidate =
                    Versions.release(
                        item.optString("tag_name"), item.optBoolean("prerelease"), includeBeta);
                if (Versions.newer(candidate, best)) {
                  best = candidate;
                  release = item;
                }
              }
              if (candidates.length() == 0) missing++;
              if (release == null) continue;
              final String v = best;
              final boolean preview = release.optBoolean("prerelease");
              JSONArray assets = release.getJSONArray("assets");
              boolean found = false;
              for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                String url = asset.getString("browser_download_url"),
                    hash = asset.optString("digest");
                if (url.startsWith(ROOT + a.repo + "/releases/download/")
                    && url.endsWith(".apk")
                    && hash.matches("sha256:[0-9a-f]{64}")) {
                  runOnUiThread(
                      () -> {
                        a.url = url;
                        a.hash = hash.substring(7);
                        a.version = v;
                        a.preview = preview;
                        a.code = 0;
                      });
                  found = true;
                  break;
                }
              }
              if (!found) errors++;
            } catch (FileNotFoundException e) {
              missing++;
            } catch (Exception e) {
              errors++;
            }
          }
          String msg =
              (errors > 0
                      ? "Prüfung unvollständig · Fehler: " + errors
                      : "Release-Prüfung abgeschlossen")
                  + (missing > 0 ? " · Ohne Release: " + missing : "");
          runOnUiThread(() -> finishTask(msg));
        });
  }

  void finishTask(String s) {
    progress.setVisibility(View.GONE);
    running = false;
    report = s;
    if (!isDestroyed()) draw();
  }

  void download(App a) {
    if (running) return;
    progress.setVisibility(View.VISIBLE);
    progress.setIndeterminate(true);
    running = true;
    report = a.name + " wird geladen und geprüft …";
    draw();
    worker.execute(
        () -> {
          File tmp = null;
          try {
            tmp = File.createTempFile("download-", ".apk", getCacheDir());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (OutputStream out = new DigestOutputStream(new FileOutputStream(tmp), digest)) {
              fetch(a.url, out, 128 * 1024 * 1024, a);
            }
            if (!hex(digest.digest()).equals(a.hash)) throw new SecurityException();
            PackageInfo apk =
                getPackageManager()
                    .getPackageArchiveInfo(tmp.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo local = installed(a);
            if (apk == null
                || !a.id.equals(apk.packageName)
                || !a.version.equals(apk.versionName)
                || !trusted(a, apk)
                || (a.code != 0 && apk.getLongVersionCode() != a.code)
                || (local != null
                    && (!trusted(a, local)
                        || apk.getLongVersionCode() <= local.getLongVersionCode())))
              throw new SecurityException();
            if (!tmp.renameTo(new File(getCacheDir(), a.hash + ".apk"))) throw new IOException();
            runOnUiThread(
                () -> {
                  finishTask(a.name + " · APK geprüft");
                  if (visible) confirm(a);
                  else ready = a;
                });
          } catch (Exception e) {
            String error =
                e instanceof SecurityException
                    ? "Prüfung fehlgeschlagen. Installation gesperrt."
                    : "Download fehlgeschlagen. Prüfe Verbindung und Speicher.";
            runOnUiThread(
                () -> {
                  finishTask(error);
                  if (visible) message(error);
                });
          } finally {
            if (tmp != null) tmp.delete();
          }
        });
  }

  void confirm(App a) {
    new AlertDialog.Builder(this)
        .setTitle(a.name + " " + a.version)
        .setMessage(
            "Prüfsumme, Paketname, Version und Testsignatur stimmen. Android fragt vor der"
                + " Installation nach deiner Bestätigung.")
        .setPositiveButton(
            "Weiter",
            (d, w) -> {
              if (getPackageManager().canRequestPackageInstalls()) install(a);
              else {
                pending = a;
                launch(
                    new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + SELF)));
              }
            })
        .setNegativeButton("Abbrechen", null)
        .show();
  }

  void install(App a) {
    if (!new File(getCacheDir(), a.hash + ".apk").isFile()) {
      message("Bitte lade die APK erneut.");
      return;
    }
    Uri uri = Uri.parse("content://" + SELF + ".apks/" + a.hash + ".apk");
    launch(
        new Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }
}
