"""Q3 独立质疑 · 检查 3：截图索引 / sha256 / 尺寸 / 路径一致性。
只读 research/screenshots 与 index.md / captures.jsonl；只输出到 issues/。
用法: python issues/q3_check_index.py
"""
import hashlib
import json
import os
import re

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
INDEX = os.path.join(ROOT, "research", "screenshots", "index.md")
JLOG = os.path.join(ROOT, "research", "runtime", "captures.jsonl")
OUT = os.path.join(ROOT, "issues", "_q3_index_check.txt")


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(33)
    if head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    w = int.from_bytes(head[16:20], "big")
    h = int.from_bytes(head[20:24], "big")
    return w, h


def main():
    lines = []
    # ---- 1. 解析 index.md 采集总表 ----
    rows = {}
    pat = re.compile(r"^\|\s*(\d{3})\s*\|\s*`([^`]+)`\s*\|([^|]*)\|\s*`([0-9a-f]{64})`\s*\|\s*(\d+)×(\d+)\s*\|\s*`([^`]*)`\s*\|\s*`([^`]*)`")
    with open(INDEX, encoding="utf-8") as f:
        for ln in f:
            m = pat.match(ln)
            if m:
                rows[m.group(1)] = {
                    "dir": m.group(2), "page": m.group(3).strip(),
                    "sha": m.group(4), "px": (int(m.group(5)), int(m.group(6))),
                    "ev": m.group(7), "tree": m.group(8),
                }
    lines.append(f"index.md 采集总表行数: {len(rows)} (期望 25 = 010-034)")

    # ---- 2. 磁盘上的目录 ----
    dirs = sorted(d for d in os.listdir(SHOT) if os.path.isdir(os.path.join(SHOT, d)))
    nums = {d[:3]: d for d in dirs}
    lines.append(f"磁盘截图目录数: {len(dirs)}")

    missing_file, extra_dir, sha_bad, size_bad, path_bad = [], [], [], [], []
    lines.append("\n[逐条核对 index 行] idx | dir | sha_ok | size | file")
    for num in sorted(rows):
        r = rows[num]
        p = os.path.join(SHOT, r["dir"], "screen.png")
        ok_file = os.path.isfile(p)
        if not ok_file:
            missing_file.append(num)
            lines.append(f"  {num} {r['dir']:<30} MISSING")
            continue
        s = sha256(p)
        w, h = png_size(p)
        sha_ok = s == r["sha"]
        sz_ok = (w, h) == r["px"]
        if not sha_ok:
            sha_bad.append((num, r["sha"], s))
        if not sz_ok:
            size_bad.append((num, r["px"], (w, h)))
        if not r["dir"].startswith(num + "-"):
            path_bad.append((num, r["dir"]))
        lines.append(f"  {num} {r['dir']:<30} {'OK ' if sha_ok else 'BAD'}   {str((w,h)):<12} {os.path.getsize(p)}")

    # ---- 3. 索引外目录（有文件但不在总表） ----
    for d in dirs:
        if d[:3] not in rows:
            p = os.path.join(SHOT, d, "screen.png")
            if os.path.isfile(p):
                s = sha256(p)
                extra_dir.append((d, s, png_size(p), os.path.getsize(p)))
    lines.append("\n[索引未登记的截图目录 010-036 范围]")
    for e in extra_dir:
        lines.append(f"  {e[0]:<30} sha={e[1][:16]}… size={e[2]} bytes={e[3]}")

    # ---- 4. captures.jsonl 对照 ----
    jl = {}
    with open(JLOG, encoding="utf-8-sig") as f:
        for ln in f:
            ln = ln.strip()
            if ln:
                j = json.loads(ln)
                jl[j["name"][:3]] = j
    lines.append(f"\ncaptures.jsonl 条数: {len(jl)}")
    j_only = sorted(set(jl) - set(rows))
    i_only = sorted(set(rows) - set(jl))
    lines.append(f"  jsonl 有但 index 无: {j_only}")
    lines.append(f"  index 有但 jsonl 无: {i_only}")
    diff = []
    ev_diff = []
    ts_missing = []
    ts_list = []
    byte_diff = []
    for num in sorted(set(jl) & set(rows)):
        j, r = jl[num], rows[num]
        if j["name"] != r["dir"]:
            diff.append((num, "name/dir", j["name"], r["dir"]))
        if j["sha256"] != r["sha"]:
            diff.append((num, "sha", j["sha256"][:16], r["sha"][:16]))
        if (j["width"], j["height"]) != r["px"]:
            diff.append((num, "px", (j["width"], j["height"]), r["px"]))
        if j.get("evidence_id", "").strip("`") != r["ev"]:
            ev_diff.append((num, j.get("evidence_id"), r["ev"]))
        if j.get("bytes") != os.path.getsize(os.path.join(SHOT, r["dir"], "screen.png")):
            byte_diff.append((num, j.get("bytes")))
        if "captured_at" in j:
            ts_list.append((num, j["captured_at"]))
        else:
            ts_missing.append(num)
    lines.append(f"  jsonl vs index 字段不一致: {diff if diff else '无'}")
    lines.append(f"  evidence_id 不一致: {ev_diff if ev_diff else '无'}")
    lines.append(f"  bytes 不一致: {byte_diff if byte_diff else '无'}")
    lines.append(f"  captures.jsonl 缺 captured_at 的条目: {ts_missing}")
    lines.append(f"  采集时间记录范围: {ts_list[0] if ts_list else None} .. {ts_list[-1] if ts_list else None}（{len(ts_list)} 条）")
    mono = all(ts_list[i][1] <= ts_list[i + 1][1] for i in range(len(ts_list) - 1))
    lines.append(f"  时间戳单调递增: {mono}")

    # ---- 5. SHA 重复（声称「同帧」的证据） ----
    by_sha = {}
    for num in sorted(rows):
        by_sha.setdefault(rows[num]["sha"], []).append(num)
    lines.append("\n[SHA 重复组（index 声称同帧）]")
    for s, ns in by_sha.items():
        if len(ns) > 1:
            lines.append(f"  {ns} → {s[:20]}… 自洽={len(set(rows[n]['sha'] for n in ns))==1}")
    lines.append("\n[摘要]")
    lines.append(f"  索引行缺文件: {missing_file}")
    lines.append(f"  SHA 不符: {len(sha_bad)} {[(n, a[:8], b[:8]) for n, a, b in sha_bad]}")
    lines.append(f"  尺寸不符: {size_bad}")
    lines.append(f"  目录名与序号不符: {path_bad}")
    lines.append(f"  索引未登记目录: {[e[0] for e in extra_dir]}")

    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")


if __name__ == "__main__":
    main()
