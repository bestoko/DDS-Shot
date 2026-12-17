"""Check MP4 streams exported by DDS Shot using ffprobe and ffmpeg."""
import json
from pathlib import Path
import subprocess
import sys

SIZES = {"top": {(1200, 720)}, "bottom": {(960, 720)}, "dual": {(1200, 1440), (2048, 2160)}}


def verify(path):
    streams = json.loads(subprocess.check_output([
        "ffprobe", "-v", "error", "-show_streams", "-of", "json", str(path)
    ]))["streams"]
    stream, = [s for s in streams if s["codec_type"] == "video"]
    audio = [s for s in streams if s["codec_type"] == "audio"]
    if "--audio" in sys.argv:
        assert len(audio) == 1
    if audio:
        a, = audio
        assert a["codec_name"] == "aac" and a["channels"] == 2 and int(a["sample_rate"]) == 48000
        assert abs(float(a["duration"]) - float(stream["duration"])) < 0.25
        assert abs(float(a["start_time"]) - float(stream["start_time"])) < 0.1
    assert stream["codec_name"] == "h264"
    assert (stream["width"], stream["height"]) in SIZES[path.stem.split("_")[-1]]
    duration = float(stream["duration"])
    assert 0 < duration < 32, duration
    if "--full" in sys.argv:
        assert duration >= 29.5, duration
    subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-xerror", "-i", str(path),
                    "-f", "null", "-"], check=True)
    print(path.name, duration, stream["nb_frames"], "PASS")


if __name__ == "__main__":
    for arg in sys.argv[1:]:
        if arg not in ("--full", "--audio"):
            verify(Path(arg))
