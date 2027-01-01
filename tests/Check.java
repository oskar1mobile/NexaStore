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
    System.out.println("7 checks passed");
  }
}
