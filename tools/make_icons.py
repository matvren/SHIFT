"""Generate legacy launcher PNGs and the Play Store icon for SHIFT."""
import os
from PIL import Image, ImageDraw, ImageFilter

BG = (16, 20, 24)
BG2 = (23, 29, 34)
LIME = (163, 243, 107)
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "app", "src", "main", "res")


def draw_symbol(size, scale=1.0, cx=0.0, cy=0.0):
    """Draw the pin + trail on a transparent RGBA image of `size` px.

    The geometry is expressed in a 108-unit design space, mapped to the
    image with `scale` (image px per design unit) and an offset.
    """
    ss = 4  # supersample factor
    big = size * ss
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def u(v):
        return (v * scale + cx) * ss

    def off():
        return (size / 2.0) * ss - 54 * scale * ss

    ox, oy = off() + cx * ss, off() + cy * ss

    def P(x, y):
        return (ox + x * scale * ss, oy + y * scale * ss)

    def rrect(x0, y0, x1, y1, r, color):
        d.rounded_rectangle([P(x0, y0), P(x1, y1)], radius=r * scale * ss, fill=color)

    # Trail bars
    rrect(23, 38, 37, 44, 3, LIME + (115,))
    rrect(15, 51, 36, 57, 3, LIME + (190,))
    rrect(25, 64, 37, 70, 3, LIME + (115,))

    # Pin body: circle + tip
    c = P(60, 44)
    r = 17 * scale * ss
    d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=LIME + (255,))
    d.polygon([P(46.5, 55.5), P(73.5, 55.5), P(60, 82)], fill=LIME + (255,))
    d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=LIME + (255,))

    # Cut-out center
    hr = 6.5 * scale * ss
    d.ellipse([c[0] - hr, c[1] - hr, c[0] + hr, c[1] + hr], fill=(0, 0, 0, 0))

    return img.resize((size, size), Image.LANCZOS)


def legacy_icon(size, round_icon=False):
    ss = 4
    big = size * ss
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if round_icon:
        d.ellipse([0, 0, big - 1, big - 1], fill=BG + (255,))
    else:
        d.rounded_rectangle([0, 0, big - 1, big - 1], radius=int(big * 0.22), fill=BG + (255,))
    # subtle inner surface glow
    glow = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gr = int(big * 0.46)
    gd.ellipse([big // 2 - gr, big // 2 - gr, big // 2 + gr, big // 2 + gr], fill=BG2 + (255,))
    if round_icon:
        mask = Image.new("L", (big, big), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, big - 1, big - 1], fill=255)
        img.paste(glow, (0, 0), mask)
    else:
        mask = Image.new("L", (big, big), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, big - 1, big - 1], radius=int(big * 0.22), fill=255)
        img.paste(glow, (0, 0), mask)
    img = img.resize((size, size), Image.LANCZOS)

    sym = draw_symbol(size, scale=size / 108.0 * 0.86)
    img.alpha_composite(sym, (0, 0))
    return img


def main():
    dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in dens.items():
        out = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(out, exist_ok=True)
        legacy_icon(px, False).save(os.path.join(out, "ic_launcher.png"))
        legacy_icon(px, True).save(os.path.join(out, "ic_launcher_round.png"))
        print("wrote", out)

    # Play Store icon (512, full bleed square with rounded content)
    icon = legacy_icon(512, False)
    icon.save(os.path.join(ROOT, "app", "playstore-icon.png"))
    print("wrote playstore-icon.png")


if __name__ == "__main__":
    main()
