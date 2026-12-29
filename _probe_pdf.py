
import sys, pymupdf as fitz, re, json
d = fitz.open(sys.argv[1])
def norm(s):
    s = s.replace('\u00ad','').replace('\u2011','-')
    s = re.sub(r'(\w)-\s*\n\s*([a-zäöüß])', r'\1\2', s)
    s = re.sub(r'\s+', ' ', s)
    return s
out = []
for page in d:
    w = page.rect.width
    for clip in (fitz.Rect(0,0,w/2,page.rect.height), fitz.Rect(w/2,0,w,page.rect.height)):
        t = norm(page.get_text('text', clip=clip))
        if t.strip():
            out.append({'page': page.number+1, 'text': t})
json.dump(out, open(sys.argv[2],'w',encoding='utf-8'), ensure_ascii=False)
print('segments', len(out))
