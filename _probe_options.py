
import sys, re, json, pymupdf as fitz
d = fitz.open(sys.argv[1])
def norm(s):
    s = s.replace('\u00ad','').replace('\u2011','-').replace('\u00a0',' ')
    s = re.sub(r'(\w)-\s*\n\s*([a-zäöüß])', r'\1\2', s)
    s = re.sub(r'\s+', ' ', s)
    return s
QID = re.compile(r'(?<![\w])([A-Z]{1,3}\d{3})(?![\w])')
OPT = re.compile(r'(?<![\w.])([A-D])\s+(?=[A-ZÄÖÜ0-9a-z„"(])')
out = {}
for page in d:
    w = page.rect.width
    for side in ('L','R'):
        clip = fitz.Rect(0,0,w/2,page.rect.height) if side=='L' else fitz.Rect(w/2,0,w,page.rect.height)
        t = norm(page.get_text('text', clip=clip))
        toks = [(m.start(), 'q', m.group(1)) for m in QID.finditer(t)] + \
               [(m.start(), 'o', m.group(1)) for m in OPT.finditer(t)]
        toks.sort()
        state = {'cur': None}
        def flush(t=t, page=page, side=side, state=state):
            cur = state['cur']
            if cur and len(cur[2]) == 4:
                opts = []
                for i,(letter, pos) in enumerate(cur[2]):
                    end = cur[2][i+1][1] if i+1 < len(cur[2]) else min(len(t), pos+900)
                    opts.append([letter, t[pos:end].strip()])
                out.setdefault(cur[0], []).append({'page': page.number+1, 'side': side, 'options': opts})
        for pos, kind, val in toks:
            if kind == 'q':
                flush(); state['cur'] = (val, pos, [])
            elif state['cur'] is not None and len(state['cur'][2]) < 4 and all(l != val for l,_ in state['cur'][2]):
                state['cur'][2].append((val, pos))
        flush()
json.dump(out, open(sys.argv[2],'w',encoding='utf-8'), ensure_ascii=False)
print('qids mit 4 Optionen:', len(out))
