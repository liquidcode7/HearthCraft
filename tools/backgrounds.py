"""Draws the pictures behind the Cook and Garden tabs, as pixel art.

Run it from anywhere with: python3 tools/backgrounds.py (needs numpy and pillow)
The app stretches them to the width of the phone. If W changes, change PICTURE_WIDTH in Backdrop.kt too.
"""
import os
import numpy as np
from PIL import Image
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
IN_APP = 'app/src/main/res/drawable-nodpi'
FOR_LATER = 'design/pictures'      # its zone isn't in the game yet
W = 206
B = np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]]) / 16 + 1/32
def c(h): return np.array([int(h[i:i+2], 16) for i in (0, 2, 4)], float)
DOOR = c('12291F')

class Art:
    def __init__(s, h):
        s.rng = np.random.default_rng(7)    # the same picture every time
        s.h = h; s.p = np.zeros((h, W, 3)); s.y, s.x = np.mgrid[0:h, 0:W]
        s.bay = np.tile(B, (h//4+1, W//4+1))[:h, :W]
    def fill(s, m, col): s.p[m] = c(col)
    def ramp(s, m, t, cols):
        """Dithered steps through a list of colors as t goes 0 to 1."""
        i = np.clip(np.floor(np.clip(t, 0, 1) * (len(cols)-1) + s.bay), 0, len(cols)-1).astype(int)
        s.p[m] = np.array([c(k) for k in cols])[i][m]
    def disc(s, x, y, r, ry=None): return ((s.x-x)/r)**2 + ((s.y-y)/(ry or r))**2 <= 1
    def box(s, x0, y0, x1, y1): return (s.x >= x0) & (s.x < x1) & (s.y >= y0) & (s.y < y1)
    def under(s, f): return s.y >= np.round(f(s.x.astype(float)))
    def speck(s, m, n, cols, sz=(1, 1)):
        ys, xs = np.nonzero(m)
        for k in s.rng.integers(0, len(ys), n):
            s.p[ys[k]:ys[k]+sz[1], xs[k]:xs[k]+sz[0]] = c(cols[s.rng.integers(len(cols))])
    def glow(s, x, y, r, col, a):
        """Light in three hard steps, the way pixel art does it."""
        d = np.hypot(s.x-x, s.y-y) / r + (s.bay-.5)*.22
        k = (np.where(d < .35, 1, np.where(d < .65, .55, np.where(d < 1, .25, 0))) * a)[..., None]
        s.p = s.p*(1-k) + c(col)*k
    def fade(s, y0, y1, to=DOOR):
        m = (s.y-y0)/(y1-y0) > s.bay; s.p[m] = to
    def save(s, folder, name):
        s.p[s.bay > (s.y+1)/12] = DOOR      # the screen above it is plain green
        os.makedirs(f'{ROOT}/{folder}', exist_ok=True)
        Image.fromarray(s.p.clip(0, 255).astype('uint8')).save(f'{ROOT}/{folder}/{name}.png')

DUSK = ['0E1A24','14232F','1F2C40','35344F','573F58','84495A','B5604F','DB8648','EFB45E']
COLD = ['10171B','161F24','1E2A30','2A383E','3B4A4E','515F60','6D7873','8C9284']

def sky(a, m, y1, cols, stars=45):
    a.ramp(m, a.y/y1, cols)
    a.speck(m & (a.y < 27), stars//2,     # none behind the tabs, where they look like full stops
            ['5F7180','8FA0A6','DDE5DA'])

def flame(a, x, y, s=1):
    for w, h, col in ((6,13,'B5452B'), (4.4,10,'E8944A'), (2.6,6,'F7DA7A')):
        m = (np.abs(a.x-x-np.round(np.sin(a.y*.7))) <= w*s*np.sqrt(np.clip((a.y-(y-h*s))/(h*s), 0, 1))) & (a.y <= y) & (a.y > y-h*s)
        a.fill(m, col)

def bree_far(a, y, m=True):
    """The hills west of Bree, with a few lit windows."""
    a.fill(m & a.under(lambda x: y-9+5*np.sin(x/31+1)+2*np.sin(x/11)), '4C3B52')
    f = lambda x: y+3+4*np.sin(x/23+3)+1.5*np.sin(x/7)
    a.fill(m & a.under(f), '2C3341')
    for x in range(2, W, 5):
        t = f(x); r = 2+(x*7 % 5)*.6
        a.fill(m & a.disc(x, t, r, r*1.3), '232C36')
    a.speck(m & a.box(10, y+7, W, y+12), 9, ['F2B24E','FBDD86'], (1, 2))

def weathertop(a, x, y, w, h, m=True):
    """The lone hill with its broken crown."""
    top = y-h
    body = m & (a.y >= top + (np.abs(a.x-x)/w)**.8*h + 1.2*np.sin(a.x/3.1)) & (a.y <= y+30) & (np.abs(a.x-x) > -1)
    a.ramp(body & (a.y >= top), .85-(a.x-x+w*.4)/(1.5*w), ['222C2F','2B373A','374447','46534F'])
    for dx, hh, ww in ((-13,7,4),(-7,11,3),(-1,5,5),(6,9,3),(11,6,4)):
        g = top + (abs(dx)/w)**.8*h
        a.fill(m & a.box(x+dx, g-hh, x+dx+ww, g+3), '303B3E'); a.fill(m & a.box(x+dx, g-hh, x+dx+1, g+3), '58645F')

def moor(a, y, m=True):
    a.ramp(m & a.under(lambda x: y+3*np.sin(x/27)+1.5*np.sin(x/8)), .9-(a.y-y)/60, ['151F1C','1C2823','27332A','353F31','444A37'])

def limb(a, pts, col):
    """A tapering stroke through (x, y, thickness) points."""
    for (x0, y0, r0), (x1, y1, r1) in zip(pts, pts[1:]):
        t = np.clip(((a.x-x0)*(x1-x0)+(a.y-y0)*(y1-y0))/max((x1-x0)**2+(y1-y0)**2, 1e-6), 0, 1)
        a.fill(np.hypot(a.x-x0-t*(x1-x0), a.y-y0-t*(y1-y0)) <= r0+t*(r1-r0), col)

def pony(a, x, y):
    """A fat white pony, reared up and facing left. About 24 by 25."""
    P = lambda *pts: [(x+q, y+r, t) for q, r, t in pts]
    far, coat, shade, mane = 'A9AE9F', 'F4F2E6', 'CFD1C2', 'B9A77C'
    limb(a, P((19,13,1.2),(22.5,13.5,1.5),(23,18,1.3),(21.5,21,.6)), mane)
    limb(a, P((10,11,1.1),(6,11.5,.8),(4.5,15,.7)), far)
    limb(a, P((15,17,1.6),(12.5,20,.9),(13,24,.8)), far)
    limb(a, P((11,9.5,3.4),(14,12.5,4.1),(16.5,15.5,3.9)), coat)
    limb(a, P((13,16,1.2),(16,18.5,1.2)), shade)
    limb(a, P((11.5,8.5,2.6),(9,4,1.6)), coat)
    limb(a, P((9,3.4,1.6),(4.8,6.2,1.05)), coat)
    limb(a, P((9.6,8.8,1.1),(5,7.8+1,.8),(2.4,11.5,.7)), coat)
    limb(a, P((17.5,17,2.2),(19,20.5,1),(17.5,24,.9)), coat)
    limb(a, P((9.8,1.2,.6),(11.6,3.6,1),(13.6,7,.9)), mane)
    a.fill(a.box(x+9, y, x+10, y+2), coat)
    for q, r in ((7,4),(2,12),(4,16),(12,25),(13,25),(17,25),(18,25)): a.fill(a.box(x+q, y+r, x+q+1, y+r+1), '2B2118')

def shade_left(a):
    """Quiet the sky where the fire labels sit."""
    k = (np.clip((112-a.x)/60, 0, 1) * np.clip((a.y-50)/16, 0, 1) * .5)[..., None]
    k = np.floor(k*8 + a.bay[..., None])/8
    a.p = a.p*(1-k) + c('12202A')*k

def pane(a, x, y, w=7, h=8, lit=True):
    a.fill(a.box(x-1, y-1, x+w+1, y+h+1), '2B1D12')
    if lit: a.ramp(a.box(x, y, x+w, y+h), 1-(a.y-y)/h*.6, ['E08B38','F2B24E','FBDD86'])
    else: a.fill(a.box(x, y, x+w, y+h), '26333D')
    a.fill(a.box(x+w//2, y, x+w//2+1, y+h) | a.box(x, y+h//2, x+w, y+h//2+1), '4A331C')

def smoke(a, x, y):
    for i in range(22):
        a.fill(a.disc(x+3*np.sin(i/4.5)+i*.3, y-i*1.4, 1.2+i*.08) & (a.bay > .3+i*.028), '6E6470')

def bree_hill(a):
    h = a.under(lambda x: 112-34*np.exp(-((x-96)/46)**2)+np.sin(x/5))
    a.ramp(h, .8-(a.y-78)/70, ['1A2A2C','22363A','2B4240'])
    for x, y in ((72,99),(80,94),(90,90),(99,96),(86,102),(108,92),(66,106)): a.fill(a.box(x-1, y-1, x+3, y+3), '3A3428'); a.fill(a.box(x, y, x+2, y+2), 'F2B24E')

def ground(a, y=126):
    g = a.y >= y; a.ramp(g, .8-(a.y-y)/45, ['14281F','1D3426','2A472E','365A35']); return g

def tufts(a, m, n, cols):
    ys, xs = np.nonzero(m)
    for k in a.rng.integers(0, len(ys), n):
        col = c(cols[a.rng.integers(len(cols))]); y, x = ys[k], xs[k]
        a.p[max(0, y-1):y+1, x] = col
        if x+1 < W: a.p[y, x+1] = col

def top_pony():
    a = Art(172); sky(a, a.y >= 0, 116, DUSK); bree_far(a, 104); bree_hill(a); g = ground(a)
    tufts(a, g & (a.x < 100), 90, ['3A6A3C','2A5232','4F7D43'])
    a.ramp(a.y > 129+np.abs(a.x-206)*.03, .85-(a.y-129)/42, ['1C2D22','3F382A','5C4F3A','75654A'])
    a.speck(a.box(60, 131, W, 146), 70, ['3F382A','877657'], (2, 1))
    x0, top, base = 126, 68, 130
    a.fill(a.box(134, 44, 141, 60), '4A4037'); a.fill(a.box(133, 43, 142, 46), '655A49'); smoke(a, 137, 40)
    # stone below, plaster and beams above
    a.ramp(a.box(x0, top, W, base), .75-(a.y-top)/120, ['7E6A4C','96805C','AE976E'])
    a.ramp(a.box(x0, 108, W, base), .7-(a.y-108)/50, ['4A4339','5E5548','736957'])
    for yy in range(111, base, 5): a.fill(a.box(x0, yy, W, yy+1), '443D34')
    for yy in (68, 87, 106): a.fill(a.box(x0-1, yy, W, yy+2), '3B2716')
    for xx in (126, 142, 158, 174, 190, 205): a.fill(a.box(xx, top, xx+2, 108), '3B2716')
    for xx, yy, d in ((128,70,1),(176,89,-1),(192,70,1)):
        t = (a.x-xx) if d > 0 else (xx+13-a.x)
        a.fill(a.box(xx, yy, xx+14, yy+17) & (np.abs(t*1.2-(a.y-yy)) < 1.1), '3B2716')
    # roof, with two gables
    roof = (a.y >= 54) & (a.y < 69) & (a.x > x0-5+(68-a.y)*.75)
    a.ramp(roof, .85-(a.y-54)/20, ['3A2A2A','4F3833','66483C','7D5A47'])
    a.fill(roof & ((a.y-54) % 4 == 0), '33242A'); a.fill(roof & ((a.y-54) % 4 != 0) & ((a.x+(a.y//4)*3) % 7 == 0), '3E2C2B')
    for gx in (166, 196):
        m = (np.abs(a.x-gx) < (a.y-50)*.75) & (a.y >= 50) & (a.y < 69); a.fill(m, '3A2A2A')
        a.fill((np.abs(a.x-gx) < (a.y-54)*.75) & (a.y >= 54) & (a.y < 69), 'A08A64'); pane(a, gx-2, 60, 5, 6)
    for i, xx in enumerate((132, 148, 164, 180, 196)):
        pane(a, xx, 74, lit=i in (1, 3, 4)); pane(a, xx, 93, lit=i != 3)
    # the arch to the courtyard, and the door up its steps
    ar = a.disc(178, 116, 13) | a.box(165, 116, 192, base); a.fill(ar, '8A7D66')
    ar = a.disc(178, 116, 10.5) | a.box(168, 116, 189, base); a.ramp(ar, (a.y-104)/30, ['15120F','241C15','4A3520'])
    a.fill(a.disc(146, 116, 7) | a.box(139, 116, 154, 127), '8A7D66'); a.fill(a.disc(146, 116, 5) | a.box(141, 116, 152, 127), '2F6B47')
    a.fill((a.disc(146, 116, 5) | a.box(141, 116, 152, 127)) & (a.x % 3 == 0), '204B33'); a.fill(a.box(149, 119, 151, 121), 'E2B14C')
    a.fill(a.box(137, 127, 156, 129), '8A7D66'); a.fill(a.box(135, 129, 158, 131), '6B604E')
    a.fill(a.box(177, 98, 180, 102), 'FBDD86')
    # the sign
    a.fill(a.box(107, 68, 110, 133), '3B2716'); a.fill(a.box(91, 69, 126, 71), '4F351E')
    for xx in (95, 121): a.fill(a.box(xx, 71, xx+1, 74), '17130F')
    a.fill(a.box(92, 74, 125, 106), '17130F'); a.fill(a.box(93, 75, 124, 105), '9A7A42'); a.fill(a.box(94, 76, 123, 104), '1F4733')
    pony(a, 96, 77)
    for gx, gy, r, k in ((179,104,24,.4),(146,116,18,.3),(199,97,16,.25),(151,97,16,.25)): a.glow(gx, gy, r, 'F2A94A', k)
    shade_left(a); a.fade(138, 170); a.save(IN_APP, 'bree_inn')

def top_garden():
    """A hobbit's kitchen garden. Rows of green things, not numbered beds."""
    a = Art(174); sky(a, a.y >= 0, 122, DUSK); bree_far(a, 108);
    h = a.under(lambda x: 114-30*np.exp(-((x-60)/44)**2)+np.sin(x/5)); a.ramp(h, .8-(a.y-82)/70, ['1A2A2C','22363A','2B4240'])
    for x, y in ((38,103),(46,97),(55,93),(64,95),(72,100),(52,103)): a.fill(a.box(x-1,y-1,x+3,y+3), '3A3428'); a.fill(a.box(x,y,x+2,y+2), 'F2B24E')
    ground(a, 118)
    # apple tree
    limb(a, [(184,122,3.5),(182,104,2.4),(176,92,1.4)], '4A3524'); limb(a, [(182,106,1.8),(192,94,1.2)], '4A3524')
    for x, y, r in ((166,92,11),(180,82,14),(196,88,13),(186,96,12)): a.ramp(a.disc(x, y, r, r*.85), .75-((a.x-x)+(a.y-y)*1.5)/(3.4*r)-.1, ['1C3A28','29512F','3A6A3C','558245'])
    for x, y in ((162,94),(172,84),(180,92),(186,78),(194,88),(176,98),(200,95),(190,100),(168,100)): a.fill(a.disc(x, y, 1.6), 'B8433A'); a.fill(a.box(x-1, y-1, x, y), 'E88A6A')
    # wattle fence with sunflowers behind it
    for x, y in ((92,92),(102,87),(112,94),(122,89),(132,95)):
        a.fill(a.box(x, y, x+1, 116), '3A6A3C'); a.fill(a.box(x+1, y+9, x+4, y+11), '4F7D43'); a.fill(a.box(x-3, y+13, x, y+15), '4F7D43')
        a.fill(a.disc(x, y, 4.3), 'D99A2B'); a.fill(a.disc(x, y, 3.2), 'F2C24E'); a.fill(a.disc(x, y, 1.8), '4A2F18')
    f = a.box(0, 107, W, 121); a.ramp(f, .8-(a.y-107)/22, ['4A3826','644C2F','7A5F3C'])
    a.fill(f & ((a.y+((a.x//8) % 2)*2) % 4 == 0), '35271A')
    for xx in range(3, W, 16): a.fill(a.box(xx, 104, xx+2, 122), '85693F')
    # turned earth, then rows of plants getting bigger toward you
    soil = (a.y >= 121) & (np.abs(a.x-103) < 200); a.ramp(soil, .8-(a.y-121)/70, ['1E1912','2F2417','45331F','5A4328'])
    for y in (124, 133, 144): a.ramp(a.box(0, y+2, W, y+5), a.x*0+.4, ['1E1912','2A2015'])
    def cabbage(x, y, r):
        a.fill(a.disc(x, y+1, r+1.2, r*.8), '27502F'); a.fill(a.disc(x, y, r, r*.8), '4F8048'); a.fill(a.disc(x-r*.2, y-r*.2, r*.62, r*.5), '7FA862'); a.fill(a.disc(x-r*.2, y-r*.3, r*.28, r*.22), 'B5CB88')
    def tater(x, y, r):
        for q, t in ((-r*.7,0),(r*.7,0),(0,-r*.7),(0,r*.1)): a.fill(a.disc(x+q, y+t, r*.65, r*.55), '2F6038'); a.fill(a.disc(x+q-.6, y+t-.8, r*.4, r*.3), '4F8048')
        a.fill(a.box(x-1, int(y-r), x+1, int(y-r)+2), 'E9E4F2')
    def leek(x, y, r):
        for q in (-1, 0, 1): limb(a, [(x, y+r*.4, .6),(x+q*r*.7, y-r*1.3+abs(q)*r*.4, .5)], ['5E8F62','7FB07A','4C7B55'][q+1])
        a.fill(a.box(x, int(y), x+1, int(y+r*.6)), 'E6EAD2')
    for y, r, gap, off, kind in ((124,2.6,9,2,tater),(133,3.4,9,5,leek),(144,4.6,15,4,cabbage)):
        for x in range(off, W, gap): kind(x, y, r)
    # bean poles on the left, a spade and a can on the right
    for x in (14, 34):
        for q in (-9, 0, 9): limb(a, [(x+q, 132, .7),(x+q*.1, 90, .6)], '6B5136')
        for k in range(34):
            q = (k*7 % 17-8)*(.25+.75*(k/34)); yy = 95+k; a.fill(a.disc(x+q, yy, 1.9, 1.5), ['2F6038','3F7443','4F8048'][k % 3])
            if k % 6 == 2: a.fill(a.box(int(x+q), yy, int(x+q)+2, yy+2), 'D2574A')
    limb(a, [(150,104,.8),(150,130,.8)], '8C6A42'); a.fill(a.box(147,103,154,105), '8C6A42'); a.ramp(a.box(147,128,154,137), .8-(a.x-147)/12, ['4E585A','7C888A','A5B0AE'])
    a.ramp(a.box(172,126,185,138), .85-(a.x-172)/18, ['3B5560','557583','7A9AA5']); a.fill(a.box(172,126,185,127), 'A5BCC2')
    limb(a, [(172,135,.9),(163,125,.8)], '557583'); a.fill(a.box(160,123,165,126), '7A9AA5'); limb(a, [(185,128,.7),(190,130,.7),(189,135,.7),(185,136,.7)], '7A9AA5')
    a.glow(120, 104, 60, 'E8944A', .12); a.fade(146, 172); a.save(IN_APP, 'bree_garden')

def top_lone():
    a = Art(172); sky(a, a.y >= 0, 118, COLD, 26)
    for y, x0, L in ((62,20,80),(70,110,70),(78,0,60),(58,150,56)): a.fill(a.box(x0, y, x0+L, y+2) & (a.bay > .4), '5B6867')
    weathertop(a, 142, 112, 62, 44); moor(a, 108)
    g = a.under(lambda x: 121+2*np.sin(x/19)); a.ramp(g, .8-(a.y-121)/45, ['141F1B','1C2823','2A3327','3A3D2C'])
    tufts(a, g & (a.y < 145), 150, ['5A5638','3E4530','6B6442'])
    # a small tent and the cooking fire
    t = (np.abs(a.x-180) < (a.y-94)*.72) & (a.y > 94) & (a.y < 127)
    a.ramp(t, .8-(a.x-160)/45, ['4B4432','6A6046','8C7F5C']); a.fill(t & (np.abs(a.x-176) < (a.y-101)*.27), '1C1812')
    for sx in (-1, 1): a.fill((np.abs(a.x-(136+sx*(a.y-104)*.42)) < .8) & (a.y > 104) & (a.y < 132), '4A3826')
    a.fill(a.box(136,104,137,112), '17191A'); a.fill(a.disc(136, 115, 6, 4.5), '1B1E20'); a.fill(a.box(130,112,143,113), '3C4142')
    flame(a, 136, 131, .85)
    for dx in (-9,-5,0,5,9): a.fill(a.disc(136+dx, 132, 2.4, 1.6), '4C5250')
    a.glow(136, 126, 36, 'EE8E40', .42); shade_left(a); a.fade(138, 170); a.save(FOR_LATER, 'lone_lands_camp')

for draw in (top_pony, top_garden, top_lone): draw()
