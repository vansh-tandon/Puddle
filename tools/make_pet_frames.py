"""Draws Puddle, the water-blob pet, and writes everything that is made from the drawing.

The pet is described once, as a pose: how wide, how tall, how far off the ground, and so
on. Every animation is a list of poses. From those this script writes:

  - the frames, as Android vector images        app/src/main/res/drawable/pet_*.xml
  - the five reaction layouts                   app/src/main/res/layout/pet_reaction_*.xml
  - a page that plays every animation           tools/art-preview.html

The idle and sleeping layouts are written by hand and are not touched. Frame speeds are
read from pet_config.json, never repeated here.

Usage: python3 tools/make_pet_frames.py
"""
from __future__ import annotations

import json
import math
import pathlib
import re
import urllib.parse
from dataclasses import dataclass, replace

ROOT = pathlib.Path(__file__).resolve().parent.parent
DRAWABLE = ROOT / "app/src/main/res/drawable"
LAYOUT = ROOT / "app/src/main/res/layout"
PREVIEW = ROOT / "tools/art-preview.html"
FRAME_MILLIS = json.loads((ROOT / "app/src/main/assets/pet_config.json").read_text())["android"]["frameMillis"]

# ---- The canvas -------------------------------------------------------------------------

SIZE = 96      # every frame is drawn on a 96 x 96 canvas
CENTRE = 48    # the x the pet stands on
GROUND = 84    # the y of the ground under the pet
HEIGHT = 52    # how tall the pet is at rest

# How many times a reaction's resting pose is repeated after it.
PADDING_FRAMES = 8

# ---- Colours ----------------------------------------------------------------------------

BODY_TOP, BODY_MIDDLE, BODY_BOTTOM = "#BDF3F8", "#5CCBE0", "#2C97C7"
OUTLINE = "#17658F"    # keeps the pet's edge visible on a pale wallpaper
INK = "#0F2A3A"        # eyes and mouth
WHITE = "#FFFFFF"
BLUSH = "#FF8FA6"
MOUTH_INSIDE = "#8A2F45"
WATER = "#3AA7CF"      # the puddle, ripples and droplets
SHADOW = "#0F3A55"
SPARKLE = "#FFD95A"


# ---- A pose: everything that can differ between two frames ------------------------------

@dataclass(frozen=True)
class Pose:
    wide: float = 1.0       # 1.0 is the resting width
    tall: float = 1.0       # 1.0 is the resting height
    lift: float = 0.0       # how far the pet is off the ground
    lean: float = 0.0       # sideways lean; the base stays where it is
    turn: float = 0.0       # degrees turned on the spot; the face slides round the body
    eyes: str = "open"      # open, wide, closed, asleep, happy, grumpy
    mouth: str = "smile"    # smile, open, o, flat, frown, none
    bubble: float = 0.0     # size of the sleep bubble; 0 is none
    popped: bool = False    # the sleep bubble has just burst
    ripple: float = 0.0     # how far a ring has spread across the puddle, 0 to 1
    splash: float = 0.0     # how far droplets have flown from a landing, 0 to 1
    sparkle: float = 0.0    # how far through its twinkle a sparkle is, 0 to 1


@dataclass
class Shape:
    """One filled or outlined path, in a form both Android and a web page can be given."""
    path: str
    fill: str | None = None
    fill_alpha: float = 1.0
    stroke: str | None = None
    stroke_width: float = 0.0
    stroke_alpha: float = 1.0
    gradient: tuple[float, float] | None = None   # top and bottom y of the body's shading


# ---- Geometry ---------------------------------------------------------------------------

def on_canvas(x, y):
    """For shapes that are already measured on the canvas: the puddle, droplets, sparkles."""
    return x, y


def on_body(pose):
    """Returns a function that moves a point on the pet's body to the canvas.

    Body points are measured from the middle of the pet's base, with y going up. Drawing
    the face this way makes it squash, lean and jump with the body for free.
    """
    def to_canvas(x, y):
        return CENTRE + pose.wide * x + pose.lean * y, GROUND - pose.lift - pose.tall * y
    return to_canvas


def path(to_canvas, *commands):
    """Path text from commands such as ("C", point, point, point)."""
    parts = []
    for letter, *points in commands:
        numbers = " ".join("%.2f,%.2f" % to_canvas(*point) for point in points)
        parts.append(f"{letter} {numbers}".strip())
    return " ".join(parts)


def ellipse(to_canvas, cx, cy, rx, ry, tilt=0.0):
    """An ellipse made of four curves, so it can be squashed and leaned like any path."""
    k = 0.5523  # how far a curve's handles reach to look like a quarter circle
    ring = [(1, 0), (1, k), (k, 1), (0, 1), (-k, 1), (-1, k), (-1, 0),
            (-1, -k), (-k, -1), (0, -1), (k, -1), (1, -k), (1, 0)]
    cos, sin = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    p = [(cx + rx * u * cos - ry * v * sin, cy + rx * u * sin + ry * v * cos) for u, v in ring]
    return path(to_canvas, ("M", p[0]), ("C", *p[1:4]), ("C", *p[4:7]), ("C", *p[7:10]), ("C", *p[10:13]), ("Z",))


def line(colour, d, width=1.8, alpha=1.0):
    return Shape(d, stroke=colour, stroke_width=width, stroke_alpha=alpha)


FACE_RADIUS = 26  # the face is drawn as if on a ball this wide, so that it can turn


def turned(x, turn):
    """Where a face part at `x` sits once the pet has turned, and how narrow it looks.

    Returns None when the part has gone round the back.
    """
    at_rest = math.asin(x / FACE_RADIUS)
    angle = at_rest + math.radians(turn)
    if math.cos(angle) < 0.2:
        return None
    return FACE_RADIUS * math.sin(angle), math.cos(angle) / math.cos(at_rest)


# ---- Drawing the pet --------------------------------------------------------------------

def draw(pose):
    """Every shape of one frame, back to front."""
    body = on_body(pose)
    return ground(pose) + body_shapes(body) + shine(body) + face(pose, body) + extras(pose, body)


def ground(pose):
    """The puddle the pet sits in, the pet's shadow on it, and a ripple after a landing."""
    nearness = 1 - pose.lift / 60   # the shadow shrinks as the pet rises
    shapes = [
        Shape(ellipse(on_canvas, CENTRE, GROUND + 2, 35, 5), fill=WATER, fill_alpha=0.38),
        Shape(ellipse(on_canvas, CENTRE, GROUND + 2, 27 * pose.wide * nearness, 3.4 * nearness),
              fill=SHADOW, fill_alpha=0.30),
    ]
    if pose.ripple:
        ring = ellipse(on_canvas, CENTRE, GROUND + 2, 35 + 9 * pose.ripple, 5 + 1.6 * pose.ripple)
        shapes.append(line(WATER, ring, width=1.4, alpha=0.8 * (1 - pose.ripple)))
    return shapes


def body_shapes(body):
    """The dome. It is flat underneath, where it sits in the puddle.

    The shading and the outline are two shapes on purpose. Android's launcher loses the
    outline of a shape that is also filled with a gradient (seen on Android 16).
    """
    dome = path(
        body,
        ("M", (-30, 10)),
        ("C", (-30, 38), (-18, HEIGHT), (0, HEIGHT)),
        ("C", (18, HEIGHT), (30, 38), (30, 10)),
        ("C", (30, 3), (24, 0), (14, 0)),
        ("L", (-14, 0)),
        ("C", (-24, 0), (-30, 3), (-30, 10)),
        ("Z",),
    )
    top, bottom = body(0, HEIGHT)[1], body(0, 0)[1]
    return [Shape(dome, gradient=(top, bottom)), line(OUTLINE, dome)]


def shine(body):
    """Two light patches on the upper left, which make the body read as wet."""
    return [
        Shape(ellipse(body, -13, 40, 7.5, 3.0, tilt=35), fill=WHITE, fill_alpha=0.75),
        Shape(ellipse(body, -22.5, 28.5, 1.8, 2.2), fill=WHITE, fill_alpha=0.65),
    ]


def face(pose, body):
    shapes = []
    for side in (-1, 1):
        cheek = turned(side * 18, pose.turn)
        if cheek and pose.eyes != "asleep":
            x, narrow = cheek
            shapes.append(Shape(ellipse(body, x, 16, 4.2 * narrow, 2.4), fill=BLUSH, fill_alpha=0.55))
        eye_place = turned(side * 10, pose.turn)
        if eye_place:
            shapes += eye(pose.eyes, side, body, *eye_place)
    mouth_place = turned(0, pose.turn)
    if mouth_place:
        shapes += mouth(pose.mouth, body, *mouth_place)
    return shapes


def eye(kind, side, body, x, narrow):
    y = 25
    if kind == "grumpy" and side == 1:
        kind = "asleep"   # only one eye bothers to open
    if kind in ("open", "wide"):
        rx, ry = (4.2, 5.6) if kind == "wide" else (3.5, 4.9)
        return [
            Shape(ellipse(body, x, y, rx * narrow, ry), fill=INK),
            Shape(ellipse(body, x + 1.2 * narrow, y + 1.9, 1.3 * narrow, 1.5), fill=WHITE),
        ]
    if kind == "closed":
        return [line(INK, path(body, ("M", (x - 3.6 * narrow, y)), ("L", (x + 3.6 * narrow, y))))]
    if kind == "asleep":   # a curve that dips in the middle
        return [line(INK, path(body, ("M", (x - 4 * narrow, y)), ("Q", (x, y - 4.5), (x + 4 * narrow, y))))]
    if kind == "happy":    # a curve that rises in the middle
        return [line(INK, path(body, ("M", (x - 4 * narrow, y - 1.5)), ("Q", (x, y + 6), (x + 4 * narrow, y - 1.5))), width=2.0)]
    if kind == "grumpy":   # a narrowed eye under a slanted brow
        return [
            Shape(ellipse(body, x, y - 1, 3.5, 2.6), fill=INK),
            line(INK, path(body, ("M", (x - 5, y + 5.2)), ("L", (x + 5, y + 2.2))), width=2.0),
        ]
    raise ValueError(f"unknown eyes: {kind}")


def mouth(kind, body, x, narrow):
    y = 16.5
    if kind == "none":
        return []
    if kind == "smile":
        return [line(INK, path(body, ("M", (x - 3 * narrow, y)), ("Q", (x, y - 3.4), (x + 3 * narrow, y))), width=1.6)]
    if kind == "open":
        d = path(body, ("M", (x - 4.2 * narrow, y + 0.5)), ("Q", (x, y - 9), (x + 4.2 * narrow, y + 0.5)), ("Z",))
        return [Shape(d, fill=MOUTH_INSIDE, stroke=INK, stroke_width=1.4)]
    if kind == "o":
        return [Shape(ellipse(body, x, y - 1.5, 2.2 * narrow, 2.6), fill=MOUTH_INSIDE, stroke=INK, stroke_width=1.2)]
    if kind == "flat":
        return [line(INK, path(body, ("M", (x - 3 * narrow, y - 1.5)), ("L", (x + 3 * narrow, y - 1.5))), width=1.6)]
    if kind == "frown":
        return [line(INK, path(body, ("M", (x - 3 * narrow, y - 3)), ("Q", (x, y), (x + 3 * narrow, y - 3))), width=1.6)]
    raise ValueError(f"unknown mouth: {kind}")


def extras(pose, body):
    """Things that are not part of the pet: its sleep bubble, droplets and sparkles."""
    shapes = []
    bubble_x, bubble_y = body(13, 9)   # below the right eye, where the bubble grows from
    if pose.bubble:
        r = pose.bubble
        cx, cy = bubble_x + r * 0.8, bubble_y - r * 0.5
        shapes += [
            Shape(ellipse(on_canvas, cx, cy, r, r), fill=WHITE, fill_alpha=0.45, stroke=WHITE, stroke_width=1.0),
            Shape(ellipse(on_canvas, cx - r * 0.35, cy - r * 0.35, r * 0.22, r * 0.22), fill=WHITE),
        ]
    if pose.popped:
        for degrees in (-60, -10, 40):
            dx, dy = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
            cx, cy = bubble_x + 5, bubble_y - 2
            burst = path(on_canvas, ("M", (cx + 3 * dx, cy + 3 * dy)), ("L", (cx + 6 * dx, cy + 6 * dy)))
            shapes.append(line(WHITE, burst, width=1.4))
    if pose.splash:
        p = pose.splash   # droplets fly out and up, then fall. They start clear of a squashed body.
        for side in (-1, 1):
            for reach, height, size in ((39 + 5 * p, 6 + 30 * p - 34 * p * p, 2.4), (37 + 9 * p, 14 + 34 * p - 38 * p * p, 1.7)):
                r = size * (1 - 0.4 * p)
                droplet = ellipse(on_canvas, CENTRE + side * reach, GROUND - height, r, r * 1.2)
                shapes.append(Shape(droplet, fill=BODY_MIDDLE, stroke=OUTLINE, stroke_width=0.9))
    if pose.sparkle:
        grown = math.sin(math.pi * pose.sparkle)   # grows, then shrinks away
        for cx, cy, size in ((15, 30, 5.5), (81, 22, 6.5), (71, 9, 4)):
            s = size * grown
            star = path(on_canvas, ("M", (cx, cy - s)), ("Q", (cx, cy), (cx + s, cy)), ("Q", (cx, cy), (cx, cy + s)),
                        ("Q", (cx, cy), (cx - s, cy)), ("Q", (cx, cy), (cx, cy - s)), ("Z",))
            shapes.append(Shape(star, fill=SPARKLE, stroke=WHITE, stroke_width=0.6))
    return shapes


# ---- The animations ---------------------------------------------------------------------

FRAMES: dict[str, Pose] = {}   # frame name -> pose, for every frame the app has


def frames(prefix, poses):
    """Names a list of poses pet_<prefix>_0, pet_<prefix>_1, ... and returns the names."""
    names = [f"pet_{prefix}_{i}" for i in range(len(poses))]
    FRAMES.update(zip(names, poses))
    return names


# Idle: slow breathing and a blink. pet_idle.xml decides the order they play in.
frames("idle", [Pose(), Pose(wide=1.02, tall=0.98), Pose(wide=1.04, tall=0.96), Pose(wide=0.98, tall=1.025)])
FRAMES["pet_idle_blink"] = Pose(eyes="closed")

# Sleeping: lower and wider. A bubble swells as the pet breathes out.
ASLEEP = Pose(wide=1.10, tall=0.84, eyes="asleep", mouth="none", bubble=2.2)
frames("sleep", [ASLEEP, replace(ASLEEP, wide=1.12, tall=0.81, bubble=3.8), replace(ASLEEP, wide=1.14, tall=0.78, bubble=5.4)])

# Reactions. Each one ends close to the resting pose it hands back to.
AIRBORNE = Pose(eyes="wide", mouth="open")
JOY = Pose(eyes="happy", mouth="open")
ANNOYED = replace(ASLEEP, eyes="grumpy", mouth="frown", bubble=0)

BOUNCE = frames("bounce", [
    Pose(wide=1.12, tall=0.84),                                        # crouch
    replace(AIRBORNE, wide=0.92, tall=1.12, lift=5),                   # spring up
    replace(AIRBORNE, wide=0.95, tall=1.06, lift=14),
    replace(AIRBORNE, lift=19),                                        # top of the jump
    replace(AIRBORNE, wide=0.96, tall=1.05, lift=12),
    replace(JOY, wide=1.16, tall=0.80, ripple=0.3, splash=0.35),       # land
    Pose(wide=0.97, tall=1.04, eyes="happy", ripple=0.7, splash=0.85),
    Pose(wide=1.03, tall=0.97),                                        # settle
])

WOBBLE = frames("wobble", [
    Pose(lean=-0.14, tall=0.98, eyes="wide", mouth="o"),
    Pose(lean=-0.24, tall=0.95, eyes="wide", mouth="o"),
    Pose(lean=-0.08, eyes="wide", mouth="o"),
    Pose(lean=0.14, tall=0.98, eyes="wide", mouth="o"),
    Pose(lean=0.22, tall=0.95),
    Pose(lean=0.08),
    Pose(lean=-0.05, tall=1.01),
    Pose(),
])

SPIN = frames("spin", [
    Pose(turn=45, wide=0.97, mouth="open"),
    Pose(turn=100, wide=0.94, mouth="open"),
    Pose(turn=150, wide=0.94),     # facing away
    Pose(turn=210, wide=0.94),     # facing away
    Pose(turn=260, wide=0.94, mouth="open"),
    Pose(turn=315, wide=0.97, mouth="open"),
    Pose(turn=350, mouth="open"),
    Pose(wide=1.03, tall=0.97),
])

TREAT = frames("treat", [
    replace(JOY, wide=1.12, tall=0.84),                                  # crouch
    replace(JOY, wide=0.93, tall=1.10, lift=6),
    replace(JOY, lift=13, sparkle=0.2),                                  # first, small hop
    replace(JOY, wide=1.12, tall=0.85, splash=0.4, sparkle=0.35),
    replace(JOY, wide=0.93, tall=1.10, lift=8, lean=-0.05, splash=0.9, sparkle=0.5),
    replace(JOY, lift=20, lean=-0.08, sparkle=0.65),                     # second, big hop
    replace(JOY, wide=0.97, tall=1.04, lift=13, lean=0.08, sparkle=0.8),
    replace(JOY, wide=1.16, tall=0.80, ripple=0.3, splash=0.35),         # land
    Pose(wide=0.97, tall=1.04, eyes="happy", ripple=0.7, splash=0.85),
    Pose(wide=1.02, tall=0.98),                                          # settle
])

GRUMPY = frames("grumpy", [
    replace(ANNOYED, mouth="flat", popped=True),             # the bubble bursts, one eye opens
    replace(ANNOYED, wide=1.06, tall=0.90),                  # lifts its head
    replace(ANNOYED, wide=1.06, tall=0.90, lean=-0.07),      # a small shake
    replace(ANNOYED, wide=1.06, tall=0.90, lean=0.07),
    replace(ANNOYED, wide=1.08, tall=0.87, mouth="flat"),
    replace(ASLEEP, bubble=0),                               # back to sleep
])

# name, frames, the resting frame it hands back to, what it shows
REACTIONS = [
    ("bounce", BOUNCE, "pet_idle_0", "Bounce: crouch, jump, land with a splash."),
    ("wobble", WOBBLE, "pet_idle_0", "Wobble: lean left, lean right, settle."),
    ("spin", SPIN, "pet_idle_0", "Spin: turn once on the spot."),
    ("treat", TREAT, "pet_idle_0", "Treat: a happy double hop, for the first tap of a pet day."),
    ("grumpy", GRUMPY, "pet_sleep_0", "Grumpy: one eye opens, a small shake, back to sleep."),
]


# ---- Writing Android vector images ------------------------------------------------------

def android_path(shape):
    attributes = [f'android:pathData="{shape.path}"']
    if shape.fill:
        attributes.append(f'android:fillColor="{shape.fill}"')
        if shape.fill_alpha < 1:
            attributes.append(f'android:fillAlpha="{shape.fill_alpha:.2f}"')
    if shape.stroke:
        attributes += [f'android:strokeColor="{shape.stroke}"', f'android:strokeWidth="{shape.stroke_width}"',
                       'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        if shape.stroke_alpha < 1:
            attributes.append(f'android:strokeAlpha="{shape.stroke_alpha:.2f}"')
    if not shape.gradient:
        return f"    <path {' '.join(attributes)} />"
    top, bottom = shape.gradient
    return f"""    <path {' '.join(attributes)}>
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="{CENTRE}" android:startY="{top:.2f}" android:endX="{CENTRE}" android:endY="{bottom:.2f}">
                <item android:offset="0" android:color="{BODY_TOP}" />
                <item android:offset="0.5" android:color="{BODY_MIDDLE}" />
                <item android:offset="1" android:color="{BODY_BOTTOM}" />
            </gradient>
        </aapt:attr>
    </path>"""


def android_vector(shapes):
    paths = "\n".join(android_path(shape) for shape in shapes)
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/make_pet_frames.py. Change the drawing there, not here. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="{SIZE}dp"
    android:height="{SIZE}dp"
    android:viewportWidth="{SIZE}"
    android:viewportHeight="{SIZE}">
{paths}
</vector>
"""


def write_frames():
    for name, pose in FRAMES.items():
        (DRAWABLE / f"{name}.xml").write_text(android_vector(draw(pose)))


# ---- Writing the reaction layouts -------------------------------------------------------

def write_reaction_layout(name, frame_names, resting_frame, comment):
    """A reaction's frames, followed by the resting pose held as padding."""
    def views(names):
        return "\n".join(f'        <ImageView style="@style/PetFrame" android:src="@drawable/{n}" />' for n in names)

    (LAYOUT / f"pet_reaction_{name}.xml").write_text(f"""<?xml version="1.0" encoding="utf-8"?>
<!--
    {comment} {len(frame_names)} frames, then {PADDING_FRAMES} padding frames.

    The app shows this layout, waits for the reaction to finish, and swaps back to the
    resting layout. The padding frames repeat the resting pose. The swap lands while
    they are showing, so it cannot be seen. If the swap is ever lost, the pet stands
    still between repeats of the reaction; it never looks frozen mid-move.

    flipInterval is the starting speed and must match pet_config.json. A unit test checks.
    Generated by tools/make_pet_frames.py.
-->
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/pet_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:contentDescription="@string/widget_content_description"
    android:padding="8dp">

    <ViewFlipper
        android:id="@+id/pet_frames"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:autoStart="true"
        android:flipInterval="{FRAME_MILLIS[name]}">

{views(frame_names)}

{views([resting_frame] * PADDING_FRAMES)}
    </ViewFlipper>
</FrameLayout>
""")


# ---- Writing the preview page -----------------------------------------------------------

def svg(name, shapes):
    """The same shapes as a web image, so the art can be judged without a phone."""
    parts = []
    for shape in shapes:
        fill = f"url(#{name}-body)" if shape.gradient else (shape.fill or "none")
        attributes = [f'd="{shape.path}"', f'fill="{fill}"']
        if shape.fill_alpha < 1:
            attributes.append(f'fill-opacity="{shape.fill_alpha:.2f}"')
        if shape.stroke:
            attributes += [f'stroke="{shape.stroke}"', f'stroke-width="{shape.stroke_width}"',
                           f'stroke-opacity="{shape.stroke_alpha:.2f}"', 'stroke-linecap="round"', 'stroke-linejoin="round"']
        if shape.gradient:
            top, bottom = shape.gradient
            parts.append(
                f'<linearGradient id="{name}-body" gradientUnits="userSpaceOnUse" x1="{CENTRE}" y1="{top:.2f}" x2="{CENTRE}" y2="{bottom:.2f}">'
                f'<stop offset="0" stop-color="{BODY_TOP}"/><stop offset="0.5" stop-color="{BODY_MIDDLE}"/>'
                f'<stop offset="1" stop-color="{BODY_BOTTOM}"/></linearGradient>')
        parts.append(f"<path {' '.join(attributes)}/>")
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {SIZE} {SIZE}">{"".join(parts)}</svg>'


def write_preview():
    """Plays each layout exactly as the widget does: the same frames, order and speed."""
    images = {name: "data:image/svg+xml," + urllib.parse.quote(svg(name, draw(pose))) for name, pose in FRAMES.items()}
    titles = {"idle": "Idle", "sleeping": "Sleeping", "bounce": "Bounce", "wobble": "Wobble",
              "spin": "Spin", "treat": "Treat", "grumpy": "Grumpy (tapped while asleep)"}
    animations = []
    for key, title in titles.items():
        file = LAYOUT / (f"pet_{key}.xml" if key in ("idle", "sleeping") else f"pet_reaction_{key}.xml")
        animations.append({"title": title, "millis": FRAME_MILLIS[key],
                           "frames": re.findall(r"@drawable/(\w+)", file.read_text())})
    PREVIEW.write_text(PREVIEW_PAGE.replace("/*IMAGES*/", json.dumps(images)).replace("/*ANIMATIONS*/", json.dumps(animations)))


PREVIEW_PAGE = """<!doctype html>
<!-- Generated by tools/make_pet_frames.py. Change the drawing there, not here. -->
<html lang="en">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Puddle art preview</title>
<style>
  body { font: 15px/1.5 system-ui, sans-serif; margin: 0; padding: 24px 16px; background: #f4f5f7; color: #1c2430; }
  main { max-width: 900px; margin: 0 auto; }
  h1 { font-size: 22px; margin: 0 0 4px; }
  p { margin: 0 0 16px; color: #5a6675; }
  button { font: inherit; padding: 6px 14px; margin: 0 6px 6px 0; border-radius: 999px; border: 1px solid #c3cad3; background: #fff; cursor: pointer; }
  button[aria-pressed="true"] { background: #1c2430; color: #fff; border-color: #1c2430; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 14px; margin-top: 12px; }
  figure { margin: 0; border-radius: 18px; overflow: hidden; background: #fff; border: 1px solid #dfe3e8; }
  .screen { display: grid; place-items: center; padding: 14px; }
  .screen img { width: 150px; height: 150px; display: block; }
  figcaption { padding: 10px 12px 12px; }
  figcaption b { display: block; }
  figcaption span { color: #5a6675; font-size: 13px; }
  .light .screen { background: linear-gradient(160deg, #f7f3ea, #dfe9f3); }
  .dark .screen { background: linear-gradient(160deg, #1b2233, #0c0f17); }
  .photo .screen { background: linear-gradient(160deg, #ff9a6b, #c85a9a 45%, #3d6fd1); }
</style>
<main>
  <h1>Puddle art preview</h1>
  <p>Each tile plays one widget layout with the same frames, order and speed as the phone.
     A reaction is followed by its still frames, then repeats here; on the phone it plays once.</p>
  <div id="wallpapers"></div>
  <div class="grid" id="grid"></div>
</main>
<script>
  const images = /*IMAGES*/;
  const animations = /*ANIMATIONS*/;
  const grid = document.getElementById("grid");

  for (const animation of animations) {
    const tile = document.createElement("figure");
    tile.innerHTML = `<div class="screen"><img alt=""></div><figcaption><b>${animation.title}</b>` +
      `<span>${animation.frames.length} frames, ${animation.millis} ms each</span></figcaption>`;
    grid.append(tile);
    const image = tile.querySelector("img");
    let index = 0;
    const show = () => { image.src = images[animation.frames[index++ % animation.frames.length]]; };
    show();
    setInterval(show, animation.millis);
  }

  const wallpapers = { light: "Light wallpaper", dark: "Dark wallpaper", photo: "Colourful wallpaper" };
  for (const [key, label] of Object.entries(wallpapers)) {
    const button = document.createElement("button");
    button.textContent = label;
    button.onclick = () => {
      grid.className = "grid " + key;
      for (const other of document.querySelectorAll("button")) other.setAttribute("aria-pressed", other === button);
    };
    document.getElementById("wallpapers").append(button);
    if (key === "light") button.click();
  }
</script>
</html>
"""


if __name__ == "__main__":
    write_frames()
    for reaction in REACTIONS:
        write_reaction_layout(*reaction)
    write_preview()
    print(f"frames: {len(FRAMES)} | reaction layouts: {len(REACTIONS)} | preview: {PREVIEW.relative_to(ROOT)}")
