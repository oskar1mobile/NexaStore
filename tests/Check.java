package de.oskar1mobile.nexastore;

public class Check {
  public static void main(String[] args) {
    if (!Versions.newer("0.10", "0.9")
        || !Versions.newer("1.0.1", "1.0")
        || Versions.newer("0.2.0", "0.2")
        || Versions.newer("0.1", "0.2")
        || Versions.newer("1-beta", "0.2")
        || Versions.newer("99999999999", "1")
        || Versions.newer("0.2", null)) throw new AssertionError();
    if (!"0.3".equals(Versions.release("v0.3-beta", true, true))
        || Versions.release("v0.3-beta", true, false) != null
        || Versions.release("v0.3-beta", false, true) != null
        || Versions.release("v0.3-alpha", true, true) != null
        || !"0.3".equals(Versions.release("v0.3", false, false))
        || Versions.percent(5, 10) != 50
        || Versions.percent(5, -1) != -1
        || Versions.percent(134217728, 134217728) != 100
        || Versions.percent(500, 400) != 100) throw new AssertionError();
    System.out.println("16 checks passed");
  }
}
