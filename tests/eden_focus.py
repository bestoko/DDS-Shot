"""Foreground regression test. Generates five real screenshots on a connected RG DDS."""
import re
import subprocess
import time

def adb(*args):
    return subprocess.check_output(["adb", *args], encoding="utf-8").strip()

def shell(command):
    return adb("shell", command)

def check_focus():
    assert "dev.igawa6.edenduo/org.yuzu.yuzu_emu.activities.EmulationActivity" in shell(
        "dumpsys window | grep mCurrentFocus"
    ), "Open Eden Duo in a running game first"

assert shell("getprop ro.product.model") == "RG DDS"
assert shell("settings get system KEY_AI_MODEL") == "1"
assert shell("pidof io.github.bestoko.ddsshot.enhanced")
assert "retrogame_joypad" in shell("cat /sys/class/input/event1/device/name")
check_focus()
stamp = shell("date '+%m-%d %H:%M:%S.000'")
for _ in range(5):
    check_focus()
    shell("su -c 'sendevent /dev/input/event1 1 88 1; sendevent /dev/input/event1 0 0 0; "
          "sleep 0.14; sendevent /dev/input/event1 1 88 0; sendevent /dev/input/event1 0 0 0'")
    time.sleep(1)
check_focus()
events = adb("logcat", "-b", "events", "-d", "-T", stamp)
assert not re.search(r"wm_(pause|on_paused|create).*?(edenduo|ddsshot)", events)
shots = re.findall(r"shot pixels=(\d+) total=(\d+)ms (DDS_\d+_)", adb("logcat", "-d", "-T", stamp, "-s", "DDSShot:I"))
assert len(shots) == 5, shots
files = shell("ls /sdcard/Pictures/DDSShot")
for capture, saved, prefix in shots:
    assert prefix + "top.png" in files and prefix + "bottom.png" in files
    print("pixels", capture, "ms, saved", saved, "ms")
print("PASS: five dual shots, no Activity pause or launch")
