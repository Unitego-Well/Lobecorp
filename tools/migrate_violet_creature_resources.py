import argparse
import json
import shutil
from pathlib import Path

from export_grant_us_love_model import export_model


def migrate(source, target):
    model_path = target / "data/lobecorp/geckolib/models/entity/grant_us_love.bbmodel"
    result = export_model(model_path, target)
    for name in ("training_rabbits", "fruit_of_understanding", "fruit_bullet"):
        for origin_directory, destination_directory, suffix in (
                ("geo/entity", "data/lobecorp/geckolib/models/entity", ".geo.json"),
                ("animations/entity", "data/lobecorp/geckolib/animations/entity", ".animation.json")):
            destination = target / destination_directory / (name + suffix)
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source / origin_directory / (name + suffix), destination)
    for path in (source / "textures/geo/entity").glob("*.png"):
        if path.stem.startswith(("training_rabbits", "fruit_of_understanding", "fruit_bullet")):
            destination = target / "assets/lobecorp/geckolib/textures/entity" / path.name
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, destination)
    for directory in ("textures/item/spawn_egg", "sounds"):
        for path in (source / directory).iterdir():
            if path.is_file():
                destination = target / "assets/lobecorp" / directory / path.name
                destination.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(path, destination)
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--target", type=Path, required=True)
    arguments = parser.parse_args()
    print(json.dumps(migrate(arguments.source, arguments.target)))
