"""Batch crop, frame, and mask raw images into Slay the Spire card art (250x190 & 500x380).

Reads official Attack/Skill/Power portrait alpha masks from Slay the Spire's desktop-1.0.jar
so portraits fit card frames cleanly without corner bleed. Composites transparent-background
inputs (such as PRTS operator art) onto a Rhine Lab dark cyan-slate gradient backdrop.

Usage:
    python tools/import_card_art.py                 # Import all images from art_raw/
    python tools/import_card_art.py --portrait      # Bias crop toward upper quarter for faces
    python tools/import_card_art.py --status        # Show how many of the 80 cards have custom art
"""

import argparse
import io
import json
import re
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path
from PIL import Image, ImageDraw, ImageOps

ROOT = Path(__file__).resolve().parents[1]
MAIN_JAVA = ROOT / "src/main/java/Ptilopsis/Ptilopsis.java"
CARDS_DIR = ROOT / "src/main/java/Ptilopsis/cards"
THREAD_EFFECT_JAVA = CARDS_DIR / "ThreadEffectCard.java"
OUT_DIR = ROOT / "src/main/resources/PtilopsisResources/img/cards"
POM_XML = ROOT / "pom.xml"
EXTS = {".png", ".jpg", ".jpeg", ".webp", ".bmp"}
SIZES = (("", (250, 190)), ("_p", (500, 380)))
MASK_SOURCES = {
    "ATTACK": "images/1024Portraits/red/attack/strike.png",
    "SKILL": "images/1024Portraits/red/skill/defend.png",
    "POWER": "images/1024Portraits/red/power/inflame.png",
}


def registered_cards() -> dict[str, str]:
    """Return {CardId: CardType} for all 80 registered cards and 20 derived ThreadEffectCard IDs."""
    text = MAIN_JAVA.read_text(encoding="utf-8")
    block = text.split("receiveEditCards")[1].split("for (AbstractCard")[0]
    result = {}
    for cid in re.findall(r"new (\w+)\(\)", block):
        src = (CARDS_DIR / f"{cid}.java").read_text(encoding="utf-8")
        m = re.search(r"CardType\.(ATTACK|SKILL|POWER)", src)
        result[cid] = m.group(1) if m else "SKILL"
    if THREAD_EFFECT_JAVA.exists():
        te_src = THREAD_EFFECT_JAVA.read_text(encoding="utf-8")
        area_m = re.search(r"dealsAreaDamage\(\)\s*\{([^}]+)\}", te_src)
        dmg_m = re.search(r"dealsDamage\(\)\s*\{([^}]+)\}", te_src)
        attack_enums = set(re.findall(r"==\s*(\w+)", (area_m.group(1) if area_m else "") + " " + (dmg_m.group(1) if dmg_m else "")))
        for enum_name, card_id in re.findall(r"([A-Z_]+)\(\"(\w+)\"\)", te_src):
            result[card_id] = "ATTACK" if enum_name in attack_enums else "SKILL"
    return result


def load_sts_masks() -> dict[str, dict[tuple[int, int], Image.Image]]:
    """Load exact 500x380 and 250x190 alpha masks from desktop-1.0.jar."""
    tree = ET.parse(POM_XML)
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    steam_el = tree.find(".//m:properties/m:Steam.path", ns)
    steam_path = Path(steam_el.text.strip()) if steam_el is not None else Path("C:/Program Files (x86)/Steam/steamapps")
    jar_path = steam_path / "common/SlayTheSpire/desktop-1.0.jar"
    if not jar_path.exists():
        print(f"[WARN] desktop-1.0.jar not found at {jar_path}; skipping frame alpha masks.")
        return {}

    masks: dict[str, dict[tuple[int, int], Image.Image]] = {}
    with zipfile.ZipFile(jar_path) as zf:
        for card_type, entry in MASK_SOURCES.items():
            raw = Image.open(io.BytesIO(zf.read(entry))).convert("RGBA")
            alpha_500 = raw.getchannel("A")
            alpha_250 = alpha_500.resize((250, 190), Image.Resampling.LANCZOS)
            masks[card_type] = {(500, 380): alpha_500, (250, 190): alpha_250}
    return masks


def make_backdrop(size: tuple[int, int], card_type: str) -> Image.Image:
    """Create a subtle Rhine-Lab dark slate/cyan gradient backdrop for transparent cutouts."""
    w, h = size
    bg = Image.new("RGBA", (w, h))
    draw = ImageDraw.Draw(bg)
    top_rgb = {"ATTACK": (26, 46, 62), "SKILL": (20, 44, 58), "POWER": (28, 38, 66)}.get(card_type, (20, 44, 58))
    bot_rgb = (10, 18, 28)
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(top_rgb[0] * (1 - t) + bot_rgb[0] * t)
        g = int(top_rgb[1] * (1 - t) + bot_rgb[1] * t)
        b = int(top_rgb[2] * (1 - t) + bot_rgb[2] * t)
        draw.line([(0, y), (w, y)], fill=(r, g, b, 255))
    return bg


def has_transparency(img: Image.Image) -> bool:
    if img.mode != "RGBA":
        return False
    lo, _ = img.getchannel("A").getextrema()
    return lo < 245


def crop_and_fit(img: Image.Image, size: tuple[int, int], cx: float, cy: float, zoom: float, trim_alpha: bool, contain: bool = False, pad_top: float = 0.0) -> Image.Image:
    work = img
    if trim_alpha and has_transparency(work):
        bbox = work.getchannel("A").getbbox()
        if bbox:
            work = work.crop(bbox)
    if pad_top > 0.0:
        extra = int(work.height * pad_top)
        padded = Image.new("RGBA", (work.width, work.height + extra), (0, 0, 0, 0))
        padded.alpha_composite(work, (0, extra))
        work = padded
    if contain:
        w, h = size
        scale = min((w * 0.84) / max(1, work.width), (h * 0.84) / max(1, work.height)) * zoom
        nw, nh = max(1, int(work.width * scale)), max(1, int(work.height * scale))
        resized = work.resize((nw, nh), Image.Resampling.LANCZOS)
        layer = Image.new("RGBA", size, (0, 0, 0, 0))
        px = int((w - nw) * cx)
        py = int((h - nh) * cy)
        layer.alpha_composite(resized, (px, py))
        return layer
    if zoom > 1.0:
        w, h = work.size
        nw, nh = max(1, int(w / zoom)), max(1, int(h / zoom))
        x0 = max(0, min(w - nw, int((w - nw) * cx)))
        y0 = max(0, min(h - nh, int((h - nh) * cy)))
        work = work.crop((x0, y0, x0 + nw, y0 + nh))
    return ImageOps.fit(work, size, method=Image.Resampling.LANCZOS, centering=(cx, cy))


def print_status(cards: dict[str, str]) -> None:
    done = [cid for cid in cards if (OUT_DIR / f"{cid}.png").exists()]
    missing = [cid for cid in cards if cid not in done]
    print(f"Custom card art: {len(done)} / {len(cards)}")
    if missing:
        print("Missing:", ", ".join(missing))


def import_images(src_dir: Path, cards: dict[str, str], default_cy: float, allow_any: bool) -> None:
    if not src_dir.exists():
        src_dir.mkdir(parents=True, exist_ok=True)
        print(f"Created empty folder: {src_dir}")
        return

    overrides: dict[str, dict] = {}
    crops_file = src_dir / "crops.json"
    if crops_file.exists():
        overrides = json.loads(crops_file.read_text(encoding="utf-8"))

    masks = load_sts_masks()
    lookup = {cid.lower(): cid for cid in cards}
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    imported = 0

    for path in sorted(src_dir.iterdir()):
        if not path.is_file() or path.suffix.lower() not in EXTS:
            continue
        stem = path.stem
        canonical = lookup.get(stem.lower())
        if canonical is None:
            if not allow_any:
                print(f"[SKIP] Unknown card ID '{stem}' ({path.name}).")
                continue
            canonical = stem
            card_type = "SKILL"
        else:
            card_type = cards[canonical]

        cfg = overrides.get(canonical, {})
        cx = float(cfg.get("cx", 0.5))
        cy = float(cfg.get("cy", default_cy))
        zoom = float(cfg.get("zoom", 1.0))
        trim_alpha = bool(cfg.get("trim_alpha", False))
        contain = bool(cfg.get("contain", False))
        pad_top = float(cfg.get("pad_top", 0.0))

        with Image.open(path) as raw:
            img = ImageOps.exif_transpose(raw).convert("RGBA")
            transparent = has_transparency(img) or contain or pad_top > 0.0
            for suffix, size in SIZES:
                fitted = crop_and_fit(img, size, cx, cy, zoom, trim_alpha, contain, pad_top)
                if transparent:
                    canvas = make_backdrop(size, card_type)
                    canvas.alpha_composite(fitted)
                    fitted = canvas
                if card_type in masks:
                    fitted.putalpha(masks[card_type][size])
                out_path = OUT_DIR / f"{canonical}{suffix}.png"
                fitted.save(out_path, format="PNG", optimize=True)
        print(f"[OK] {path.name} -> {canonical}.png ({card_type})")
        imported += 1

    print(f"Done. Imported {imported} card(s).")
    print_status(cards)


def main() -> None:
    parser = argparse.ArgumentParser(description="Import, crop, and mask StS card art for Ptilopsis.")
    parser.add_argument("--src", type=Path, default=ROOT / "art_raw", help="Input folder containing raw images.")
    parser.add_argument("--portrait", action="store_true", help="Bias crop toward upper quarter (cy=0.25).")
    parser.add_argument("--center-y", type=float, default=None, help="Custom default vertical crop anchor.")
    parser.add_argument("--allow-any", action="store_true", help="Also allow non-registered names.")
    parser.add_argument("--status", action="store_true", help="Only print current card art completion progress.")
    args = parser.parse_args()

    cards = registered_cards()
    if args.status:
        print_status(cards)
        return

    cy = args.center_y if args.center_y is not None else (0.25 if args.portrait else 0.5)
    import_images(args.src, cards, cy, args.allow_any)


if __name__ == "__main__":
    main()
