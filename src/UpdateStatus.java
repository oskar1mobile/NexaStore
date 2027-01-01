package de.oskar1mobile.nexastore;

import java.io.IOException;
import java.net.*;
import javax.net.ssl.SSLException;

final class UpdateStatus {
  static final class Scan {
    final boolean beta;
    String best;
    int count, eligible, readable;

    Scan(String installed, boolean beta) {
      this.beta = beta;
      best = installed;
    }

    boolean add(String tag, boolean preview, boolean draft) {
      if (draft) return false;
      count++;
      if (preview && !beta) return false;
      eligible++;
      String version = Versions.release(tag, preview, beta);
      if (version == null) return false;
      readable++;
      if (!Versions.newer(version, best)) return false;
      best = version;
      return true;
    }

    String note() {
      if (count == 0) return "Noch kein GitHub-Release";
      if (eligible == 0) return "Nur Vorabversionen verfügbar";
      if (readable != eligible) return "Unbekanntes Versionsformat";
      return "";
    }
  }

  static class HttpError extends IOException {
    private static final long serialVersionUID = 1L;

    HttpError(int code) {
      super(
          "HTTP "
              + code
              + (code == 403 ? " · Zugriff verweigert" : code >= 500 ? " · Serverfehler" : ""));
    }
  }

  static String reason(Exception e) {
    if (e instanceof HttpError) return e.getMessage();
    if (e instanceof UnknownHostException) return "GitHub-Adresse nicht aufgelöst · DNS prüfen";
    if (e instanceof SocketTimeoutException) return "Zeitüberschreitung";
    if (e instanceof SSLException) return "TLS-Verbindung fehlgeschlagen";
    if (e instanceof ConnectException) return "Verbindung zu GitHub fehlgeschlagen";
    if (e instanceof IOException) return "Übertragungsfehler";
    return "Antwort nicht lesbar (" + e.getClass().getSimpleName() + ")";
  }

  static long retryAt(int code, String remaining, String reset, String retry, long now) {
    if (code != 429 && !(code == 403 && ("0".equals(remaining) || retry != null))) return 0;
    if (retry != null && retry.matches("[0-9]{1,8}"))
      return now + Math.max(1, Long.parseLong(retry)) * 1000;
    if ("0".equals(remaining) && reset != null && reset.matches("[0-9]{1,11}")) {
      long end = Long.parseLong(reset) * 1000;
      if (end > now) return end;
    }
    return now + 60000;
  }

  static String empty(boolean checking, boolean complete) {
    if (checking) return "Suche läuft …";
    return complete ? "Keine Updates gefunden." : "Update-Status offen.";
  }
}
