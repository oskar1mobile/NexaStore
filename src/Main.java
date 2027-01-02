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

  App[] apps = catalog();

  static App[] catalog() {
    return new App[] {
      new App(
          "Schnittfix",
          "de.schnittfix.local",
          "Schnittfix",
          "Video · Stille und Pausen aus MP4-Clips entfernen.",
          "0.2",
          2,
          "c60703182ad304632827fdd1e808f951ff3b3744cdc6f96acf7b49de2d7e39fc",
          "9081c07f307558bc220d6818ee6791e9869b3a61b8c86efc3c3b75c0f274ed87",
          "/releases/download/v0.2/Schnittfix-0.2.apk"),
      new App(
          "Wifi-Analyzer",
          "app.wifianalyzer",
          "WLAN-Analyzer (Altversion)",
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
          "0.11",
          12,
          "",
          "",
          ""),
      new App(
          "Wifi-Analyzer", "app.wifianalyzer.beta", "Nexa Analyzer",
          "WLAN und Mobilfunk · Signalqualität, Kanäle und Speedtest.",
          "0.7.1", 8, "17aa739113ba3574aa730133e4a08163e34d26cd7161bef76ad3935225b15949", "a1acf452929e9a7c59501cd2f8bddbaa739903ccc03c9f2023c70447af5e1069", "/releases/download/nexa-v0.7.1/Nexa-Analyzer-0.7.1.apk")
    };
  }

  final ExecutorService worker = Executors.newSingleThreadExecutor();
  LinearLayout list, tabs;
  TextView status;
  ProgressBar progress;
  CheckBox beta;
  final String[] originalVersions = {apps[0].version, apps[1].version, apps[2].version, apps[3].version};
  final String[] originalUrls = {apps[0].url, apps[1].url, apps[2].url, apps[3].url};
  final String[] originalHashes = {apps[0].hash, apps[1].hash, apps[2].hash, apps[3].hash};
  final int[] originalCodes = {apps[0].code, apps[1].code, apps[2].code, apps[3].code};
  EditText search;
  int filter;
  boolean running, visible;
  App ready;
  boolean checking, complete;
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
    label(top, "0.11", 13, LIME, true);
    LinearLayout tools = box(page, true, 16);
    button(
        tools,
        "Paket öffnen",
        true,
        () -> startActivityForResult(new Intent(this, Installer.class), 44));
    button(tools, "Quellen", false, this::sources);
    LinearLayout options = box(page, true, 8);
    button(options, "Downloads", false, this::history);
    button(options, "Einstellungen", false, this::settings);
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

    button(box(page, true, 18), "Nach Updates suchen", false, () -> check());
    label(
        page,
        "Die Update-Suche nutzt GitHub. Downloads starten nur auf deinen"
            + " Wunsch. Alle Apps verwenden Testschlüssel.",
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
    if (getIntent().getBooleanExtra("updates", false)) filter = 2;
    if (prefs().getBoolean("startup", true) || filter == 2) check();
    else draw();
  }

  protected void onResume() {
    super.onResume();
    visible = true;
    draw();
    if (ready != null) {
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

  static String signer(PackageInfo p) {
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
      if (a == apps[1] && pi == null) continue;
      boolean update = !a.hash.isEmpty() &&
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
        TextView icon = label(row, a == apps[0] ? "✂" : (a == apps[1] || a == apps[3]) ? "Wi" : "N", 22, BG, true);
        icon.setBackground(shape((a == apps[1] || a == apps[3]) ? 0xff80caff : LIME, 15));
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
      if (valid && (pi == null || update) && (a != apps[3] || !a.hash.isEmpty())) {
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
      if (a != apps[1] && valid)
        button(box(card, true, 8), "In Obtainium hinzufügen", false, () -> obtain(a));
      button(box(card, true, 8), "Feedback & Support", false, () -> support(a));
      if ((a == apps[1] || a == apps[3])) button(box(card, true, 8), "WLAN-Hilfe", false, () -> wifiHelp(a));
    }
    if (list.getChildCount() == 0)
      label(
          list,
          !term.isEmpty()
              ? "Keine Treffer."
              : filter == 1
                  ? "Keine Katalog-App installiert."
                  : UpdateStatus.empty(checking, complete),
          16,
          WHITE,
          false);
  }

  void support(App app) {
    String[] choices = {
      "Hilfe anfragen", "Fehler melden", "Idee vorschlagen", "Bisherige Beiträge ansehen"
    };
    new AlertDialog.Builder(this)
        .setTitle(app.name + " · Feedback & Support")
        .setItems(
            choices,
            (dialog, index) -> {
              Uri issues = Uri.parse(ROOT + app.repo + "/issues");
              if (index == 3) {
                launch(new Intent(Intent.ACTION_VIEW, issues));
                return;
              }
              String[] templates = {
                "Meine Frage\n\nDas habe ich schon versucht\n",
                "So tritt der Fehler auf\n1. \n\nErwartetes Ergebnis\n\nTatsächliches Ergebnis\n",
                "Mein Vorschlag\n\nDabei würde er helfen\n"
              };
              PackageInfo current = installed(app);
              String version = current == null ? "nicht installiert" : current.versionName;
              Uri draft =
                  issues
                      .buildUpon()
                      .appendPath("new")
                      .appendQueryParameter("title", "[" + choices[index] + "] ")
                      .appendQueryParameter(
                          "body", templates[index] + "\n" + app.name + " · " + version)
                      .build();
              new AlertDialog.Builder(this)
                  .setTitle(choices[index])
                  .setMessage(
                      "GitHub öffnet einen Entwurf mit dem App-Namen und der Version ("
                          + version
                          + "). Zum Absenden brauchst du ein GitHub-Konto. Dein Beitrag ist danach"
                          + " öffentlich.\n\n"
                          + "Lass Passwörter, WLAN-Namen, Geräteadressen und persönliche Daten weg."
                          + " Prüfe auch Screenshots.")
                  .setPositiveButton(
                      "Zu GitHub", (d, w) -> launch(new Intent(Intent.ACTION_VIEW, draft)))
                  .setNegativeButton("Abbrechen", null)
                  .show();
            })
        .setNegativeButton("Schließen", null)
        .show();
  }

  void wifiHelp(App app) {
    String[] topics = {
      "Keine Netze sichtbar",
      "Schwacher Empfang",
      "Welchen Kanal wählen?",
      "Gutes Signal, langsames Internet"
    };
    String[] tips = {
      "Schalte den Demo-Modus aus. Prüfe, ob WLAN und Standortdienste aktiv sind. Erlaube dem"
          + " Analyzer beim Verwenden den genauen Standort. Öffne die App erneut und starte"
          + " einen Scan.",
      "Miss direkt am Router und dann am Problemort. Vergleiche denselben Zugangspunkt im selben"
          + " Frequenzband. −55 dBm ist stärker als −75 dBm.\n\n"
          + "Teste bei deutlichem Abfall eine freiere Routerposition oder einen Mesh-Punkt auf"
          + " halber Strecke mit gutem Empfang.",
      "Öffne das Kanaldiagramm im Analyzer. Vergleiche mehrere frische Scans am selben Ort."
          + " Achte auf starke überlappende Netze und die Kanalbreite.\n\n"
          + "Wechselt die Empfehlung ständig, lass die Automatik aktiv. Vergleiche bei einem"
          + " Wechsel die Leistung vorher und nachher.",
      "Teste am selben Ort mit einem zweiten Gerät. Vergleiche danach mit einer LAN-Verbindung am"
          + " Router, falls möglich.\n\n"
          + "Ist auch LAN langsam, prüfe die Auslastung und den Internetanschluss. Ist nur WLAN"
          + " langsam, vergleiche die Frequenzbänder und das Kanaldiagramm."
    };
    new AlertDialog.Builder(this)
        .setTitle("WLAN-Hilfe")
        .setItems(
            topics,
            (dialog, index) -> {
              AlertDialog.Builder help =
                  new AlertDialog.Builder(this)
                      .setTitle(topics[index])
                      .setMessage(tips[index])
                      .setNegativeButton("Zurück", (d, w) -> wifiHelp(app))
                      .setNeutralButton("Support", (d, w) -> support(app));
              Intent open = getPackageManager().getLaunchIntentForPackage(app.id);
              if (open != null) help.setPositiveButton("Öffnen", (d, w) -> launch(open));
              help.show();
            })
        .setNegativeButton("Schließen", null)
        .show();
  }

  JSONObject obtainConfig(App app) throws JSONException {
    return new JSONObject().put("id", app.id).put("url", ROOT + app.repo)
        .put("author", "oskar1mobile").put("name", app.name);
  }

  void obtain(App app) {
    try {
      String link;
      if (app == null) {
        JSONArray configs = new JSONArray();
        for (int i : new int[]{0, 3, 2}) configs.put(obtainConfig(apps[i]));
        link = "obtainium://apps/" + Uri.encode(configs.toString());
      } else {
        link = "obtainium://app/" + Uri.encode(obtainConfig(app).toString());
      }
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
    } catch (ActivityNotFoundException e) {
      new AlertDialog.Builder(this).setTitle("Obtainium fehlt")
          .setMessage("Installiere Obtainium für die Updateprüfung über GitHub oder nutze NexaStore wie bisher.")
          .setPositiveButton("Zu Obtainium", (d,w) -> launch(new Intent(Intent.ACTION_VIEW,
              Uri.parse("https://obtainium.imranr.dev/"))))
          .setNegativeButton("Zurück", null).show();
    } catch (JSONException | SecurityException e) {
      message("Import konnte nicht gestartet werden.");
    }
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
      if (h.equals("api.github.com") && limited()) throw new IOException();
      HttpURLConnection c = (HttpURLConnection) u.openConnection();
      try {
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "NexaStore-Android/0.11");
        int rc = c.getResponseCode();
        if (rc == 404) throw new FileNotFoundException();
        if (rc >= 300 && rc < 400) {
          url = new URL(u, c.getHeaderField("Location")).toString();
          continue;
        }
        if (rc != 200) {
          if (h.equals("api.github.com")) {
            long until =
                UpdateStatus.retryAt(
                    rc,
                    c.getHeaderField("X-RateLimit-Remaining"),
                    c.getHeaderField("X-RateLimit-Reset"),
                    c.getHeaderField("Retry-After"),
                    System.currentTimeMillis());
            if (until > 0) prefs().edit().putLong("retryAt", until).apply();
          }
          throw new UpdateStatus.HttpError(rc);
        }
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

  boolean limited() {
    return prefs().getLong("retryAt", 0) > System.currentTimeMillis();
  }

  String waitMessage() {
    return "GitHub-Anfragelimit erreicht · Erneut versuchen ab "
        + new java.text.SimpleDateFormat("HH:mm:ss", Locale.GERMANY)
            .format(new Date(prefs().getLong("retryAt", 0)))
        + " Uhr";
  }

  void check() {
    if (running) {
      message("Bitte warte, bis der laufende Vorgang beendet ist.");
      return;
    }
    running = true;
    if (limited()) {
      complete = false;
      finishTask(waitMessage());
      return;
    }
    checking = true;
    complete = false;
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
          int errors = 0;
          StringBuilder details = new StringBuilder();
          for (App a : apps) {
            if (a == apps[1]) continue;
            try {
              ByteArrayOutputStream data = new ByteArrayOutputStream();
              fetch(
                  "https://api.github.com/repos/oskar1mobile/" + a.repo + "/releases?per_page=20",
                  data,
                  2097152,
                  null);
              String json = data.toString("UTF-8");
              JSONArray candidates = new JSONArray(json);
              JSONObject release = null;
              UpdateStatus.Scan scan = new UpdateStatus.Scan(a.version, includeBeta);
              for (int k = 0; k < candidates.length(); k++) {
                JSONObject item = candidates.getJSONObject(k);
                if (!Versions.wifiChannel(a.id, item.getString("tag_name"), item.getBoolean("prerelease"))) continue;
                if (scan.add(
                    item.getString("tag_name"),
                    item.getBoolean("prerelease"),
                    item.getBoolean("draft"))) release = item;
              }
              if (scan.readable != scan.eligible) errors++;
              if (!scan.note().isEmpty())
                details.append("\n").append(a.name).append(" · ").append(scan.note());
              if (release == null) continue;
              final String v = scan.best;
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
              if (!found) {
                errors++;
                details.append("\n").append(a.name).append(" · Keine passende APK mit SHA-256");
              }
            } catch (FileNotFoundException e) {
              errors++;
              details.append("\n").append(a.name).append(" · Release-Liste nicht erreichbar (404)");
            } catch (Exception e) {
              errors++;
              if (limited()) {
                details.append("\n").append(waitMessage());
                break;
              }
              details.append("\n").append(a.name).append(" · ").append(UpdateStatus.reason(e));
            }
          }
          final boolean success = errors == 0;
          String msg =
              (success ? "Release-Prüfung abgeschlossen" : "Prüfung unvollständig") + details;
          runOnUiThread(
              () -> {
                checking = false;
                complete = success;
                finishTask(msg);
                if (success && !isDestroyed()) notifyUpdates();
              });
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
                  record(a.name + " " + a.version, "Download geprüft");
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
                  record(a.name, error);
                  if (visible) message(error);
                });
          } finally {
            if (tmp != null) tmp.delete();
          }
        });
  }

  void confirm(App a) {
    startActivityForResult(new Intent(this, Installer.class).putExtra("verified", a.hash), 44);
  }

  SharedPreferences prefs() {
    return getPreferences(0);
  }

  void record(String name, String result) {
    String line =
        java.text.DateFormat.getDateTimeInstance(3, 3).format(new Date())
            + "  ·  "
            + name
            + "\n"
            + result;
    String[] old = prefs().getString("history", "").split("\n\n");
    for (int i = 0; i < Math.min(29, old.length); i++)
      if (!old[i].isEmpty()) line += "\n\n" + old[i];
    prefs().edit().putString("history", line).apply();
  }

  void history() {
    new AlertDialog.Builder(this)
        .setTitle("Downloads")
        .setMessage(prefs().getString("history", "Noch keine Downloads."))
        .setPositiveButton("Schließen", null)
        .setNeutralButton("Verlauf löschen", (d, w) -> prefs().edit().remove("history").apply())
        .show();
  }

  void settings() {
    LinearLayout panel = box(null, false, 0);
    panel.setPadding(dp(20), dp(10), dp(20), dp(14));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(panel);
    String[] keys = {"startup", "beta", "alerts"};
    String[] labels = {
      "Beim Start nach Updates suchen",
      "Beta-Versionen einbeziehen",
      "Bei gefundenen Updates benachrichtigen"
    };
    for (int i = 0; i < keys.length; i++) {
      String key = keys[i];
      CheckBox cb = new CheckBox(this);
      cb.setText(labels[i]);
      cb.setMinHeight(dp(52));
      cb.setTextColor(WHITE);
      cb.setChecked(prefs().getBoolean(key, i == 0));
      if (i == 1) cb.setEnabled(!running);
      cb.setOnCheckedChangeListener(
          (v, on) -> {
            prefs().edit().putBoolean(key, on).apply();
            if (key.equals("beta")) beta.setChecked(on);
            if (key.equals("alerts")) {
              if (!on) getSystemService(NotificationManager.class).cancel(5);
              else if (Build.VERSION.SDK_INT >= 33
                  && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                      != PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 55);
            }
          });
      panel.addView(cb);
    }
    label(
        panel,
        "Hinweise erscheinen nach einer Suche. Es läuft kein Hintergrunddienst.",
        14,
        MUTED,
        false);
    new AlertDialog.Builder(this)
        .setTitle("Einstellungen")
        .setView(scroll)
        .setPositiveButton("Fertig", null)
        .show();
  }

  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    super.onRequestPermissionsResult(code, names, results);
    if (code == 55 && (results.length == 0 || results[0] != PackageManager.PERMISSION_GRANTED)) {
      prefs().edit().putBoolean("alerts", false).apply();
      message("Android hat Benachrichtigungen nicht erlaubt.");
    }
  }

  void notifyUpdates() {
    if (!prefs().getBoolean("alerts", false)) return;
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (!nm.areNotificationsEnabled()) return;
    List<String> names = new ArrayList<>();
    for (App a : apps) {
      PackageInfo pi = installed(a);
      if (pi != null
          && !a.hash.isEmpty() && trusted(a, pi)
          && (a.code > 0
              ? pi.getLongVersionCode() < a.code
              : Versions.newer(a.version, pi.versionName))) names.add(a.name + " " + a.version);
    }
    if (names.isEmpty()) {
      nm.cancel(5);
      return;
    }
    nm.createNotificationChannel(
        new NotificationChannel("updates", "App-Updates", NotificationManager.IMPORTANCE_DEFAULT));
    PendingIntent open =
        PendingIntent.getActivity(
            this,
            5,
            new Intent(this, Main.class)
                .putExtra("updates", true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    nm.notify(
        5,
        new Notification.Builder(this, "updates")
            .setContentTitle("Updates verfügbar")
            .setContentText(String.join(", ", names))
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build());
  }

  Set<String> repos() {
    return new TreeSet<>(prefs().getStringSet("repos", Collections.emptySet()));
  }

  void sources() {
    LinearLayout panel = box(null, false, 0);
    panel.setPadding(dp(18), dp(8), dp(18), dp(10));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(panel);
    button(box(panel, true, 8), "Alle 3 in Obtainium hinzufügen", false, () -> obtain(null));
    label(panel, "Schnittfix, Nexa Analyzer und NexaStore · ohne Altversion und eigene Quellen", 14, MUTED, false);
    label(panel, "Öffentliche GitHub-Projekte", 17, LIME, true);
    label(
        panel,
        "Tippe auf ein Projekt, um seine Releases zu sehen. Prüfe vor dem Installieren die"
            + " Herkunft.",
        14,
        MUTED,
        false);
    EditText input = new EditText(this);
    input.setHint("Inhaber/Projekt oder GitHub-Link");
    input.setSingleLine(true);
    panel.addView(input);
    AlertDialog d =
        new AlertDialog.Builder(this)
            .setTitle("Quellen")
            .setView(scroll)
            .setPositiveButton("Fertig", null)
            .create();
    button(
        box(panel, true, 8),
        "Hinzufügen",
        true,
        () -> {
          String repo = Archive.repo(input.getText().toString());
          if (repo == null) {
            input.setError("Beispiel: oskar1mobile/Schnittfix");
            return;
          }
          Set<String> names = repos();
          names.add(repo);
          prefs().edit().putStringSet("repos", names).apply();
          d.dismiss();
          sources();
        });
    for (String repo : repos()) {
      label(panel, repo, 16, WHITE, true);
      LinearLayout row = box(panel, true, 4);
      button(
          row,
          "Releases",
          false,
          () -> {
            if (running) {
              message("Bitte laufende Prüfung abwarten.");
              return;
            }
            d.dismiss();
            releases(repo);
          });
      button(
          row,
          "Entfernen",
          false,
          () -> {
            Set<String> names = repos();
            names.remove(repo);
            prefs().edit().putStringSet("repos", names).apply();
            d.dismiss();
            sources();
          });
    }
    d.show();
  }

  void releases(String repo) {
    running = true;
    report = "Releases werden geladen …";
    draw();
    boolean previews = beta.isChecked();
    worker.execute(
        () -> {
          try {
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            fetch(
                "https://api.github.com/repos/" + repo + "/releases?per_page=10",
                data,
                2097152,
                null);
            JSONArray releases = new JSONArray(data.toString("UTF-8"));
            List<String> labels = new ArrayList<>(),
                urls = new ArrayList<>(),
                hashes = new ArrayList<>();
            for (int j = 0; j < releases.length(); j++) {
              JSONObject release = releases.getJSONObject(j);
              boolean preview = release.optBoolean("prerelease");
              if (release.optBoolean("draft") || preview && !previews) continue;
              JSONArray assets = release.getJSONArray("assets");
              for (int k = 0; k < assets.length(); k++) {
                JSONObject asset = assets.getJSONObject(k);
                String url = asset.getString("browser_download_url"),
                    hash = asset.optString("digest");
                if (!url.startsWith("https://github.com/" + repo + "/releases/download/")
                    || !url.endsWith(".apk")
                    || !hash.matches("sha256:[a-f0-9]{64}")) continue;
                labels.add(
                    (preview ? "Beta · " : "")
                        + release.optString("tag_name")
                        + " · "
                        + asset.getString("name"));
                urls.add(url);
                hashes.add(hash.substring(7));
              }
            }
            runOnUiThread(
                () -> {
                  finishTask(labels.isEmpty() ? "Keine APK mit SHA-256 gefunden." : repo);
                  if (!visible || labels.isEmpty()) return;
                  new AlertDialog.Builder(this)
                      .setTitle(repo)
                      .setItems(
                          labels.toArray(new String[0]),
                          (d, n) -> external(repo, urls.get(n), hashes.get(n)))
                      .setNegativeButton("Abbrechen", null)
                      .show();
                });
          } catch (Exception e) {
            runOnUiThread(() -> finishTask("Projekt oder Releases nicht erreichbar."));
          }
        });
  }

  void external(String repo, String url, String hash) {
    if (running) return;
    running = true;
    report = "Download · " + repo;
    draw();
    progress.setVisibility(View.VISIBLE);
    App item = new App(repo, "", repo, "", "", 0, hash, "", "");
    worker.execute(
        () -> {
          File tmp = null;
          try {
            tmp = File.createTempFile("external-", ".apk", getCacheDir());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (OutputStream out = new DigestOutputStream(new FileOutputStream(tmp), digest)) {
              fetch(url, out, ApkChecks.LIMIT, item);
            }
            if (!hash.equals(hex(digest.digest()))
                || !tmp.renameTo(new File(getCacheDir(), hash + ".apk"))) throw new IOException();
            runOnUiThread(
                () -> {
                  finishTask("GitHub-Prüfsumme stimmt");
                  record(repo, "Download geprüft");
                  if (visible) confirm(item);
                  else ready = item;
                });
          } catch (Exception e) {
            runOnUiThread(
                () -> {
                  finishTask("Download oder Prüfung fehlgeschlagen.");
                  record(repo, report);
                });
          } finally {
            if (tmp != null) tmp.delete();
          }
        });
  }
}
