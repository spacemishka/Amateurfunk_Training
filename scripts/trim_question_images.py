"""
Schneidet leere weisse Raender aus den Fragengrafiken (question_images/*.png).

Hintergrund: Die Grafiken werden beim Clip aus dem PDF mit grosszuegigem Rand
gerendert. Bei hohen Grafiken (z. B. NI103: 4 Schaltungen untereinander) fuehrt
der leere Rand dazu, dass die Grafik in der App nur winzig dargestellt wird.

Aufruf:
    python scripts/trim_question_images.py            # nur Bericht (dry run)
    python scripts/trim_question_images.py --apply    # Bilder beschneiden
"""
import os
import sys
import glob
from PIL import Image, ImageChops

IMG_DIR = "app/src/main/assets/question_images"
APPLY = "--apply" in sys.argv
PAD = 6          # Pixel Weissrand stehen lassen
THRESHOLD = 250  # alles >= 250 gilt als weiss


def trim(path):
    im = Image.open(path)
    if im.mode in ("RGBA", "LA", "P"):
        im = im.convert("RGB")
    gray = im.convert("L")
    # Binaermaske: alles dunkler als THRESHOLD = Inhalt
    mask = gray.point(lambda p: 0 if p >= THRESHOLD else 255)
    bbox = mask.getbbox()
    if not bbox:
        return None
    w, h = im.size
    x0 = max(0, bbox[0] - PAD)
    y0 = max(0, bbox[1] - PAD)
    x1 = min(w, bbox[2] + PAD)
    y1 = min(h, bbox[3] + PAD)
    # Nichts wegschneiden, wenn der Gewinn winzig ist
    if (x1 - x0) > w * 0.98 and (y1 - y0) > h * 0.98:
        return None
    return im.crop((x0, y0, x1, y1))


def main():
    files = sorted(glob.glob(os.path.join(IMG_DIR, "*.png")))
    changed = 0
    saved_px = 0
    for f in files:
        before = Image.open(f).size
        out = trim(f)
        if out is None:
            continue
        w, h = out.size
        ratio_before = round(max(before) / max(1, min(before)), 2)
        ratio_after = round(max(out.size) / max(1, min(out.size)), 2)
        print(f"{os.path.basename(f):16} {before[0]}x{before[1]} -> {w}x{h}   "
              f"Verhaeltnis {ratio_before} -> {ratio_after}")
        changed += 1
        saved_px += before[0] * before[1] - w * h
        if APPLY:
            out.save(f)
    print(f"\n{changed} von {len(files)} Bildern betroffen"
          + (" (beschnitten)" if APPLY else " (dry run, nichts geaendert)"))


if __name__ == "__main__":
    main()
