import argparse
import json
from pathlib import Path

from convert_weapon_bbmodel import REPOSITORY, RESOURCE_DIRECTORY, serialize


NAMES = {
    "陀螺": "spin",
    "idle": "combat_idle",
    "待机接格挡": "guard_start",
    "格挡": "guard_hold",
    "推": "push",
    "推反": "counter",
    "推反接轻2": "counter_follow_up",
    "重1": "heavy_attack",
    "轻1": "light_attack_1",
    "轻2": "light_attack_2",
    "轻3": "light_attack_3",
    "-----------": "unused_separator",
    "heavy_attack1": "unused_heavy_attack_1",
    "light_attack1": "unused_light_attack_1",
    "idle2": "unused_idle_2",
}


def clip(source):
    bones = {}
    for animator in source["animators"].values():
        if animator["type"] != "bone" or not animator.get("keyframes"):
            continue
        tracks = {}
        for frame in sorted(animator["keyframes"], key=lambda value: value["time"]):
            channel = frame["channel"]
            signs = {"position": (-1, 1, 1), "rotation": (-1, -1, 1), "scale": (1, 1, 1)}[channel]
            points = [[float(point[axis]) * sign for axis, sign in zip("xyz", signs, strict=True)]
                      for point in frame["data_points"]]
            value = points[0] if len(points) == 1 else {"pre": points[0], "post": points[1]}
            match frame["interpolation"]:
                case "catmullrom":
                    if len(points) == 1:
                        value = {"post": value}
                    value["lerp_mode"] = "catmullrom"
                case "linear":
                    pass
                case mode:
                    raise ValueError(mode)
            tracks.setdefault(channel, {})[str(frame["time"])] = value
        bones[animator["name"]] = tracks
    duration = source["length"]
    return {"loop": "hold_on_last_frame", "animation_length": duration, "bones": bones}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    source = json.loads(args.source.read_text(encoding="utf-8-sig"))
    if source["meta"]["format_version"] != "5.0" or source["meta"]["model_format"] != "free":
        raise ValueError("需要 Blockbench 5.0 自由模型")
    source["name"] = "mimicry_weapon_animations"
    animations = {}
    for animation in source["animations"]:
        animation["name"] = NAMES.get(animation["name"], animation["name"])
        name = animation["name"]
        if name not in NAMES.values():
            raise ValueError(name)
        if name != "spin" and not name.startswith("unused_"):
            animations[name] = clip(animation)
    resource = {"format_version": "1.8.0", "animations": animations}
    source_path = REPOSITORY / "resources/item/mimicry_weapon_animations.bbmodel"
    runtime_path = REPOSITORY / RESOURCE_DIRECTORY / "mimicry_weapon.animation.json"
    source_text = json.dumps(source, ensure_ascii=False, separators=(",", ":")) + "\n"
    for path, text in ((source_path, source_text), (runtime_path, serialize(resource) + "\n")):
        if args.check:
            if path.read_text(encoding="utf-8") != text:
                raise ValueError(path)
        else:
            path.write_text(text, encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
