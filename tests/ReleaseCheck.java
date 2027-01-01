package de.oskar1mobile.nexastore;

public class ReleaseCheck {
  static int checks;

  static void check(boolean ok) {
    if (!ok) throw new AssertionError(checks + 1);
    checks++;
  }

  public static void main(String[] args) {
    check(!Versions.wifiChannel("app.wifianalyzer", "v0.4.0-beta", true));
    check(Versions.wifiChannel("app.wifianalyzer", "v0.1.0", false));
    check(!Versions.wifiChannel("app.wifianalyzer.beta", "v0.3.0-beta", true));
    check(!Versions.wifiChannel("app.wifianalyzer.beta", "v0.5.0", false));
    check(Versions.wifiChannel("app.wifianalyzer.beta", "v0.4.0-beta", true));
    check(Versions.wifiChannel("app.wifianalyzer.beta", "v0.4.1", true));
    check(!Versions.wifiChannel("app.wifianalyzer","nexa-v0.7.1",false));
    check(Versions.wifiChannel("app.wifianalyzer.beta","nexa-v0.7.1",false));
    check("0.7.1".equals(Versions.release("nexa-v0.7.1",false,false)));
    UpdateStatus.Scan scan = new UpdateStatus.Scan("0.2", false);

    check(scan.note().contains("kein GitHub"));
    scan = new UpdateStatus.Scan("0.8", false);
    scan.add("v0.4-beta", true, false);
    scan.add("v0.2-beta", true, false);
    check(scan.note().contains("Nur Vorab"));
    check(scan.best.equals("0.8"));
    scan = new UpdateStatus.Scan("0.1.0", false);
    scan.add("v0.1.0", false, false);
    check(scan.note().isEmpty());
    check(scan.best.equals("0.1.0"));
    check(!scan.add("v0.4-beta", true, false));
    check(!scan.add("v0.5", false, true));
    check(scan.add("v0.2", false, false));
    scan = new UpdateStatus.Scan("0.2", true);
    scan.add("v0.4-beta", true, false);
    scan.add("v0.2-beta", true, false);
    check(scan.best.equals("0.4"));
    check(scan.note().isEmpty());
    check(!scan.add("unknown", false, false));
    check(scan.readable != scan.eligible);
    System.out.println(checks + " release checks passed");
  }
}
