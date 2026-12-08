"""Record a daily APK download snapshot and draw the README chart."""
import csv
import re
import sys
from datetime import date
from pathlib import Path

data_file = Path("stats/apk-downloads.csv")
chart_file = Path("stats/apk-downloads.svg")
day = date.fromisoformat(sys.argv[1])
count = int(sys.argv[2])
if count < 0:
    raise ValueError("Negative download count")
history = {}
if data_file.exists():
    with data_file.open() as source:
        for row in csv.DictReader(source):
            history[date.fromisoformat(row["date"])] = int(row["downloads"])
history[day] = count
days = sorted(history)
with data_file.open("w", newline="") as output:
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow(["date", "downloads"])
    writer.writerows((d, history[d]) for d in days)

first, last = days[0], days[-1]
span = (last - first).days
peak = max(1, max(history.values()))
unit = 10 ** max(0, len(str(peak)) - 2)
step = max(1, (peak + 4 * unit - 1) // (4 * unit)) * unit

def x(d):
    return 391 if not span else 78 + 626 * (d - first).days / span

def y(value):
    return 205 - 148 * value / (4 * step)

svg = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 780 270" role="img">',
       '<title>APK 累計下載趨勢</title>',
       '<rect width="780" height="270" rx="12" fill="#162027"/>',
       '<g font-family="sans-serif" fill="#eaf2f4" font-size="14">',
       '<text x="22" y="31" font-size="19">APK 累計下載次數</text>']
for i in range(5):
    value = i * step
    yy = y(value)
    svg.extend([f'<path d="M78 {yy} H704" stroke="#3d5059"/>',
                f'<text x="68" y="{yy + 5}" text-anchor="end">{value:,}</text>'])
points = " ".join(f"{x(d):.2f},{y(history[d]):.2f}" for d in days)
svg.append(f'<polyline points="{points}" fill="none" stroke="#69ddc5" stroke-width="3"/>')
for d in sorted({first, last}):
    svg.append(f'<text x="{x(d)}" y="230" text-anchor="middle">{d}</text>')
svg.extend([f'<circle cx="{x(last)}" cy="{y(history[last])}" r="5" fill="#69ddc5"/>',
            f'<text x="{x(last)}" y="{y(history[last])-11}" text-anchor="middle">{history[last]:,}</text>',
            '<text x="391" y="256" text-anchor="middle">日期（台灣時間）</text></g></svg>'])
chart_file.write_text("\n".join(svg) + "\n")

readme = Path("README.md")
start = "<!-- apk-download-count -->"
end = "<!-- /apk-download-count -->"
summary = (f"{start}**APK 累計下載 {history[last]:,} 次**"
           f"（統計至 {last}，每日更新） · [查看下載趨勢](#apk-下載趨勢){end}")
original = readme.read_text()
updated, matches = re.subn(re.escape(start) + r"[^\n]*?" + re.escape(end), summary, original)
if matches != 1:
    raise ValueError("Expected one README download count marker")
readme.write_text(updated)
