package de.oskar1mobile.nexastore;

public class UpdateCheck {
  public static void main(String[] args) {
    if (UpdateStatus.retryAt(403, "0", "100", null, 1000) != 100000
        || UpdateStatus.retryAt(403, "9", null, null, 1000) != 0
        || UpdateStatus.retryAt(429, null, null, "12", 1000) != 13000
        || UpdateStatus.retryAt(429, "0", "bad", null, 1000) != 61000
        || UpdateStatus.retryAt(500, "0", "100", null, 1000) != 0
        || UpdateStatus.empty(false, false).contains("Keine Updates")
        || !UpdateStatus.empty(false, true).contains("Keine Updates")
        || !UpdateStatus.empty(true, false).contains("läuft")
        || !UpdateStatus.reason(new java.net.UnknownHostException()).contains("DNS")
        || !UpdateStatus.reason(new UpdateStatus.HttpError(503)).contains("503"))
      throw new AssertionError();
    System.out.println("10 update checks passed");
  }
}
