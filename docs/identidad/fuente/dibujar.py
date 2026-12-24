"""Dibuja los tres iconos de KiloTrazo como geometría limpia, en los píxeles (1024×1024) de los diseños originales.
Salida: vectores de Android y vistas en SVG. Requiere: pip install skia-pathops fonttools
Uso: python3 dibujar.py CARPETA_RES CARPETA_SVG"""
import os, sys
from fontTools.svgLib.path import parse_path
from pathops import LineCap, LineJoin, Path, PathOp, PathVerb, op

def P(d):
    p = Path(); parse_path(d, p.getPen(glyphSet=None)); return p
def trazo(d, ancho, cap=LineCap.ROUND_CAP):
    p = P(d)
    p.stroke(ancho, cap, LineJoin.ROUND_JOIN, 4); p.convertConicsToQuads(0.05); p.simplify(); return p
def une(*a):
    r = a[0]
    for x in a[1:]: r = op(r, x, PathOp.UNION)
    return r
def quita(a, *b):
    for x in b: a = op(a, x, PathOp.DIFFERENCE)
    return a
def corta(a, b): return op(a, b, PathOp.INTERSECTION)
def mueve(d, dx):  # solo para caminos con coordenadas absolutas M, L, C
    out, i = [], 0
    import re
    for t in re.findall(r"[MLCZ]|-?\d+(?:\.\d+)?", d):
        if t in "MLCZ": out.append(t); i = 0
        else: out.append(f"{float(t) + (dx if i % 2 == 0 else 0):g}"); i += 1
    return " ".join(out)
def texto(p):
    n = lambda v: f"{round(v, 1):g}"; s = ""
    for v, pts in p:
        c = " ".join(f"{n(x)},{n(y)}" for x, y in pts)
        s += {PathVerb.MOVE: "M", PathVerb.LINE: "L", PathVerb.QUAD: "Q", PathVerb.CUBIC: "C", PathVerb.CLOSE: "Z"}[v] + c
    return s
def elipse(cx, cy, rx, ry): return P(f"M{cx-rx},{cy}A{rx},{ry} 0 1 1 {cx+rx},{cy}A{rx},{ry} 0 1 1 {cx-rx},{cy}Z")

# --- La línea de evolución (común): sube desde el centro hasta la punta; abajo cambia según el icono
SUBE = "M500,546 L512,546 C660,546 763,446 785,254"
BAJA_RECTA = "M524,546 L512,546 C364,546 262,614 239,769"
COLA = P("M513,526 C362,526 267,614 267,712 C267,751 289,780 325,788 C312,771 306,751 306,729 C306,640 384,566 513,566 Z")
def linea(cola): 
    sube = trazo(SUBE, 40)
    return une(corta(sube, P("M512,0L1024,0L1024,1024L512,1024Z")), COLA) if cola else une(sube, trazo(BAJA_RECTA, 40))
def halo(l):
    h = Path(l); h.stroke(38, LineCap.ROUND_CAP, LineJoin.ROUND_JOIN, 4); h.convertConicsToQuads(0.05); h.simplify(); return une(h, l)

def bascula():
    cuerpo = une(P("M352,790 C308,790 276,760 272,720 L233,388 C228,342 262,308 308,308 L716,308 C762,308 796,342 791,388 L757,724 C753,764 727,790 687,790 Z"),
                 P("M308,308 L330,308 C343,308 351,303 360,295 A220,220 0 0 1 664,295 C673,303 681,308 694,308 L694,400 L308,400 Z"))
    cara = une(P("M362,766 C322,766 299,748 295,712 L257,384 C253,350 274,331 306,331 L718,331 C750,331 771,350 767,384 L734,712 C730,748 712,766 676,766 Z"),
               P("M340,331 C352,331 358,324 362,316 A220,220 0 0 1 662,316 C666,324 672,331 684,331 L684,420 L340,420 Z"), P("M330,308 C343,308 351,303 360,295 A220,220 0 0 1 664,295 C673,303 681,308 694,308 L684,331 L340,331 Z"))
    ventana = P("M381,354 C373,343 375,335 384,326 C452,249 572,249 640,326 C649,335 651,343 643,354 L602,411 C595,421 583,423 573,416 C537,389 487,389 451,416 C441,423 429,421 422,411 Z")
    escala = trazo("M418,340 C470,289 554,289 606,340", 18)
    aguja = corta(trazo("M512,351 L512,420", 18), ventana)
    l = linea(True); h = halo(l)
    # La esquina de abajo a la izquierda queda redondeada junto al final de la línea.
    esquina = P("M200,722 L323,722 C324,762 344,790 376,790 L376,830 L200,830 Z"); arriba = P("M200,200 L330,200 L330,690 L200,690 Z")
    h = une(h, quita(esquina, arriba))
    return une(quita(cuerpo, ventana, h), escala), quita(cuerpo, cara, h), une(l, aguja)

def silueta():
    izq = "M336,254 C336,330 356,364 375,404 C388,432 394,465 394,505 C394,560 339,620 339,712 C339,735 342,752 345,771 C347,783 354,790 366,790"
    fuera = izq + " L658,790 C670,790 677,783 679,771 C682,752 685,735 685,712 C685,620 630,560 630,505 C630,465 636,432 649,404 C668,364 688,330 688,254 C688,241 681,234 668,234 L356,234 C343,234 336,241 336,254 Z"
    cuello = P("M406,200 L406,278 A106,106 0 0 0 618,278 L618,200 Z")
    esquinas = une(P("M386,230 L386,234 C399,234 406,241 406,254 L410,254 L410,230 Z"), P("M638,230 L638,234 C625,234 618,241 618,254 L614,254 L614,230 Z"))
    cuerpo = quita(P(fuera), cuello, esquinas)
    cara = corta(P(mueve(fuera, 22)), P(mueve(fuera, -22)))
    l = linea(False); h = halo(l)
    return quita(cuerpo, h), quita(cuerpo, cara, h), l

def cinta():
    l = linea(True); h = halo(l)
    borde = "M232,548 C262,600 380,635 512,635 C644,635 762,600 792,548"
    lado = P(borde + " L792,664 C785,722 680,771 512,771 C344,771 239,722 232,664 Z")
    from math import radians, sin
    marcas = [trazo(f"M{512+280*sin(radians(g)):.1f},{y0} L{512+280*sin(radians(g)):.1f},{y1}", 18) for g, y0, y1 in ((-21, 600, 688), (0, 600, 716), (21, 600, 688), (39, 580, 690), (56, 560, 640))]
    aro = elipse(512, 510, 279, 110)
    dentro = elipse(512, 522, 197, 66)
    ranura = quita(elipse(512, 522, 213, 82), dentro)
    paredes = une(trazo("M307,522 L307,640", 16), trazo("M717,522 L717,640", 16))
    frente = quita(corta(aro, P("M307,522 L717,522 L717,640 L307,640 Z")), elipse(512, 522, 213, 82))
    dial_i = une(trazo("M374,359 L341,324", 17), corta(trazo("M341,324 C440,240 584,240 683,324", 17), P("M0,0L512,0L512,1024L0,1024Z")), trazo("M431,303 L438,325", 13))
    dial_d = une(trazo("M650,359 L683,324", 17), corta(trazo("M341,324 C440,240 584,240 683,324", 17), P("M512,0L1024,0L1024,1024L512,1024Z")), trazo("M512,263 L512,308", 17), trazo("M593,303 L586,325", 13))
    dial_i = quita(dial_i, dial_d)
    ring = quita(aro, ranura, paredes, h)
    luz = une(ring, quita(lado, h, *marcas), dial_i)
    s_aro = quita(corta(aro, elipse(512, 522, 279, 110)), dentro, frente, ranura, paredes, h)
    s_lado = quita(corta(lado, P("M684,500 L800,500 L800,800 L640,800 C676,770 684,740 684,700 Z")), h, *marcas)
    return luz, une(s_aro, s_lado), une(l, dial_d)

ICONOS = {"bascula": bascula, "silueta": silueta, "cinta": cinta}
# El cuadrado azul (818 px, centro 512) ocupa los 72 dp visibles de 108; la figura va al 90 %.
ESC = 72 / 818 * 0.9; MOV = 54 - 512 * ESC
AZUL = ("#283267", "#181B3A"); LINEA = ("#FD6365", "#FF9C6B"); LUZ = ("#FFFFFF", "#E3EDF6"); SOMBRA = ("#DFE8F0", "#BFD0DF")

def grad(ns, c, x1, y1, x2, y2):
    return f'''<aapt:attr name="android:fillColor">
                <gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}" android:startColor="{c[0].replace('#', '#FF')}" android:endColor="{c[1].replace('#', '#FF')}" />
            </aapt:attr>'''
def vector(caminos):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por docs/identidad/fuente/dibujar.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
{caminos}
</vector>
'''
def grupo(x): return f'    <group\n        android:scaleX="{ESC:.5f}"\n        android:scaleY="{ESC:.5f}"\n        android:translateX="{MOV:.3f}"\n        android:translateY="{MOV:.3f}">\n{x}\n    </group>'
def camino(d, relleno): return f'        <path android:fillType="evenOdd" android:pathData="{d}">\n            {relleno}\n        </path>'
def blanco(d): return f'        <path android:fillType="evenOdd" android:fillColor="#FFFFFFFF" android:pathData="{d}" />'

if __name__ == "__main__":
    res, vis = sys.argv[1:3]; os.makedirs(res + "/drawable", exist_ok=True); os.makedirs(res + "/mipmap-anydpi-v26", exist_ok=True); os.makedirs(vis, exist_ok=True)
    def graba(r, t): open(r, "w").write(t)
    graba(f"{res}/drawable/ic_app_fondo.xml", vector(f'    <path android:pathData="M0,0h108v108h-108z">\n        {grad("", AZUL, 18, 18, 90, 90)}\n    </path>'))
    for n, f in ICONOS.items():
        luz, sombra, l = (texto(x) for x in f())
        graba(f"{res}/drawable/ic_app_{n}.xml", vector(grupo("\n".join([camino(luz, grad("", LUZ, 250, 250, 760, 780)), camino(sombra, grad("", SOMBRA, 250, 300, 760, 760)), camino(l, grad("", LINEA, 270, 780, 790, 250))]))))
        graba(f"{res}/drawable/ic_app_{n}_mono.xml", vector(grupo(blanco(luz) + "\n" + blanco(l))))
        graba(f"{res}/mipmap-anydpi-v26/ic_kilotrazo_{n}.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_app_fondo" />
    <foreground android:drawable="@drawable/ic_app_{n}" />
    <monochrome android:drawable="@drawable/ic_app_{n}_mono" />
</adaptive-icon>
''')
        g = lambda i, c, a, b, x, y: f'<linearGradient id="{i}" gradientUnits="userSpaceOnUse" x1="{a}" y1="{b}" x2="{x}" y2="{y}"><stop offset="0" stop-color="{c[0]}"/><stop offset="1" stop-color="{c[1]}"/></linearGradient>'
        defs = "<defs>" + g("f", AZUL, 18, 18, 90, 90) + g("b", LUZ, 250, 250, 760, 780) + g("s", SOMBRA, 250, 300, 760, 760) + g("l", LINEA, 270, 780, 790, 250) + "</defs>"
        t = f'<g transform="translate({MOV:.3f} {MOV:.3f}) scale({ESC:.5f})" fill-rule="evenodd">'
        cab = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="{}">' + defs
        graba(f"{vis}/{n}.svg", cab.format("18 18 72 72") + f'<path d="M0,0h108v108h-108z" fill="url(#f)"/>{t}<path d="{luz}" fill="url(#b)"/><path d="{sombra}" fill="url(#s)"/><path d="{l}" fill="url(#l)"/></g></svg>')
        graba(f"{vis}/{n}_mono.svg", cab.format("18 18 72 72") + f'<path d="M0,0h108v108h-108z" fill="#DDE1F9"/>{t}<path d="{luz}{l}" fill="#2B3166" fill-rule="nonzero"/></g></svg>')
        print(n, len(luz) + len(sombra) + len(l), "caracteres")
