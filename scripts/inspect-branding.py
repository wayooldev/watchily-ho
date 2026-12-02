from collections import Counter
from PIL import Image

for path in [
    r"C:\Projects\watchily-ho\public\branding\bingely-mark.png",
    r"C:\Projects\watchily-ho\public\branding\bingely-lockup.png",
]:
    im = Image.open(path)
    print("===", path.split("\\")[-1], im.size, im.mode)
    w, h = im.size
    pts = [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1), (w // 2, h // 2), (10, 10)]
    for p in pts:
        print(" ", p, im.getpixel(p))
    crop = im.crop((0, 0, 64, 64))
    colors = Counter(crop.getdata())
    print(" corner unique", len(colors), "top", colors.most_common(5))
