"""Extract the three supplied Blockbench 4.10 weapon animation projects.

Use --patch to print an animation apply_patch input, or --check to compare
the checked-in animation and shared rig contract with their source.
Without a flag, print the clip and rig contract.
No source or destination file is written by this tool.

Blockbench 4.10 already stores Bedrock animation axis signs in keyframe values:
https://github.com/JannisX11/blockbench/blob/v4.10.4/js/animations/keyframe.js
Do not apply the axis inversion from newer Blockbench exporters a second time.
The animation definition uses the merged player rig. Its root pivot is
canonical; the remaining source bone parents and pivots must match the rig.
"""

import argparse
import json
import math
import sys
from pathlib import Path


BONE_NAMES = {
    "body": "root",
    "torso": "body",
    "head": "head",
    "right_arm": "right_arm",
    "left_arm": "left_arm",
    "right_leg": "right_leg",
    "left_leg": "left_leg",
    "rightItem": "right_item",
    "leftItem": "left_item",
}
CLIP_NAMES = {
    "solemn_lament": {
        "idle_double": "idle_double",
        "aim_double": "aim_double",
        "fire_double": "fire_double",
        "单枪-待机": "single_idle",
        "单枪-射击": "single_fire",
        "单枪-射击1": "single_fire_1",
        "单枪-射击2": "single_fire_2",
        "单枪-射击3": "single_fire_3",
        "单枪-奔跑": "single_run",
        "双枪-待机": "double_idle",
        "双枪-射击": "double_fire",
        "双枪-射击1": "double_fire_1",
        "双枪-射击2": "double_fire_2",
        "双枪-射击3": "double_fire_3",
        "双枪-奔跑": "double_run",
    },
    "love_and_hate": {
        "法杖-待机": "staff_idle",
        "法杖-行走": "staff_walk",
        "法杖-二连击": "staff_double_strike",
        "法杖-甩棍-手枪": "staff_to_pistol",
        "法杖-蓄力大招": "staff_charge_ultimate",
    },
    "magic_bullet": {
        "idle_double": "idle_double",
        "aim_double": "aim_double",
        "fire_double": "fire_double",
        "待机": "idle",
        "奔跑": "run",
        "持枪射击": "fire",
        "射击循环": "fire_loop",
    },
}
LOOP_MODES = {"once": False, "loop": True, "hold": "hold_on_last_frame"}
EASINGS = {
    "linear", "easeInOutSine", "easeOutQuad", "easeOutSine",
    "easeInElastic", "easeOutBack", "easeInOutQuad",
}
RESOURCE_DIRECTORY = Path("src/main/resources/data/lobecorp/geckolib/animations/entity/player")
RIG_PATH = Path("src/main/resources/data/lobecorp/geckolib/models/entity/player/player.geo.json")
RIG_ID = "lobecorp:entity/player/player"
REPOSITORY = Path(__file__).resolve().parents[2]


def number(value):
    numeric = float(value)
    if not math.isfinite(numeric):
        raise ValueError(f"Non-finite keyframe number: {value!r}")
    return int(numeric) if numeric.is_integer() else numeric


def collect_bones(nodes, parent=None):
    result = {}
    for node in nodes:
        if isinstance(node, str):
            continue
        if node["uuid"] in result:
            raise ValueError(f"Duplicate bone UUID: {node['uuid']}")
        result[node["uuid"]] = (node, parent)
        descendants = collect_bones(node.get("children", []), node["name"])
        if result.keys() & descendants.keys():
            raise ValueError("Duplicate descendant bone UUID")
        result.update(descendants)
    return result


def convert(project, profile):
    if project["meta"]["format_version"] != "4.10" or project["meta"]["model_format"] != "bedrock":
        raise ValueError("Only the supplied Bedrock Blockbench 4.10 format is supported")
    names = CLIP_NAMES[profile]
    source_clips = project["animations"]
    if len(source_clips) != len(names) or {clip["name"] for clip in source_clips} != names.keys():
        raise ValueError("Source clip set changed; review the explicit alias mapping")
    source_bones = collect_bones(project["outliner"])
    clips = {}
    summary = []
    for source_clip in source_clips:
        for option in ("anim_time_update", "blend_weight", "start_delay", "loop_delay", "parallel_idle", "parallel_walk"):
            if source_clip.get(option):
                raise ValueError(f"Unsupported playback option: {source_clip['name']}/{option}")
        duration = number(source_clip["length"])
        if duration <= 0:
            raise ValueError("Animation length must be positive")
        clip = {"loop": LOOP_MODES[source_clip["loop"]], "animation_length": duration}
        if source_clip.get("override"):
            clip["override_previous_animation"] = True
        bones = {}
        frame_count = 0
        for bone_uuid, animator in source_clip["animators"].items():
            source_bone, _ = source_bones[bone_uuid]
            if animator.get("type") != "bone" or animator.get("rotation_global"):
                raise ValueError(f"Unsupported animator: {animator['name']}")
            if source_bone["name"] != animator["name"]:
                raise ValueError(f"Animator UUID/name mismatch: {animator['name']}")
            bone_name = BONE_NAMES[source_bone["name"]]
            if bone_name in bones:
                raise ValueError(f"Duplicate destination bone: {bone_name}")
            channels = {}
            for frame in sorted(animator["keyframes"], key=lambda entry: entry["time"]):
                channel = frame["channel"]
                if channel not in {"rotation", "position", "scale"}:
                    raise ValueError(f"Unsupported channel: {channel}")
                if frame.get("interpolation", "linear") != "linear" or len(frame["data_points"]) != 1:
                    raise ValueError("New interpolation or pre/post data requires explicit conversion")
                easing = frame.get("easing", "linear")
                if easing not in EASINGS:
                    raise ValueError(f"Unsupported easing: {easing}")
                timestamp = number(frame["time"])
                if not 0 <= timestamp <= duration:
                    raise ValueError(f"Keyframe outside animation: {timestamp}/{duration}")
                values = [number(frame["data_points"][0][axis]) for axis in ("x", "y", "z")]
                if easing != "linear" or frame.get("easingArgs"):
                    values = {"vector": values, "easing": easing,
                              "easingArgs": [number(value) for value in frame.get("easingArgs", [])]}
                track = channels.setdefault(channel, {})
                time_key = str(timestamp)
                if time_key in track:
                    raise ValueError(f"Duplicate keyframe: {source_clip['name']}/{bone_name}/{channel}/{time_key}")
                track[time_key] = values
                frame_count += 1
            bones[bone_name] = channels
        clip["bones"] = bones
        alias = names[source_clip["name"]]
        clips[alias] = clip
        summary.append({"source": source_clip["name"], "clip": alias,
                        "seconds": duration, "loop": clip["loop"], "keyframes": frame_count})
    rig = []
    for bone, parent in source_bones.values():
        if bone["name"] not in BONE_NAMES:
            continue
        if any(bone.get("rotation", [0, 0, 0])):
            raise ValueError(f"Unexpected animated-bone rest rotation: {bone['name']}")
        pivot = [number(value) for value in bone["origin"]]
        pivot[0] = -pivot[0]
        rig.append({"name": BONE_NAMES[bone["name"]], "parent": BONE_NAMES.get(parent), "pivot": pivot})
    return {"format_version": "1.8.0", "animations": clips}, summary, rig


def serialize(value, depth=0):
    if not isinstance(value, dict):
        return json.dumps(value, ensure_ascii=True, allow_nan=False)
    indent = "  " * (depth + 1)
    entries = [indent + json.dumps(key) + ": " + serialize(child, depth + 1)
               for key, child in value.items()]
    return "{\n" + ",\n".join(entries) + "\n" + "  " * depth + "}"


def validate_rig(model, rig):
    bones = {bone["name"]: bone for bone in model["minecraft:geometry"][0]["bones"]}
    differences = {}
    for source in rig:
        name = source["name"]
        target = bones.get(name)
        if target is None or target.get("parent") != source.get("parent"):
            raise ValueError(f"Shared player rig has an incompatible bone: {name}")
        if target["pivot"] != source["pivot"]:
            if name != "root":
                raise ValueError(f"Shared player rig has an incompatible pivot: {name}")
            differences[name] = {"source_pivot": source["pivot"], "shared_pivot": target["pivot"]}
    return differences


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("profile", choices=CLIP_NAMES)
    parser.add_argument("source", type=Path)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--patch", action="store_true")
    mode.add_argument("--check", action="store_true")
    args = parser.parse_args()
    resource, clips, rig = convert(json.loads(args.source.read_text(encoding="utf-8-sig")), args.profile)
    relative_path = RESOURCE_DIRECTORY / f"{args.profile}.animation.json"
    target = REPOSITORY / relative_path
    content = serialize(resource) + "\n"
    if args.patch:
        if target.exists():
            raise ValueError(f"Destination already exists; use --check or review changes: {target}")
        print("*** Begin Patch\n*** Add File: " + relative_path.as_posix())
        print("\n".join("+" + line for line in content.splitlines()))
        print("*** End Patch")
    else:
        if args.check and target.read_text(encoding="utf-8") != content:
            raise ValueError(f"Resource differs from source conversion: {target}")
        model = json.loads((REPOSITORY / RIG_PATH).read_text(encoding="utf-8"))
        differences = validate_rig(model, rig)
        print(json.dumps({"resource": f"lobecorp:entity/player/{args.profile}", "clips": clips,
                          "model": RIG_ID, "required_bedrock_rig": rig,
                          "shared_rig_differences": differences, "source_match": args.check},
                         ensure_ascii=False, indent=2))


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main()
