package io.github.bestoko.ddsshot;

import java.util.Set;

public final class EmulatorPackagesTest {
  public static void main(String[] args) {
    for (String id :
        new String[] {
          "dev.igawa6.edenduo",
          "dev.igawa6.edenduo.dev",
          "com.seedlessds.app.debug",
          "com.seedlessds.app.playstore",
          "com.seedlessds.app.dev.debug",
          "ru.playsoftware.j2meloader.dds.debug",
          "com.PceEmu",
          "com.explusalpha.GbaEmu",
          "org.dolphinemu.mmjr",
          "com.retroarch.aarch64",
          "org.mupen64plusae.v3.fzurita.pro",
          "org.ppsspp.ppssppDebug"
        }) assert EmulatorPackages.recommended(id) : id;
    for (String id :
        new String[] {
          "",
          "com.fake.emu",
          "com.seedlessds.app.launcher",
          "org.ppsspp.ppsspp.tools",
          "io.github.bestoko.ddsshot.enhanced",
          "com.android.systemui"
        }) assert !EmulatorPackages.recommended(id) : id;
    Set<String> changes = Set.of("com.seedlessds.app.debug", "org.other.app");
    assert !EmulatorPackages.allowed("com.seedlessds.app.debug", changes, null);
    assert EmulatorPackages.allowed("com.seedlessds.app.playstore", changes, null);
    assert EmulatorPackages.allowed("org.other.app", changes, null);
    assert !EmulatorPackages.allowed("dev.igawa6.edenduo", null, "");
    assert EmulatorPackages.allowed("x.y", null, "a.b，x.y");
    assert !EmulatorPackages.allowed("com.seedlessds.app.debug", null, "com.seedlessds.app");
    for (String id : args) if (EmulatorPackages.recommended(id)) System.out.println(id);
    System.out.println("PASS");
  }
}
