package io.github.bestoko.ddsshot;

import java.util.*;
import java.util.regex.Pattern;

// Match package families, not arbitrary substrings such as "ds" or "emu".
final class EmulatorPackages {
  private static final Set<String> BASE =
      new HashSet<>(
          Arrays.asList(
              ("com.github.stenzek.duckstation org.ppsspp.ppsspp org.ppsspp.ppssppgold com.pceemu"
                   + " io.recompiled.redream ru.playsoftware.j2meloader com.armsx3 com.armsx2"
                   + " io.github.rfandango.azahar org.azahar_emu.azahar org.citra.emu com.retroarch"
                   + " org.vita3k.emulator com.seedlessds.app dev.igawa6.edenduo"
                   + " dev.eden.eden_emulator com.flycast.emulator org.dolphinemu.mmjr"
                   + " org.dolphinemu.mmjr2 org.dolphinemu.dolphinemu me.magnum.melonds"
                   + " me.magnum.melondualds com.dsemu.drastic org.easyrpg.player"
                   + " org.mupen64plusae.v3.fzurita io.github.lime3ds.android info.cemu.cemu"
                   + " org.devmiyax.yabasanshioro2 org.devmiyax.yabasanshioro xyz.aethersx2.android"
                   + " io.github.kyannon.gbads org.yuzu.yuzu_emu org.suyu.suyu_emu"
                   + " org.sudachi.sudachi_emu org.ryujinx.android org.citra.citra_emu"
                   + " org.citron.citron_emu org.libretro.retroarch com.fastemulator.gba"
                   + " com.fastemulator.gbc com.fms.fpse com.epsxe.epsxe com.github.eka2l1"
                   + " com.winlator com.swordfish.lemuroid com.swordfish.libretrodroid"
                   + " com.seleuco.mame4droid com.seleuco.mame4droid2024 com.digdroid.alman.digemu"
                   + " com.explusalpha.nesemu com.explusalpha.neoemu com.explusalpha.mdemu"
                   + " com.explusalpha.gbcemu com.explusalpha.msxemu com.explusalpha.snes9xplus"
                   + " com.explusalpha.ngpemu com.explusalpha.gbaemu com.explusalpha.pceemu"
                   + " com.explusalpha.a2600emu com.explusalpha.c64emu com.explusalpha.saturnemu")
                  .split(" ")));
  private static final Pattern SUFFIX =
      Pattern.compile(
          "(?:[._-]?(?:debug|dev|development|nightly|canary|beta|alpha|preview|experimental|release|stable|earlyaccess|ea|prod|staging|test|playstore|googleplay|fdroid|github|pro|free|paid|gold|premium|dds|duo|aarch64|arm64|arm64_v8a|aarch32|ra32|ra64)[0-9]*)$");

  static boolean recommended(String id) {
    String name = id.toLowerCase(Locale.ROOT);
    while (!BASE.contains(name)) {
      var suffix = SUFFIX.matcher(name);
      if (!suffix.find()) return false;
      name = name.substring(0, suffix.start());
    }
    return true;
  }

  static boolean allowed(String id, Set<String> overrides, String legacy) {
    if (id == null || id.isEmpty()) return false;
    if (overrides == null && legacy != null)
      return Arrays.asList(legacy.trim().split("[,，\\s]+")).contains(id);
    return recommended(id) ^ (overrides != null && overrides.contains(id));
  }
}
