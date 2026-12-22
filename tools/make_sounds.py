"""Synthesises every click set, so there is no third-party audio in the app."""
import glob, math, os, random, struct, wave
R = 44100
def render(ms, peak, hits):
    """hits: (start s, gain, [(Hz, level, decay s)], noise level, noise decay s, pitch glide)"""
    buf = [0.0] * int(R * ms / 1000)
    for at, gain, partials, noise, tau, glide in hits:
        rnd = random.Random(3)
        for i in range(int(at * R), len(buf)):
            t = i / R - at
            if t < 0: continue
            v = sum(a * math.sin(2 * math.pi * f * t * (1 + glide * t)) * math.exp(-t / d) for f, a, d in partials)
            v += noise * rnd.uniform(-1, 1) * math.exp(-t / tau)
            buf[i] += gain * v * min(1, t / 0.0002)
    m = max(map(abs, buf)); n = len(buf)
    return [b / m * peak * min(1, (n - i) / 200) for i, b in enumerate(buf)]
SETS = {
 'gear_tick': (40, .7, [(0, .45, [(3100,.6,.0025),(5200,.4,.0016)], .5, .0008, 0), (.006, 1, [(1750,.8,.005),(2900,.6,.004),(4700,.3,.002)], .6, .001, 0)]),
 'gear_lock': (110, .85, [(0, .6, [(2400,.6,.004),(3900,.4,.002)], .6, .0012, 0), (.014, 1, [(420,.9,.018),(980,.7,.012),(2100,.4,.006)], .5, .002, 0)]),
 'clock_tick': (30, .6, [(0, 1, [(2600,.7,.003),(4100,.5,.002),(6300,.3,.001)], .3, .0006, 0)]),
 'clock_lock': (60, .75, [(0, 1, [(1900,.8,.006),(3300,.4,.003)], .3, .0008, 0), (.022, .7, [(2600,.7,.004)], .3, .0006, 0)]),
 'wood_tick': (50, .75, [(0, 1, [(820,.9,.008),(1540,.5,.005),(2480,.2,.003)], .25, .001, 0)]),
 'wood_lock': (120, .85, [(0, 1, [(410,1,.02),(790,.6,.012),(1500,.25,.006)], .3, .0015, 0)]),
 'drop_tick': (60, .65, [(0, 1, [(700,1,.012)], .02, .001, 14)]),
 'drop_lock': (130, .75, [(0, 1, [(480,1,.028)], .02, .001, 9)]),
 'safe_tick': (45, .75, [(0, 1, [(1150,.8,.006),(1900,.5,.004)], .7, .0018, 0)]),
 'safe_lock': (220, .9, [(0, .7, [(1200,.6,.006)], .8, .002, 0), (.035, 1, [(160,1,.05),(330,.7,.035),(870,.35,.014)], .6, .004, 0)]),
 'type_tick': (45, .75, [(0, 1, [(1400,.4,.003),(3600,.4,.002)], 1, .0022, 0), (.012, .4, [(900,.6,.004)], .4, .0015, 0)]),
 'type_lock': (420, .7, [(0, .5, [(1400,.4,.003)], 1, .002, 0), (.02, 1, [(2093,.8,.12),(4186,.35,.07),(6279,.15,.04)], 0, .001, 0)]),
}
for f in glob.glob('res/raw/*.wav'): os.remove(f)
for name, spec in SETS.items():
    with wave.open(f'res/raw/{name}.wav', 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(R)
        w.writeframes(b''.join(struct.pack('<h', int(x * 32767)) for x in render(*spec)))
