from pathlib import Path
import sys

from PIL import Image


def extract_line_art(source: Path, destination: Path) -> None:
    image = Image.open(source).convert("RGB")
    output = Image.new("RGBA", image.size, (0, 0, 0, 0))
    source_pixels = image.load()
    output_pixels = output.load()

    for y in range(image.height):
        for x in range(image.width):
            red, green, blue = source_pixels[x, y]
            brightness = (red + green + blue) / 3
            alpha = max(0, min(255, int((215 - brightness) * 3.4)))
            if alpha > 0:
                output_pixels[x, y] = (0, 0, 0, alpha)

    bounds = output.getbbox()
    if bounds is None:
        raise ValueError(f"No line art found in {source}")

    left, top, right, bottom = bounds
    margin = 18
    left = max(0, left - margin)
    top = max(0, top - margin)
    right = min(output.width, right + margin)
    bottom = min(output.height, bottom + margin)
    output = output.crop((left, top, right, bottom))

    maximum_height = 640
    if output.height > maximum_height:
        width = round(output.width * maximum_height / output.height)
        output = output.resize((width, maximum_height), Image.Resampling.LANCZOS)

    destination.parent.mkdir(parents=True, exist_ok=True)
    output.save(destination)
    print(f"{destination.name}: {output.width}x{output.height}")


def main() -> None:
    if len(sys.argv) != 5:
        raise SystemExit(
            "Usage: prepare_game_assets.py OUTPUT_DIR WALK_IMAGE JUMP_IMAGE FLAG_IMAGE"
        )

    output_directory = Path(sys.argv[1])
    extract_line_art(Path(sys.argv[2]), output_directory / "player_walk.png")
    extract_line_art(Path(sys.argv[3]), output_directory / "player_jump.png")
    extract_line_art(Path(sys.argv[4]), output_directory / "flag.png")


if __name__ == "__main__":
    main()
