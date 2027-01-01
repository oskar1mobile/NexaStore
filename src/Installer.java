package de.oskar1mobile.nexastore;

import static de.oskar1mobile.nexastore.Main.*;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.pm.PackageInstaller.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.concurrent.*;

public class Installer extends Activity {
  static final String MIME = "application/vnd.android.package-archive";
  static final int PICK = 10, SETTINGS = 11;
  final ExecutorService work = Executors.newSingleThreadExecutor();
  static final ConcurrentHashMap<Integer, WeakReference<Installer>> active =
      new ConcurrentHashMap<>();
  LinearLayout page, body;
  ProgressBar bar;
  TextView status;
  Button action, close;
  volatile File apk;
  volatile boolean owned;
  boolean resumed, busy;
  String sha, id;
  volatile int session = -1;
  Intent confirmation;
  PackageInstaller manager;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  TextView text(LinearLayout parent, String value, int size, int color) {
    TextView t = new TextView(this);
    t.setText(value);
    t.setTextColor(color);
    t.setTextSize(size);
    t.setPadding(0, dp(5), 0, dp(5));
    if (size >= 20) t.setTypeface(Typeface.DEFAULT_BOLD);
    parent.addView(t, -1, -2);
    return t;
  }

  Button button(LinearLayout row, String name, int fill) {
    Button b = new Button(this);
    b.setText(name);
    b.setAllCaps(false);
    b.setTextSize(15);
    b.setTextColor(fill == LIME ? BG : WHITE);
    GradientDrawable shape = new GradientDrawable();
    shape.setColor(fill);
    shape.setCornerRadius(dp(26));
    b.setBackground(shape);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.setMargins(dp(3), dp(10), dp(3), dp(6));
    row.addView(b, lp);
    return b;
  }

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    manager = getPackageManager().getPackageInstaller();
    page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setBackgroundColor(BG);
    page.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              dp(18) + i.getSystemWindowInsetLeft(),
              dp(12) + i.getSystemWindowInsetTop(),
              dp(18) + i.getSystemWindowInsetRight(),
              dp(12) + i.getSystemWindowInsetBottom());
          return i;
        });
    text(page, "NEXASTORE   /   INSTALLER", 14, LIME);
    status = text(page, "APK auswählen", 21, WHITE);
    bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setProgressTintList(android.content.res.ColorStateList.valueOf(LIME));
    page.addView(bar, -1, dp(16));
    bar.setIndeterminate(true);
    ScrollView scroll = new ScrollView(this);
    body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(body);
    page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout row = new LinearLayout(this);
    page.addView(row, -1, -2);
    close = button(row, "Abbrechen", SOFT);
    close.setOnClickListener(v -> finish());
    action = button(row, "Installieren", LIME);
    action.setVisibility(View.GONE);
    action.setFilterTouchesWhenObscured(true);
    action.setOnClickListener(v -> requestInstall());
    setContentView(page);
    if (state != null && state.getInt("session", -1) >= 0) {
      session = state.getInt("session");
      active.put(session, new WeakReference<>(this));
      if (manager.getSessionInfo(session) == null)
        done("Bitte Installationsstatus in Android prüfen.");
      else status.setText("Android-Installation läuft …");
      return;
    }
    Intent i = getIntent();
    if (Intent.ACTION_VIEW.equals(i.getAction())) read(i.getData(), null);
    else if (SELF.equals(getCallingPackage())) {
      String hash = i.getStringExtra("verified");
      if (hash != null && hash.matches("[a-f0-9]{64}")) read(null, hash);
      else if (state == null) {
        try {
          startActivityForResult(
              new Intent(Intent.ACTION_OPEN_DOCUMENT)
                  .addCategory(Intent.CATEGORY_OPENABLE)
                  .setType("*/*"),
              PICK);
        } catch (Exception e) {
          done("Kein Dateimanager verfügbar.");
        }
      } else if (state.getParcelable("uri") != null) read(state.getParcelable("uri"), null);
      else done("Bitte wähle die APK erneut aus.");
    } else done("Bitte öffne eine APK aus dem Store oder dem Dateimanager.");
  }

  final Archive archive = new Archive();
  Uri source;

  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putInt("session", session);
    b.putParcelable("uri", source);
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == PICK) {
      if (result != RESULT_OK || data == null) {
        finish();
        return;
      }
      read(data.getData(), null);
    } else if (request == SETTINGS) {
      if (getPackageManager().canRequestPackageInstalls()) requestInstall();
      else status.setText("Installation nicht erlaubt");
    }
  }

  void read(Uri uri, String expected) {
    if (expected == null
        && (uri == null || !"content".equals(uri.getScheme()) || uri.getAuthority() == null)) {
      done("Kein lesbarer Dateilink.");
      return;
    }
    source = uri;
    status.setText("APK wird geprüft …");
    work.execute(
        () -> {
          try {
            if (expected == null) {
              owned = true;
              apk = File.createTempFile("import-", ".apk", getCacheDir());
              try (InputStream in = getContentResolver().openInputStream(uri);
                  OutputStream out = new FileOutputStream(apk)) {
                if (in == null) throw new IOException();
                sha =
                    hex(
                        ApkChecks.copy(
                            in,
                            out,
                            ApkChecks.LIMIT,
                            n -> {
                              if (n % 1048576 == 0)
                                runOnUiThread(
                                    () -> status.setText("Einlesen · " + n / 1048576 + " MiB"));
                            }));
              }
            } else {
              sha = expected;
              apk = new File(getCacheDir(), sha + ".apk");
            }
            File target = expected == null ? archive.unpack(apk) : apk;
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            PackageManager pm = getPackageManager();
            PackageInfo info =
                pm.getPackageArchiveInfo(
                    target.getPath(),
                    PackageManager.GET_SIGNING_CERTIFICATES | PackageManager.GET_PERMISSIONS);
            if (info == null || info.applicationInfo == null) throw new IOException("format");
            int splits = info.splitNames == null ? 0 : info.splitNames.length;
            if (splits + 1 != Math.max(1, archive.files.size())) throw new IOException("format");
            id = info.packageName;
            ApplicationInfo ai = info.applicationInfo;
            if (!target.isDirectory()) ai.sourceDir = ai.publicSourceDir = target.getAbsolutePath();
            else if (ai.sourceDir == null || !archive.files.contains(new File(ai.sourceDir)))
              throw new IOException("format");
            String name = ai.loadLabel(pm).toString().replaceAll("[\\p{Cntrl}\\p{Cf}]", " ").trim();
            if (name.length() > 80) name = name.substring(0, 80) + "…";
            String label = name;
            if (expected == null && Thread.currentThread().isInterrupted())
              throw new InterruptedIOException();
            Drawable icon = ai.loadIcon(pm);
            PackageInfo installed = null;
            try {
              installed = pm.getPackageInfo(id, PackageManager.GET_SIGNING_CERTIFICATES);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            PackageInfo local = installed;
            String pin = null;
            boolean mismatch = false;
            boolean match = expected != null;
            for (App a : catalog())
              if (a.id.equals(id)) {
                pin =
                    id.equals(SELF)
                        ? signer(pm.getPackageInfo(SELF, PackageManager.GET_SIGNING_CERTIFICATES))
                        : a.cert;
                if (sha.equals(a.hash)) match = true;
                else if (!(archive.files.size() == 1 && hex(archive.digests.get(0)).equals(a.hash))
                    && !a.hash.isEmpty()
                    && a.code == info.getLongVersionCode()) mismatch = true;
              }
            String cert = signer(info);
            String block =
                mismatch
                    ? "Die Prüfsumme weicht von dieser Katalogversion ab."
                    : ApkChecks.block(
                        cert,
                        pin,
                        local == null ? null : signer(local),
                        info.getLongVersionCode(),
                        local == null ? -1 : local.getLongVersionCode(),
                        Build.VERSION.SDK_INT,
                        ai.minSdkVersion);
            String trust =
                pin != null ? "dem Store-Eintrag" : local != null ? "der installierten App" : "";
            boolean knownHash = match;
            runOnUiThread(
                () -> {
                  if (isDestroyed() || isFinishing()) return;
                  bar.setVisibility(View.GONE);
                  status.setText(block == null ? "Installation prüfen" : "Installation gesperrt");
                  ImageView logo = new ImageView(this);
                  logo.setImageDrawable(icon);
                  body.addView(logo, dp(62), dp(62));
                  text(body, label, 24, WHITE);
                  if (!archive.files.isEmpty())
                    text(
                        body,
                        "Archiv · "
                            + archive.files.size()
                            + " APK-Dateien · SHA-256 für das gesamte Archiv",
                        14,
                        LIME);
                  text(body, id, 15, LIME).setTextIsSelectable(true);
                  text(
                      body,
                      "Version "
                          + info.versionName
                          + "  ·  "
                          + android.text.format.Formatter.formatFileSize(this, apk.length())
                          + "  ·  ab API "
                          + ai.minSdkVersion,
                      14,
                      MUTED);
                  if (local != null) text(body, "Installiert: " + local.versionName, 15, WHITE);
                  if (block != null) text(body, block, 17, 0xffffa795);
                  else {
                    text(
                        body,
                        trust.isEmpty()
                            ? "Unbekannte Herkunft · Nur bei Vertrauen installieren."
                            : "Signatur stimmt mit " + trust + " überein.",
                        16,
                        trust.isEmpty() ? 0xffffca88 : LIME);
                    action.setText(
                        local == null
                            ? "Installieren"
                            : info.getLongVersionCode() == local.getLongVersionCode()
                                ? "Erneut installieren"
                                : "Aktualisieren");
                    action.setVisibility(View.VISIBLE);
                  }
                  text(
                      body,
                      knownHash
                          ? "SHA-256 · mit Referenzwert abgeglichen"
                          : "SHA-256 · kein Referenzwert",
                      14,
                      MUTED);
                  text(body, sha, 14, WHITE).setTextIsSelectable(true);
                  if (!cert.isEmpty()) {
                    text(body, "Zertifikat · SHA-256", 14, MUTED);
                    text(body, cert, 14, WHITE).setTextIsSelectable(true);
                  }
                  String[] permissions = info.requestedPermissions;
                  int count = permissions == null ? 0 : permissions.length;
                  text(body, "Angeforderte Berechtigungen (" + count + ")", 17, LIME);
                  if (count > 0) {
                    StringBuilder items = new StringBuilder();
                    for (String p : permissions) items.append(p).append("\n");
                    text(body, items.toString(), 14, MUTED).setTextIsSelectable(true);
                  }
                  text(
                      body,
                      "Android prüft die APK abschließend. Diese Angaben sind kein Virenscan.",
                      14,
                      MUTED);
                });
          } catch (Exception e) {
            archive.close();
            if (owned && apk != null) apk.delete();
            runOnUiThread(
                () ->
                    done(
                        "size".equals(e.getMessage())
                            ? "Maximal 512 MiB und 64 APK-Dateien."
                            : "obb".equals(e.getMessage())
                                ? "Archive mit OBB-Daten werden nicht unterstützt."
                                : "Datei nicht lesbar oder kein kompatibles APK-Paket."));
          }
        });
  }

  void requestInstall() {
    if (busy) return;
    if (!getPackageManager().canRequestPackageInstalls()) {
      try {
        startActivityForResult(
            new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + SELF)),
            SETTINGS);
      } catch (Exception e) {
        done("Installationsberechtigung nicht verfügbar.");
      }
      return;
    }
    busy = true;
    action.setVisibility(View.GONE);
    bar.setVisibility(View.VISIBLE);
    bar.setIndeterminate(false);
    status.setText("Installation vorbereiten …");
    work.execute(
        () -> {
          int sid = -1;
          try {
            SessionParams params = new SessionParams(SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(id);
            boolean packed = !archive.files.isEmpty();
            long length = packed ? archive.total : apk.length();
            params.setSize(length);
            if (Build.VERSION.SDK_INT >= 31)
              params.setRequireUserAction(SessionParams.USER_ACTION_REQUIRED);
            sid = manager.createSession(params);
            session = sid;
            active.put(sid, new WeakReference<>(this));
            try (Session s = manager.openSession(sid)) {
              long completed = 0;
              for (int j = 0; j < (packed ? archive.files.size() : 1); j++) {
                File part = packed ? archive.files.get(j) : apk;
                long offset = completed;
                completed += part.length();
                try (InputStream in = new FileInputStream(part);
                    OutputStream out = s.openWrite("part" + j + ".apk", 0, part.length())) {
                  int[] last = {-1};
                  byte[] digest =
                      ApkChecks.copy(
                          in,
                          out,
                          ApkChecks.LIMIT,
                          n -> {
                            int p = Versions.percent((int) (offset + n), length);
                            if (last[0] != p) {
                              last[0] = p;
                              runOnUiThread(() -> bar.setProgress(p));
                            }
                          });
                  if (packed
                      ? !java.security.MessageDigest.isEqual(archive.digests.get(j), digest)
                      : !sha.equals(hex(digest))) throw new SecurityException();
                  s.fsync(out);
                }
              }
              if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
              Intent result = new Intent(this, Result.class).setAction(SELF + ".RESULT." + sid);
              PendingIntent cb =
                  PendingIntent.getBroadcast(
                      this,
                      sid,
                      result,
                      PendingIntent.FLAG_UPDATE_CURRENT
                          | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
              runOnUiThread(
                  () -> {
                    status.setText("Auf Android warten …");
                    bar.setIndeterminate(true);
                    close.setText("Schließen");
                  });
              s.commit(cb.getIntentSender());
            }
          } catch (Exception e) {
            if (sid >= 0) {
              active.remove(sid);
              try {
                manager.abandonSession(sid);
              } catch (Exception ignored) {
              }
            }
            runOnUiThread(
                () ->
                    done(
                        "Installation konnte nicht vorbereitet werden. Bitte prüfe Datei und"
                            + " Speicherplatz."));
          }
        });
  }

  public static class Result extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) {
      int id = i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1);
      if (!(SELF + ".RESULT." + id).equals(i.getAction())) return;
      WeakReference<Installer> ref = active.get(id);
      Installer a = ref == null ? null : ref.get();
      int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
      if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) active.remove(id);
      if (a == null || a.isFinishing() || a.isDestroyed()) {
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
          try {
            c.getPackageManager().getPackageInstaller().abandonSession(id);
          } catch (Exception ignored) {
          }
        }
        return;
      }
      if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
        a.confirmation = i.getParcelableExtra(Intent.EXTRA_INTENT);
        if (a.confirmation == null) a.done("Android-Bestätigung nicht verfügbar.");
        else a.showConfirmation();
      } else a.done(resultMessage(status));
    }

    static String resultMessage(int s) {
      switch (s) {
        case PackageInstaller.STATUS_SUCCESS:
          return "Installation abgeschlossen";
        case PackageInstaller.STATUS_FAILURE_ABORTED:
          return "Installation abgebrochen";
        case PackageInstaller.STATUS_FAILURE_STORAGE:
          return "Nicht genug Speicherplatz";
        case PackageInstaller.STATUS_FAILURE_INVALID:
          return "Ungültige oder unvollständige APK";
        case PackageInstaller.STATUS_FAILURE_CONFLICT:
          return "Konflikt mit installierter App";
        case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE:
          return "Mit diesem Gerät nicht kompatibel";
        case PackageInstaller.STATUS_FAILURE_BLOCKED:
          return "Von Android blockiert";
        default:
          return "Installation fehlgeschlagen";
      }
    }
  }

  void showConfirmation() {
    if (!resumed || confirmation == null) return;
    Intent intent = confirmation;
    confirmation = null;
    try {
      startActivity(intent);
    } catch (Exception e) {
      done("Android-Bestätigung konnte nicht geöffnet werden.");
    }
  }

  protected void onResume() {
    super.onResume();
    resumed = true;
    showConfirmation();
  }

  protected void onPause() {
    resumed = false;
    super.onPause();
  }

  void done(String message) {
    if (isDestroyed()) return;
    status.setText(message);
    bar.setVisibility(View.GONE);
    action.setVisibility(View.GONE);
    close.setText("Schließen");
  }

  protected void onDestroy() {
    if (session >= 0) {
      WeakReference<Installer> ref = active.get(session);
      if (ref != null && ref.get() == this) active.remove(session, ref);
    }
    work.shutdownNow();
    if (work.isTerminated()) archive.close();
    else
      new Thread(
              () -> {
                try {
                  work.awaitTermination(1, java.util.concurrent.TimeUnit.MINUTES);
                } catch (InterruptedException ignored) {
                }
                archive.close();
              })
          .start();
    if (owned && apk != null) apk.delete();
    super.onDestroy();
  }
}
