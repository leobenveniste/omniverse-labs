"""Generate Nubo's complete local Google Play Store assets and Android launcher icons.

Outputs:
- apps/nubo/store_assets/play_store/icon_512x512.png (opaque RGB PNG)
- apps/nubo/store_assets/play_store/feature_graphic_1024x500.{png,jpg} (en-US)
- apps/nubo/store_assets/play_store/es/feature_graphic_1024x500.{png,jpg} (es-419)
- apps/nubo/store_assets/play_store/screenshot_0{1..5}_*.png (1080x1920, en-US)
- apps/nubo/store_assets/play_store/es/screenshot_0{1..5}_*.png (1080x1920, es-419)
- apps/nubo/android/app/src/main/res/mipmap-*/ic_launcher.png (legacy)
- apps/nubo/android/app/src/main/res/mipmap-*/ic_launcher_foreground.png (adaptive)
"""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps

ROOT = Path(__file__).resolve().parent.parent
NUBO = ROOT / "apps" / "nubo"
CHARS = NUBO / "assets" / "characters"
ROOMS = NUBO / "assets" / "rooms"
FONTS = ROOT / "fonts"

STORE_EN = NUBO / "store_assets" / "play_store"
STORE_ES = STORE_EN / "es"
RES_DIR = NUBO / "android" / "app" / "src" / "main" / "res"

# Nubo Design System Palette
CREAM = (255, 244, 230)
PEACH = (255, 229, 212)
LAVENDER = (235, 232, 250)
HONEY = (244, 162, 97)
HONEY_DARK = (224, 122, 51)
BERRY = (155, 114, 207)
SAGE = (86, 184, 101)
NIGHT = (31, 36, 59)
NIGHT_CARD = (43, 49, 78)
INK_DARK = (42, 45, 52)
INK_MUTED = (93, 98, 112)
INK_LIGHT = (248, 249, 252)
INK_LIGHT_MUTED = (197, 203, 224)
GOLD = (245, 183, 0)
SPARKLE = (255, 218, 117)


def load_font(name: str, size: int, weight: str | None = None) -> ImageFont.FreeTypeFont:
    path = FONTS / name
    if path.exists():
        font = ImageFont.truetype(str(path), size=size)
        if weight and hasattr(font, "set_variation_by_name"):
            try:
                font.set_variation_by_name(weight)
            except Exception:
                pass
        return font
    return ImageFont.load_default()


def vertical_gradient(size: tuple[int, int], stops: list[tuple[float, tuple[int, int, int]]]) -> Image.Image:
    w, h = size
    grad = Image.new("RGBA", (w, h))
    draw = ImageDraw.Draw(grad)
    for y in range(h):
        t = y / max(h - 1, 1)
        for i in range(len(stops) - 1):
            t0, c0 = stops[i]
            t1, c1 = stops[i + 1]
            if t0 <= t <= t1:
                u = (t - t0) / max(t1 - t0, 1e-6)
                r = int(c0[0] + (c1[0] - c0[0]) * u)
                g = int(c0[1] + (c1[1] - c0[1]) * u)
                b = int(c0[2] + (c1[2] - c0[2]) * u)
                draw.line([(0, y), (w, y)], fill=(r, g, b, 255))
                break
    return grad


def add_radial_glow(canvas: Image.Image, center: tuple[int, int], radius: int, color: tuple[int, int, int], alpha: int = 120) -> Image.Image:
    glow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(glow)
    cx, cy = center
    draw.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=(*color, alpha))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=int(radius * 0.45)))
    return Image.alpha_composite(canvas, glow)


def draw_sparkle(draw: ImageDraw.ImageDraw, cx: float, cy: float, size: float, color=(255, 218, 117, 235)) -> None:
    inner = size * 0.28
    pts = [
        (cx, cy - size),
        (cx + inner, cy - inner),
        (cx + size, cy),
        (cx + inner, cy + inner),
        (cx, cy + size),
        (cx - inner, cy + inner),
        (cx - size, cy),
        (cx - inner, cy - inner),
    ]
    draw.polygon(pts, fill=color)


def load_mascot(filename: str) -> Image.Image:
    img = Image.open(CHARS / filename).convert("RGBA")
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    return img


def paste_mascot_with_shadow(canvas: Image.Image, mascot: Image.Image, center_x: int, bottom_y: int, target_h: int) -> None:
    ratio = target_h / mascot.height
    target_w = int(mascot.width * ratio)
    m = mascot.resize((target_w, target_h), Image.Resampling.LANCZOS)

    # Soft ground contact shadow
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sw = int(target_w * 0.54)
    sh = int(target_h * 0.09)
    sd.ellipse(
        [center_x - sw // 2, bottom_y - sh // 2 - 4, center_x + sw // 2, bottom_y + sh // 2 - 4],
        fill=(60, 48, 72, 58),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=14))
    canvas.alpha_composite(shadow)

    x = center_x - target_w // 2
    y = bottom_y - target_h
    canvas.alpha_composite(m, (x, y))


def rounded_cover_crop(img: Image.Image, size: tuple[int, int], radius: int) -> Image.Image:
    fitted = ImageOps.fit(img.convert("RGBA"), size, Image.Resampling.LANCZOS, centering=(0.5, 0.5))
    mask = Image.new("L", size, 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, size[0], size[1]], radius=radius, fill=255)
    out = Image.new("RGBA", size, (0, 0, 0, 0))
    out.paste(fitted, (0, 0), mask)
    return out


def draw_pill(
    canvas: Image.Image,
    center_x: int | None,
    left_x: int | None,
    top_y: int,
    text: str,
    font: ImageFont.FreeTypeFont,
    bg_color: tuple[int, int, int, int],
    text_color: tuple[int, int, int],
    pad_x: int = 28,
    pad_y: int = 14,
    outline: tuple[int, int, int, int] | None = None,
) -> int:
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    bbox = od.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    pw = tw + pad_x * 2
    ph = th + pad_y * 2
    x0 = (center_x - pw // 2) if center_x is not None else (left_x or 0)
    od.rounded_rectangle(
        [x0, top_y, x0 + pw, top_y + ph],
        radius=ph // 2,
        fill=bg_color,
        outline=outline,
        width=2 if outline else 0,
    )
    od.text((x0 + pad_x, top_y + pad_y - bbox[1]), text, font=font, fill=(*text_color, 255))
    canvas.alpha_composite(overlay)
    return pw


def draw_centered_text(draw: ImageDraw.ImageDraw, center_x: int, top_y: int, text: str, font: ImageFont.FreeTypeFont, fill: tuple[int, int, int]) -> int:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((center_x - tw // 2, top_y - bbox[1]), text, font=font, fill=fill)
    return th


def generate_icons() -> None:
    STORE_EN.mkdir(parents=True, exist_ok=True)
    source_icon_path = NUBO / "store_assets" / "source_icon.png"

    if source_icon_path.exists():
        # User-approved closeup icon (square-cropped, opaque RGB)
        raw = Image.open(source_icon_path).convert("RGB")
        icon_rgb = ImageOps.fit(raw, (512, 512), Image.Resampling.LANCZOS, centering=(0.5, 0.5))
        icon_rgb.save(STORE_EN / "icon_512x512.png", "PNG")
    else:
        happy = load_mascot("nubo_happy.png")
        size = 512
        icon = vertical_gradient((size, size), [(0.0, CREAM), (0.55, PEACH), (1.0, LAVENDER)])
        icon = add_radial_glow(icon, (256, 268), 190, (255, 255, 255), alpha=155)
        draw = ImageDraw.Draw(icon)
        draw_sparkle(draw, 108, 128, 22, (255, 206, 92, 235))
        draw_sparkle(draw, 404, 142, 18, (255, 206, 92, 220))
        paste_mascot_with_shadow(icon, happy, center_x=256, bottom_y=452, target_h=376)
        icon_rgb = icon.convert("RGB")
        icon_rgb.save(STORE_EN / "icon_512x512.png", "PNG")

    # 2. Android Legacy Launcher Icons
    legacy_sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, s in legacy_sizes.items():
        out_dir = RES_DIR / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        icon_rgb.resize((s, s), Image.Resampling.LANCZOS).save(out_dir / "ic_launcher.png", "PNG")

    # 3. Android Adaptive Foreground Icons (108dp full-bleed closeup so face stays centered in safe zone)
    adaptive_sizes = {
        "mipmap-mdpi": 108,
        "mipmap-hdpi": 162,
        "mipmap-xhdpi": 216,
        "mipmap-xxhdpi": 324,
        "mipmap-xxxhdpi": 432,
    }
    for folder, s in adaptive_sizes.items():
        out_dir = RES_DIR / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        fg = ImageOps.fit(icon_rgb, (s, s), Image.Resampling.LANCZOS, centering=(0.5, 0.5)).convert("RGBA")
        fg.save(out_dir / "ic_launcher_foreground.png", "PNG")


def generate_feature_graphic(out_dir: Path, locale: str) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    w, h = 1024, 500
    canvas = vertical_gradient((w, h), [(0.0, CREAM), (0.55, PEACH), (1.0, LAVENDER)])

    # Subtle rounded room preview softly blended on the right half
    living = Image.open(ROOMS / "room_living.png").convert("RGBA")
    bg_room = ImageOps.fit(living, (640, h), Image.Resampling.LANCZOS)
    mask = Image.new("L", (640, h), 0)
    md = ImageDraw.Draw(mask)
    for x in range(640):
        alpha = int(min(1.0, max(0.0, (x - 40) / 240)) * 96)
        md.line([(x, 0), (x, h)], fill=alpha)
    bg_room.putalpha(mask)
    canvas.alpha_composite(bg_room, (w - 640, 0))

    canvas = add_radial_glow(canvas, (760, 260), 210, (255, 255, 255), alpha=165)

    draw = ImageDraw.Draw(canvas)
    draw_sparkle(draw, 588, 96, 18, (*SPARKLE, 235))
    draw_sparkle(draw, 932, 118, 22, (*SPARKLE, 240))
    draw_sparkle(draw, 948, 260, 12, (255, 255, 255, 230))
    draw_sparkle(draw, 610, 386, 12, (*HONEY, 200))

    # Left typography stack (8px grid)
    font_brand = load_font("Fredoka-SemiBold.ttf", 96, "Bold")
    font_tag = load_font("PlusJakartaSans.ttf", 30, "Medium")
    font_pill = load_font("PlusJakartaSans.ttf", 22, "SemiBold")

    left_x = 64
    draw.text((left_x, 96), "Nubo", font=font_brand, fill=INK_DARK)

    if locale == "es":
        tag_lines = ["Tu compañero nube 3D", "más tierno y acogedor"]
        pills = [("4 Salas", (244, 162, 97, 235), INK_DARK), ("3 Minijuegos", (155, 114, 207, 230), (255, 255, 255))]
    else:
        tag_lines = ["Your cozy 3D cloud", "companion & arcade"]
        pills = [("4 Cozy Rooms", (244, 162, 97, 235), INK_DARK), ("3 Mini-Games", (155, 114, 207, 230), (255, 255, 255))]

    ty = 224
    for line in tag_lines:
        draw.text((left_x, ty), line, font=font_tag, fill=INK_MUTED)
        ty += 40

    px = left_x
    for label, bg_col, txt_col in pills:
        pw = draw_pill(canvas, None, px, 336, label, font_pill, bg_col, txt_col, pad_x=24, pad_y=12)
        px += pw + 16

    happy = load_mascot("nubo_happy.png")
    paste_mascot_with_shadow(canvas, happy, center_x=780, bottom_y=456, target_h=388)

    rgb = canvas.convert("RGB")
    rgb.save(out_dir / "feature_graphic_1024x500.png", "PNG")
    rgb.save(out_dir / "feature_graphic_1024x500.jpg", "JPEG", quality=94)


def make_room_screenshot(
    out_path: Path,
    room_file: str,
    mascot_file: str,
    headline: str,
    subtitle: str,
    badge: str,
    pill_items: list[str],
    dark: bool = False,
) -> None:
    w, h = 1080, 1920
    if dark:
        canvas = vertical_gradient((w, h), [(0.0, (24, 28, 48)), (0.55, NIGHT), (1.0, (54, 48, 92))])
        title_col = INK_LIGHT
        sub_col = INK_LIGHT_MUTED
        badge_bg = (155, 114, 207, 235)
        badge_fg = INK_LIGHT
        pill_bg = (58, 65, 102, 225)
        pill_fg = INK_LIGHT
        pill_outline = (197, 203, 224, 90)
        frame_border = (197, 203, 224, 95)
    else:
        canvas = vertical_gradient((w, h), [(0.0, CREAM), (0.5, PEACH), (1.0, LAVENDER)])
        title_col = INK_DARK
        sub_col = INK_MUTED
        badge_bg = (*HONEY, 245)
        badge_fg = INK_DARK
        pill_bg = (255, 255, 255, 235)
        pill_fg = INK_DARK
        pill_outline = (42, 45, 52, 24)
        frame_border = (255, 255, 255, 235)

    draw = ImageDraw.Draw(canvas)
    font_badge = load_font("PlusJakartaSans.ttf", 30, "Bold")
    font_title = load_font("Fredoka-SemiBold.ttf", 86, "Bold")
    font_sub = load_font("PlusJakartaSans.ttf", 38, "Medium")
    font_pill = load_font("PlusJakartaSans.ttf", 30, "SemiBold")

    # Top header stack
    draw_pill(canvas, w // 2, None, 128, badge, font_badge, badge_bg, badge_fg, pad_x=32, pad_y=14)
    th = draw_centered_text(draw, w // 2, 232, headline, font_title, title_col)
    draw_centered_text(draw, w // 2, 232 + th + 24, subtitle, font_sub, sub_col)

    # Framed room showcase card
    card_w, card_h = 920, 1120
    card_x = (w - card_w) // 2
    card_y = 440

    # Card drop shadow
    shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle([card_x, card_y + 18, card_x + card_w, card_y + card_h + 18], radius=56, fill=(24, 20, 40, 68))
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=28))
    canvas.alpha_composite(shadow)

    room_img = Image.open(ROOMS / room_file).convert("RGBA")
    card_img = rounded_cover_crop(room_img, (card_w, card_h), radius=52)
    canvas.alpha_composite(card_img, (card_x, card_y))

    # Crisp glass border (alpha-composited)
    border_overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    bd = ImageDraw.Draw(border_overlay)
    bd.rounded_rectangle([card_x, card_y, card_x + card_w, card_y + card_h], radius=52, outline=frame_border, width=10)
    canvas.alpha_composite(border_overlay)

    # Sparkles & soft glow inside room card
    glow_color = (255, 224, 160) if dark else (255, 255, 255)
    canvas = add_radial_glow(canvas, (w // 2, card_y + 620), 250, glow_color, alpha=110)
    draw = ImageDraw.Draw(canvas)
    draw_sparkle(draw, card_x + 150, card_y + 240, 26, (*SPARKLE, 235))
    draw_sparkle(draw, card_x + card_w - 140, card_y + 300, 22, (*SPARKLE, 225))
    draw_sparkle(draw, card_x + card_w - 190, card_y + 220, 12, (255, 255, 255, 230))

    # Mascot centered in room
    mascot = load_mascot(mascot_file)
    paste_mascot_with_shadow(canvas, mascot, center_x=w // 2, bottom_y=card_y + card_h - 88, target_h=660)

    # Bottom feature pills row
    total_w = 0
    pill_widths = []
    for p in pill_items:
        bbox = draw.textbbox((0, 0), p, font=font_pill)
        pw = (bbox[2] - bbox[0]) + 56
        pill_widths.append(pw)
        total_w += pw
    gap = 24
    total_w += gap * (len(pill_items) - 1)
    px = (w - total_w) // 2
    py = 1656
    for p in pill_items:
        pw = draw_pill(canvas, None, px, py, p, font_pill, pill_bg, pill_fg, pad_x=28, pad_y=18, outline=pill_outline)
        px += pw + gap

    canvas.convert("RGB").save(out_path, "PNG")


def make_arcade_screenshot(out_path: Path, locale: str) -> None:
    w, h = 1080, 1920
    canvas = vertical_gradient((w, h), [(0.0, LAVENDER), (0.5, CREAM), (1.0, PEACH)])
    canvas = add_radial_glow(canvas, (w // 2, 760), 260, (255, 255, 255), alpha=150)

    draw = ImageDraw.Draw(canvas)
    font_badge = load_font("PlusJakartaSans.ttf", 30, "Bold")
    font_title = load_font("Fredoka-SemiBold.ttf", 86, "Bold")
    font_sub = load_font("PlusJakartaSans.ttf", 38, "Medium")
    font_card_title = load_font("Fredoka-SemiBold.ttf", 44, "SemiBold")
    font_card_desc = load_font("PlusJakartaSans.ttf", 28, "Medium")

    if locale == "es":
        badge = "ARCADE Y NUBE"
        headline = "Juega y Guarda"
        subtitle = "3 minijuegos, atuendos y sincronización"
        cards = [
            ("Lluvia Dulce", "Atrapa dulces y esquiva tostadas quemadas", HONEY),
            ("Salto Nuboso", "Salta entre nubes para juntar Monedas", (90, 169, 230)),
            ("Combo Cozy", "Une 3+ fichas antes de que acabe el tiempo", BERRY),
            ("Cápsula Estelar", "Skins, sombreros y salas coleccionables", SAGE),
        ]
    else:
        badge = "ARCADE & CLOUD"
        headline = "Play & Sync"
        subtitle = "3 mini-games, outfits & cloud saves"
        cards = [
            ("Snack Drop", "Catch sweet treats & dodge burnt toast", HONEY),
            ("Sky Hop", "Bounce up fluffy clouds for Coins", (90, 169, 230)),
            ("Match Rush", "Pop 3+ cozy tiles before time runs out", BERRY),
            ("Starlight Capsule", "Collect outfits, skins & cozy rooms", SAGE),
        ]

    draw_pill(canvas, w // 2, None, 128, badge, font_badge, (*BERRY, 235), INK_LIGHT, pad_x=32, pad_y=14)
    th = draw_centered_text(draw, w // 2, 232, headline, font_title, INK_DARK)
    draw_centered_text(draw, w // 2, 232 + th + 24, subtitle, font_sub, INK_MUTED)

    draw_sparkle(draw, 220, 560, 26, (*SPARKLE, 235))
    draw_sparkle(draw, 860, 610, 24, (*SPARKLE, 235))
    draw_sparkle(draw, 820, 490, 14, (255, 255, 255, 235))

    happy = load_mascot("nubo_happy.png")
    paste_mascot_with_shadow(canvas, happy, center_x=w // 2, bottom_y=940, target_h=450)

    # Stacked feature cards on 8px grid
    card_w = 888
    card_h = 168
    card_x = (w - card_w) // 2
    cy = 1020
    for title, desc, accent in cards:
        # Soft card shadow
        shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        sd = ImageDraw.Draw(shadow)
        sd.rounded_rectangle([card_x, cy + 10, card_x + card_w, cy + card_h + 10], radius=36, fill=(42, 45, 52, 28))
        shadow = shadow.filter(ImageFilter.GaussianBlur(radius=16))
        canvas.alpha_composite(shadow)

        draw = ImageDraw.Draw(canvas)
        draw.rounded_rectangle([card_x, cy, card_x + card_w, cy + card_h], radius=36, fill=(255, 255, 255, 242))
        # Accent circle icon badge
        cx0 = card_x + 40
        cy0 = cy + (card_h - 88) // 2
        draw.ellipse([cx0, cy0, cx0 + 88, cy0 + 88], fill=(*accent, 235))
        draw_sparkle(draw, cx0 + 44, cy0 + 44, 22, (255, 255, 255, 245))

        draw.text((cx0 + 116, cy + 36), title, font=font_card_title, fill=INK_DARK)
        draw.text((cx0 + 116, cy + 96), desc, font=font_card_desc, fill=INK_MUTED)
        cy += card_h + 28

    canvas.convert("RGB").save(out_path, "PNG")


def generate_screenshots(out_dir: Path, locale: str) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    if locale == "es":
        make_room_screenshot(
            out_dir / "screenshot_01_welcome.png",
            "room_living.png", "nubo_happy.png",
            "Conoce a Nubo", "Tu compañero nube más acogedor",
            "SALÓN", ["Acariciar", "Alegría", "Nivel XP"],
        )
        make_room_screenshot(
            out_dir / "screenshot_02_kitchen.png",
            "room_kitchen.png", "nubo_eating.png",
            "Alimenta y Mima", "Arrastra snacks y sube su alegría",
            "COCINA", ["Snacks", "Comida", "Recompensas"],
        )
        make_room_screenshot(
            out_dir / "screenshot_03_spa.png",
            "room_bath.png", "nubo_idle.png",
            "Hora de Spa", "Frota, burbujea y gana brillos",
            "SPA", ["Burbujas", "Limpieza", "Relax"],
        )
        make_room_screenshot(
            out_dir / "screenshot_04_bedroom.png",
            "room_bedroom_night.png", "nubo_sleepy.png",
            "Dulces Sueños", "Duerme a Nubo y gana XP",
            "DORMITORIO", ["Lámpara", "Energía", "XP Nocturna"],
            dark=True,
        )
        make_arcade_screenshot(out_dir / "screenshot_05_arcade.png", "es")
    else:
        make_room_screenshot(
            out_dir / "screenshot_01_welcome.png",
            "room_living.png", "nubo_happy.png",
            "Meet Nubo", "Your cozy 3D cloud companion",
            "LIVING ROOM", ["Pet & Play", "Sparkles", "Level XP"],
        )
        make_room_screenshot(
            out_dir / "screenshot_02_kitchen.png",
            "room_kitchen.png", "nubo_eating.png",
            "Feed & Treat", "Drag sweet snacks & boost joy",
            "KITCHEN", ["Treats", "Food", "Rewards"],
        )
        make_room_screenshot(
            out_dir / "screenshot_03_spa.png",
            "room_bath.png", "nubo_idle.png",
            "Bubbly Spa Time", "Scrub, splash & earn sparkles",
            "SPA", ["Bubbles", "Clean", "Relax"],
        )
        make_room_screenshot(
            out_dir / "screenshot_04_bedroom.png",
            "room_bedroom_night.png", "nubo_sleepy.png",
            "Sweet Dreams", "Tuck Nubo in for Dream XP",
            "BEDROOM", ["Night Lamp", "Rest", "Dream XP"],
            dark=True,
        )
        make_arcade_screenshot(out_dir / "screenshot_05_arcade.png", "en")


def main() -> None:
    generate_icons()
    generate_feature_graphic(STORE_EN, "en")
    generate_feature_graphic(STORE_ES, "es")
    generate_screenshots(STORE_EN, "en")
    generate_screenshots(STORE_ES, "es")
    print("Generated Nubo Play Store assets and Android launcher icons successfully.")


if __name__ == "__main__":
    main()
