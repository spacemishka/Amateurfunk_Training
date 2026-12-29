
import sys, fitz, re
pdf = sys.argv[1]
d = fitz.open(pdf)
print('Seiten:', d.page_count)
norm = lambda s: re.sub(r'\s+', ' ', s)
for pi in range(d.page_count):
    page = d[pi]
    w = page.rect.width
    left = norm(page.get_text('text', clip=fitz.Rect(0, 0, w/2, page.rect.height)))
    right = norm(page.get_text('text', clip=fitz.Rect(w/2, 0, w, page.rect.height)))
    for name, txt in (('L', left), ('R', right)):
        for m in re.finditer(r'145 000 000|145000000', txt):
            a = max(0, m.start()-350); b = min(len(txt), m.end()+450)
            print(f'--- Seite {pi+1} Spalte {name} ---')
            print(txt[a:b])
            print()
