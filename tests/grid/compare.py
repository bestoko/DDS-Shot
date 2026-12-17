"""Compare decoded clips of Chart.java in Original, Adaptive, Enhanced order.
Use the framed 2048x2160 layout, allow at least 6s of warmed-up chart per clip.
Requires ffmpeg on PATH and NumPy. Pass three MP4 paths on the command line.
"""
import subprocess
import sys

import numpy as np


def metrics(path):
    # Exact crop avoids rounding the top screen y-coordinate to a 4:2:0 boundary.
    pixels = subprocess.check_output([
        "ffmpeg", "-v", "error", "-sseof", "-5", "-i", path, "-vf",
        "crop=1200:720:424:235:exact=1,fps=2", "-frames:v", "6", "-f",
        "rawvideo", "-pix_fmt", "rgb24", "-"
    ])
    frames = np.frombuffer(pixels, np.uint8).reshape(6, 720, 1200, 3).astype(np.float32)
    values = []
    for index in range(6):
        x = index % 3 * 400 + 40
        y = index // 3 * 360 + 72
        patch = frames[:, y:y + 192, x:x + 320, :]
        lum = patch @ np.array([.299, .587, .114], np.float32)
        if index == 0:
            # Native one-pixel vertical line at x=84 and its adjacent background.
            values.append(lum[:, :, 44].mean() - lum[:, :, 47].mean())
        elif index == 3:
            values.append(lum.std(axis=(1, 2)).mean())
        else:
            values.append((patch - lum[..., None]).std(axis=(1, 2)).mean())
    return np.array(values)


if __name__ == "__main__":
    if len(sys.argv) != 4:
        raise SystemExit("Supply Original, Adaptive and Enhanced video paths")
    raw, adaptive, enhanced = [metrics(path) for path in sys.argv[1:]]
    print("Line contrast / RGB X / RGB Y / scanlines / diagonal / dots")
    for row in (raw, adaptive, enhanced):
        print(np.round(row, 2))
    assert min(adaptive[0], enhanced[0]) > .85 * raw[0], "thin line lost"
    assert np.all(adaptive[1:3] < raw[1:3] * .5), "weak grid suppression"
    assert enhanced[3] < adaptive[3] < raw[3], "scanlines"
    assert enhanced[4] < adaptive[4], "diagonal"
