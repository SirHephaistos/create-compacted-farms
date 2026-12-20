"""Summarises CCFFPS lines of a dev run log: mean FPS looking at the 25-coop bench vs looking away (first 5 s of each skipped)."""
import re
import sys

phase, samples = None, {"view": [], "away": []}
skip = 0
for line in open(sys.argv[1], encoding="utf-8", errors="replace"):
    if "CCFTEST bench view" in line:
        phase, skip = "view", 5
    elif "CCFTEST bench away" in line:
        phase, skip = "away", 5
    elif "CCFTEST bench end" in line:
        phase = None
    m = re.search(r"CCFFPS (\d+)", line)
    if m and phase:
        if skip:
            skip -= 1
        else:
            samples[phase].append(int(m.group(1)))
for k, v in samples.items():
    if v:
        print(f"{k}: mean {sum(v) / len(v):.0f} fps, min {min(v)}, max {max(v)}, n={len(v)}")
