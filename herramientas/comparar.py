"""Compara dos carpetas de HTML ignorando espacios, comillas y orden de atributos.

Uso: python3 herramientas/comparar.py <carpeta-original> web
Sirvió para comprobar que el generador Java da las mismas páginas que la web v4 (Python).
"""
import sys, json, html, difflib, pathlib
from html.parser import HTMLParser
IGNORAR_ATTR = {"data-precio-de"}
class T(HTMLParser):
    def __init__(s): super().__init__(convert_charrefs=True); s.t=[]; s.en_json=False
    def handle_starttag(s,tag,a):
        a=[(k,v) for k,v in a if k not in IGNORAR_ATTR and not (tag=="meta" and dict(a).get("name")=="sentirse-api")]
        if tag=="meta" and not a: return
        s.en_json = tag=="script" and ("type","application/json") in a
        s.t.append(("<"+tag, tuple(sorted(a))))
    def handle_startendtag(s,tag,a): s.handle_starttag(tag,a)
    def handle_endtag(s,tag): s.t.append(("</"+tag,)); s.en_json=False
    def handle_data(s,d):
        if s.en_json: s.t.append(("json", json.dumps(json.loads(d), sort_keys=True, ensure_ascii=False))); return
        d=" ".join(d.split())
        if d: s.t.append(("txt",d))
def tokens(p):
    x=T(); x.feed(pathlib.Path(p).read_text(encoding="utf-8"))
    out=[]; dentro=False
    for t in x.t:
        if t[0]=="<symbol" and dict(t[1]).get("id","").startswith("t-"): dentro=True; continue
        if dentro:
            if t[0]=="</symbol": dentro=False
            continue
        out.append(t)
    return out
a,b=map(pathlib.Path,sys.argv[1:3]); malos=0
for f in sorted(a.glob("*.html")):
    ta,tb=tokens(f),tokens(b/f.name)
    # quitar contenido de símbolos t-* del original (no se usan)
    if ta==tb: print("IGUAL ",f.name,len(ta)); continue
    malos+=1; print("DISTINTO",f.name)
    for l in list(difflib.unified_diff([repr(t) for t in ta],[repr(t) for t in tb],lineterm="",n=1))[:40]: print("  ",l[:300])
sys.exit(1 if malos else 0)
