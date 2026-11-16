import argparse
import base64
import json
from pathlib import Path


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2, allow_nan=False) + "\n", encoding="utf-8")


def mirrored_position(position):
    return [-position[0], position[1], position[2]]


def mirrored_rotation(rotation):
    return [-rotation[0], -rotation[1], rotation[2]]


def export_cube(element, parent):
    if element.get("type") != "cube" or not element.get("box_uv", True):
        raise ValueError("Grant Us Love requires GeckoLib cubes with box UV")
    size = [end - start for start, end in zip(element["from"], element["to"])]
    if any(dimension < 0 for dimension in size):
        raise ValueError("Negative cube size")
    cube = {
        "origin": [-element["to"][0], element["from"][1], element["from"][2]],
        "size": size,
        "uv": element.get("uv_offset", [0, 0]),
    }
    rotation = element.get("rotation", [0, 0, 0])
    if any(rotation):
        cube["pivot"] = mirrored_position(element["origin"])
        cube["rotation"] = mirrored_rotation(rotation)
    if element.get("inflate"):
        cube["inflate"] = element["inflate"]
    mirror = element.get("mirror_uv", False)
    if mirror != parent.get("mirror", False):
        cube["mirror"] = mirror
    return cube


def export_bones(model):
    groups = {group["uuid"]: group for group in model["groups"]}
    elements = {element["uuid"]: element for element in model["elements"]}
    names = [group["name"] for group in groups.values()]
    if len(names) != len(set(names)):
        raise ValueError("Duplicate bone names")
    bones = []
    exported_elements = set()

    def visit(node, parent=None):
        group = groups[node["uuid"]]
        if not group.get("export", True):
            raise ValueError("Non-exported group requires explicit handling")
        bone = {"name": group["name"], "pivot": mirrored_position(group["origin"])}
        if parent is not None:
            bone["parent"] = parent
        if any(group.get("rotation", [0, 0, 0])):
            bone["rotation"] = mirrored_rotation(group["rotation"])
        if group.get("mirror_uv"):
            bone["mirror"] = True
        if group.get("reset"):
            bone["reset"] = True
        bones.append(bone)
        cubes = []
        for child in node.get("children", []):
            if isinstance(child, dict):
                visit(child, group["name"])
            else:
                element = elements[child]
                if element.get("export", True):
                    cubes.append(export_cube(element, bone))
                    exported_elements.add(child)
        if cubes:
            bone["cubes"] = cubes

    for node in model["outliner"]:
        if not isinstance(node, dict):
            raise ValueError("Ungrouped cube requires explicit handling")
        visit(node)
    expected = {element["uuid"] for element in elements.values() if element.get("export", True)}
    if exported_elements != expected:
        raise ValueError("Some model cubes were not exported")
    return bones


def export_animations(model, bones):
    known_bones = {bone["name"] for bone in bones}
    animations = {}
    for animation in model["animations"]:
        loop = {"loop": True, "hold": "hold_on_last_frame", "once": False}[animation["loop"]]
        clip = {"loop": loop, "animation_length": animation["length"], "bones": {}}
        if animation.get("override"):
            clip["override_previous_animation"] = True
        for animator in animation["animators"].values():
            frames = animator.get("keyframes", [])
            if not frames:
                continue
            if animator["type"] != "bone" or animator["name"] not in known_bones:
                raise ValueError("Unknown animation bone or effect animator")
            if animator.get("rotation_global") or animator.get("quaternion_interpolation"):
                raise ValueError("Unsupported bone rotation mode")
            channels = {}
            for channel in ("rotation", "position", "scale"):
                keyframes = sorted((frame for frame in frames if frame["channel"] == channel), key=lambda frame: frame["time"])
                if not keyframes:
                    continue
                values = {}
                for frame in keyframes:
                    if frame["interpolation"] != "catmullrom" or len(frame["data_points"]) != 1:
                        raise ValueError("Unsupported interpolation or discontinuous keyframe")
                    point = frame["data_points"][0]
                    vector = [float(point[axis] or 0) for axis in ("x", "y", "z")]
                    if channel == "rotation":
                        vector = mirrored_rotation(vector)
                    elif channel == "position":
                        vector = mirrored_position(vector)
                    timestamp = f'{frame["time"]:.10f}'.rstrip("0").rstrip(".")
                    if timestamp in values:
                        raise ValueError("Duplicate keyframe time")
                    values[timestamp] = {"post": {"vector": vector}, "lerp_mode": "catmullrom"}
                channels[channel] = values
            clip["bones"][animator["name"]] = channels
        animations[animation["name"]] = clip
    return animations


def export_model(model_path, target):
    model = json.loads(model_path.read_text(encoding="utf-8"))
    if model["meta"]["model_format"] != "geckolib_model" or len(model["textures"]) != 1:
        raise ValueError("Expected a single-texture GeckoLib model")
    bones = export_bones(model)
    animations = export_animations(model, bones)
    texture_source = model["textures"][0]["source"]
    if not texture_source.startswith("data:image/png;base64,"):
        raise ValueError("Expected an embedded PNG texture")
    texture = base64.b64decode(texture_source.split(",", 1)[1], validate=True)
    if not texture.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError("Invalid PNG texture")
    visible = model["visible_box"]
    geometry = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.grant_us_love",
                "texture_width": model["resolution"]["width"],
                "texture_height": model["resolution"]["height"],
                "visible_bounds_width": visible[0],
                "visible_bounds_height": visible[1],
                "visible_bounds_offset": [0, visible[2], 0],
            },
            "bones": bones,
        }],
    }
    write_json(target / "data/lobecorp/geckolib/models/entity/grant_us_love.geo.json", geometry)
    write_json(target / "data/lobecorp/geckolib/animations/entity/grant_us_love.animation.json",
               {"format_version": "1.8.0", "geckolib_format_version": 2, "animations": animations})
    texture_path = target / "assets/lobecorp/geckolib/textures/entity/grant_us_love.png"
    texture_path.parent.mkdir(parents=True, exist_ok=True)
    texture_path.write_bytes(texture)
    return {"bones": len(bones), "cubes": sum(len(bone.get("cubes", [])) for bone in bones),
            "animations": list(animations), "texture_bytes": len(texture)}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--target", type=Path, required=True)
    arguments = parser.parse_args()
    print(json.dumps(export_model(arguments.model, arguments.target)))
