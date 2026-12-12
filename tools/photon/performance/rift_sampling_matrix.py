import argparse
import csv
import datetime
import json
import os
import re
import shutil
import statistics
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parents[3]
BASE = ROOT / "build/modBench/rift"
SCENARIO = "lobecorp.photon-rift-sampling"
MODES = ("off", "light", "full")
CONDITIONS = ("normal", "shader")
NANOS_PER_MS = 1_000_000
SAFEPOINT = re.compile(r'^\[([^]]+)\].*Safepoint "([^"]+)".*Total: (\d+) ns')


def cases(rounds, conditions, modes):
    for round_index in range(rounds):
        conditions_in_order = conditions if round_index % 2 == 0 else conditions[::-1]
        for condition in conditions_in_order:
            offset = (round_index + conditions.index(condition)) % len(modes)
            for mode in modes[offset:] + modes[:offset]:
                yield {"round": round_index + 1, "condition": condition, "mode": mode,
                       "id": f"r{round_index + 1}-{condition}-{mode}"}


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def percentile(values, fraction, unit=NANOS_PER_MS):
    if not values:
        return None
    ordered = sorted(values)
    return round(ordered[round((len(ordered) - 1) * fraction)] / unit, 3)


def safepoints(path, sampling):
    offsets = [sampling[f"{endpoint}_epoch_ms"] * NANOS_PER_MS - sampling[f"{endpoint}_ns"]
               for endpoint in ("started", "stopped")]
    offset = int(statistics.median(offsets))
    result = []
    for line in path.read_text(encoding="utf-8").splitlines():
        match = SAFEPOINT.match(line)
        if match:
            epoch = datetime.datetime.fromisoformat(match[1])
            end = round(epoch.timestamp() * 1_000_000_000) - offset
            result.append((end - int(match[3]), end, match[2]))
    return result, abs(offsets[1] - offsets[0]) / NANOS_PER_MS


def window(frames, points, start, end):
    intervals = [(left, right) for left, right in zip(frames, frames[1:]) if left < end and right > start]
    if len(intervals) < 2 or frames[0] > start or frames[-1] < end:
        raise ValueError("帧记录未覆盖完整窗口")
    durations = [right - left for left, right in intervals]
    left, right = max(intervals, key=lambda pair: pair[1] - pair[0])
    overlaps = [{"reason": reason, "overlap_ms": round((min(stop, right) - max(begin, left)) / NANOS_PER_MS, 3)}
                for begin, stop, reason in points if stop > left and begin < right]
    return {"p50_ms": percentile(durations, 0.5), "p95_ms": percentile(durations, 0.95),
            "p99_ms": percentile(durations, 0.99), "peak_ms": percentile(durations, 1),
            "peak_offset_ms": round((left - start) / NANOS_PER_MS, 3), "peak_safepoints": overlaps}


def read_case(directory, case):
    report = directory / "report"
    scenario = next(value for value in read_json(report / "summary.json")["scenarios"] if value["id"] == SCENARIO)
    if scenario["status"] != "PASSED" or not scenario["workloadCorrect"]:
        raise ValueError(f'{case["id"]} 的 Bench 场景未通过')
    artifact = report / "artifacts/custom"
    if any((report / "artifacts").rglob("*.png")):
        raise ValueError(f'{case["id"]} 生成了截图工件')
    sampling = read_json(artifact / "rift-sampling.json")
    expected_shader = case["condition"] == "shader"
    if sampling["mode"] != case["mode"] or sampling["shader_active"] != expected_shader or sampling["dropped_frames"]:
        raise ValueError(f'{case["id"]} 的渲染、采样档位或帧数不符合计划')
    if sampling.get("playback_confirmed") != 3 or sampling.get("release_confirmed") != 3:
        raise ValueError(f'{case["id"]} 未确认三次实际播放与释放')
    with (artifact / "rift-sampling-frames.csv").open(encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    frames = [int(row["start_ns"]) for row in rows]
    callback = [int(row["frame_callback_sample_ns"]) for row in rows if row["frame_callback_sample_ns"]]
    if len(frames) != sampling["frames"] or any(a >= b for a, b in zip(frames, frames[1:])):
        raise ValueError(f'{case["id"]} 的帧时钟或样本数量不匹配')
    if any(int(row["render_ns"] or 0) > 0 for row in rows) != (case["mode"] != "off"):
        raise ValueError(f'{case["id"]} 的渲染采样与档位设置不符')
    spark_on_disk = read_json(directory / "game/config/spark/config.json")["backgroundProfiler"]
    if spark_on_disk or "Starting background profiler..." in (directory / "game/logs/latest.log").read_text(encoding="utf-8"):
        raise ValueError(f'{case["id"]} 的 Spark 后台采样实际仍在运行')
    has_jfr = any((report / "artifacts/jfr").glob("*.jfr"))
    if case["mode"] == "full":
        if not sampling.get("spark", {}).get("archived") or not has_jfr:
            raise ValueError(f'{case["id"]} 缺少主动 Spark 或 JFR 工件')
    elif sampling.get("spark") or has_jfr:
        raise ValueError(f'{case["id"]} 启动了档位以外的 Spark 或 JFR')
    points, clock_drift = safepoints(directory / "game/rift-jvm.log", sampling)
    seconds = 2_000 * NANOS_PER_MS
    shots = []
    for shot in sampling["shots"]:
        values = window(frames, points, shot["open_ns"], shot["open_ns"] + seconds)
        values["before"] = window(frames, points, shot["open_ns"] - seconds, shot["open_ns"])
        if "open_elapsed_ns" in shot:
            values["open_ms"] = round(shot["open_elapsed_ns"] / NANOS_PER_MS, 3)
            render = [int(row["render_ns"]) for row in rows if row["render_ns"] and
                      shot["open_ns"] <= int(row["start_ns"]) < shot["open_ns"] + seconds]
            values["render_p95_ms"] = percentile(render, 0.95)
        shots.append(values)
    if len(shots) != 3:
        raise ValueError(f'{case["id"]} 缺少首次或复放窗口')
    measured_dumps = sum(reason == "ThreadDump" and sampling["started_ns"] <= end <= sampling["stopped_ns"]
                         for _, end, reason in points)
    return {**case, "shots": shots, "frames": len(frames), "thread_dumps": measured_dumps,
            "clock_drift_ms": round(clock_drift, 3), "callback_p50_ns": percentile(callback, 0.5, 1),
            "callback_p95_ns": percentile(callback, 0.95, 1), "callback_samples": len(callback),
            "csv_export_ms": round(sampling["frame_csv_export_ns"] / NANOS_PER_MS, 3),
            "width": sampling["width"], "height": sampling["height"], "focused": sampling["window_active"],
            "station": sampling["station"]}


def summarize(batch, planned):
    results = {}
    missing = {}
    for case in planned:
        try:
            results[case["id"]] = read_case(batch / case["id"], case)
        except (OSError, ValueError, KeyError, StopIteration) as error:
            missing[case["id"]] = str(error)
    pairs = []
    for row in results.values():
        baseline = results.get(f'r{row["round"]}-{row["condition"]}-off')
        if row["mode"] == "off" or baseline is None:
            continue
        if any(row[key] != baseline[key] for key in ("width", "height", "focused", "station")):
            missing[row["id"] + "-pair"] = "窗口尺寸、焦点或玩家站位不同，无法与关闭额外采样的基线配对"
            continue
        delta = [{key: round(shot[key] - off[key], 3) for key in ("p95_ms", "p99_ms", "peak_ms")}
                 for shot, off in zip(row["shots"], baseline["shots"])]
        pairs.append({"case": row["id"], "baseline": baseline["id"], "delta_ms": delta})
    matrix = {"matrix_complete": not missing, "runs": results, "matched_deltas": pairs, "missing": missing}
    (batch / "summary.json").write_text(json.dumps(matrix, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    markdown = [
        "# 裂缝首放与采样开销",
        "",
        f"已读取 {len(results)} / {len(planned)} 个场景。帧间隔与启动耗时以毫秒计，回调自测以纳秒计。",
        "",
        "| 轮次 | 首放 P99 | 首放最长帧 | 复放最长帧 | OPEN 处理 | 采样回调 P95 | 线程转储 |",
        "| --- | ---: | ---: | --- | ---: | ---: | ---: |",
    ]
    for name, row in results.items():
        first, second, third = row["shots"]
        markdown.append(f'| {name} | {first["p99_ms"]} | {first["peak_ms"]} | '
                        f'{second["peak_ms"]} / {third["peak_ms"]} | {first.get("open_ms", "—")} | '
                        f'{row["callback_p95_ns"]} | {row["thread_dumps"]} |')
    markdown.extend(["", "## 相对关闭额外采样的同轮差值", "",
                     "| 档位 | 对照 | 首放 P99 Δ | 首放峰值 Δ | 两次复放峰值 Δ |",
                     "| --- | --- | ---: | ---: | --- |"])
    for pair in pairs:
        first, second, third = pair["delta_ms"]
        markdown.append(f'| {pair["case"]} | {pair["baseline"]} | {first["p99_ms"]} | {first["peak_ms"]} | '
                        f'{second["peak_ms"]} / {third["peak_ms"]} |')
    for condition in CONDITIONS:
        for mode in MODES[1:]:
            values = [pair["delta_ms"][0]["peak_ms"] for pair in pairs if pair["case"].endswith(f"-{condition}-{mode}")]
            if values:
                markdown.append("")
                markdown.append(f'- {condition} / {mode} 共 {len(values)} 对。首放峰值差的中位数 '
                                f'{statistics.median(values):.3f} ms，范围 {min(values):.3f} 至 {max(values):.3f} ms。')
    if missing:
        markdown.extend(["", "## 缺少结果或配对条件", "", *[f"- {key} {reason}" for key, reason in missing.items()]])
    (batch / "report.md").write_text("\n".join(markdown) + "\n", encoding="utf-8")
    return not missing


def launch(batch, case, options):
    directory = batch / case["id"]
    game = directory / "game"
    game.mkdir(parents=True)
    if options.world:
        # ModBench 按世界 ID 和 preset 拼出最终存档目录，平坦场景带 -flat 后缀。
        shutil.copytree(options.world, game / "saves/rift-bench-flat", ignore=shutil.ignore_patterns("session.lock"))
    props = [f'-PriftBenchCase={batch.name}/{case["id"]}', f'-PriftBenchSampling={case["mode"]}']
    if case["condition"] == "shader":
        packs = game / "shaderpacks"
        packs.mkdir()
        shutil.copy2(options.shader_pack, packs / options.shader_pack.name)
        props.append(f"-PriftBenchPack={options.shader_pack.name}")
    gradle = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    command = [str(gradle), "--console=plain", "--no-configuration-cache", "-PMC_MCP_PORT=0", *props, "verifyBenchClient"]
    if options.offline:
        command.insert(1, "--offline")
    with (directory / "gradle.log").open("wb") as log:
        process = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, timeout=600)
    if process.returncode:
        raise ValueError(f'Bench 进程退出码 {process.returncode}，见 {directory / "gradle.log"}')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--batch", required=True)
    parser.add_argument("--rounds", type=int, default=2)
    parser.add_argument("--conditions", nargs="+", choices=CONDITIONS, default=CONDITIONS)
    parser.add_argument("--modes", nargs="+", choices=MODES, default=MODES)
    parser.add_argument("--shader-pack", type=Path)
    parser.add_argument("--world", type=Path)
    parser.add_argument("--offline", action="store_true")
    action = parser.add_mutually_exclusive_group()
    action.add_argument("--run", action="store_true")
    action.add_argument("--analyze", action="store_true")
    options = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9_-]+", options.batch) or not 1 <= options.rounds <= 10:
        parser.error("批次 ID 只能含英文字母、数字及连字符和下划线，轮数为 1–10")
    batch = BASE / options.batch
    if options.analyze:
        return 0 if summarize(batch, read_json(batch / "matrix.json")) else 1
    planned = list(cases(options.rounds, tuple(dict.fromkeys(options.conditions)), tuple(dict.fromkeys(options.modes))))
    print("\n".join(case["id"] for case in planned), flush=True)
    if not options.run:
        return 0
    if "shader" in options.conditions and (not options.shader_pack or not options.shader_pack.is_file()
                                           or not re.fullmatch(r"[A-Za-z0-9_.-]+[.]zip", options.shader_pack.name)):
        parser.error("有光影的场景需要通过 --shader-pack 提供有效 ZIP")
    if options.world and not (options.world / "level.dat").is_file():
        parser.error("通过 --world 指定的预置存档缺少 level.dat")
    batch.mkdir(parents=True, exist_ok=False)
    (batch / "matrix.json").write_text(json.dumps(planned, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for case in planned:
        try:
            launch(batch, case, options)
            read_case(batch / case["id"], case)
            print(case["id"] + " 完成", flush=True)
        except subprocess.TimeoutExpired as error:
            (batch / case["id"] / "failure.txt").write_text(str(error), encoding="utf-8")
            print(f'{case["id"]} 启动器超时，停止执行后续场景', flush=True)
            summarize(batch, planned)
            return 1
        except (OSError, ValueError, KeyError, StopIteration) as error:
            (batch / case["id"] / "failure.txt").write_text(str(error), encoding="utf-8")
            print(f'{case["id"]} 失败 {error}', flush=True)
        summarize(batch, planned)
    return 0 if summarize(batch, planned) else 1


if __name__ == "__main__":
    raise SystemExit(main())
