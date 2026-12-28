"""Finishes a backdrop made in PixelLab: it melts into the screen above and below, like the ones backgrounds.py draws.

    python3 tools/finish_backdrop.py cook|home IN.png app/src/main/res/drawable-nodpi/OUT.png
"""
import sys
import numpy as np
from PIL import Image

DOOR = np.array([18, 41, 31.])      # the green of the screen
NIGHT = np.array([18, 32, 42.])
BAYER = np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]]) / 16 + 1/32

def stepped(k, bay):
    """The same shade in eight dithered steps, so it stays pixel art."""
    return (np.floor(k.clip(0, 1)*8 + bay)/8)[..., None]

kind, source, target = sys.argv[1:]
p = np.array(Image.open(source).convert('RGB')).astype(float)
h, w = p.shape[:2]
y, x = np.mgrid[:h, :w].astype(float)
bay = np.tile(BAYER, (h//4+1, w//4+1))[:h, :w]
if kind == 'cook':
    k = stepped(.6*np.clip((70-y)/40, 0, 1), bay); p = p*(1-k) + NIGHT*k                                        # quiet behind the title and the tabs
    k = stepped(.65*np.clip((112-x)/50, 0, 1)*np.clip((y-50)/16, 0, 1), bay); p = p*(1-k) + NIGHT*k           # and behind the fires
p[bay > (y+1)/12] = DOOR
p[(y-(h-26))/24 > bay] = DOOR
Image.fromarray(p.clip(0, 255).astype('uint8')).save(target)
