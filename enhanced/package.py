"""Bundle the trusted, signed Enhanced APK digest and the KernelSU boot scripts."""
import hashlib
from pathlib import Path
import sys
import zipfile

root = Path(__file__).resolve().parent
apk = Path(sys.argv[1])
with zipfile.ZipFile(apk) as src:
    assert "classes.dex" in src.namelist() and "AndroidManifest.xml" in src.namelist()
with zipfile.ZipFile(apk.with_suffix(".zip"), "w", zipfile.ZIP_DEFLATED) as out:
    out.writestr("apk.sha256", hashlib.sha256(apk.read_bytes()).hexdigest() + "\n")
    for name in ("module.prop", "service.sh", "uninstall.sh"):
        out.writestr(name, (root / name).read_text(encoding="utf8"))
