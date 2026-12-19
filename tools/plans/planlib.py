"""Builds a Diorama scene plan JSON: per object a set of moments it is visible in and offsets per moment;
the moment 'changes' are derived as differences (state carries forward from moment to moment)."""
import json
from pathlib import Path

OUT = str(Path(__file__).resolve().parents[2] / "app" / "app" / "src" / "main" / "assets" / "scenes") + "/"

def obj(id, label, model=None, shape=None, size=(0.01, 0.01, 0.01), pos=(0, 0), color="#FFFFFF", elev=0.0,
        rot=0.0, group=None, info=None, src=(), vis=None, off=None, speaker=None, speech=None):
    return dict(id=id, label=label, model=model, shape=shape, size=list(size), position=list(pos), color=color,
                elevation=elev, rotationY=rot, group=group, info=info, sourceIds=list(src), vis=vis, off=off or {},
                speaker=speaker, speech=speech or {})

def build(name, title, summary, origin, ground, objects, moments, sources, claims):
    n = len(moments)
    out_objects = []
    changes = [dict() for _ in range(n)]
    for o in objects:
        vis = o["vis"]
        visible_at = [True] * n if vis is None else [i in vis for i in range(n)]
        prev_vis, prev_off = True, [0.0, 0.0]
        for i in range(n):
            ch = {}
            if visible_at[i] != prev_vis:
                ch["visible"] = visible_at[i]
            off = o["off"].get(i, prev_off if i > 0 else [0.0, 0.0])
            # offsets hold until changed; an explicit entry sets a new offset
            if i in o["off"] and list(o["off"][i]) != prev_off:
                ch["offset"] = list(o["off"][i])
                prev_off = list(o["off"][i])
            if ch:
                changes[i][o["id"]] = ch
            prev_vis = visible_at[i]
        d = {k: o[k] for k in ("id", "label")}
        if o["model"]: d["model"] = o["model"]
        if o["shape"]: d["shape"] = o["shape"]
        d["size"] = [round(v, 4) for v in o["size"]]
        d["position"] = [round(v, 4) for v in o["position"]]
        if o["elevation"]: d["elevation"] = round(o["elevation"], 4)
        if o["rotationY"]: d["rotationY"] = o["rotationY"]
        d["color"] = o["color"]
        if o["group"]: d["group"] = o["group"]
        if o["info"]:
            assert len(o["info"]) <= 400, (o["id"], len(o["info"]))
            d["info"] = o["info"]
        if o["speaker"]:
            d["speaker"] = o["speaker"]
            sp = [o["speech"].get(i) for i in range(n)]
            for s in sp:
                assert s is None or len(s) <= 200, (o["id"], s)
            d["speech"] = sp
        if o["sourceIds"]: d["sourceIds"] = o["sourceIds"]
        out_objects.append(d)
    out_moments = []
    for i, m in enumerate(moments):
        assert len(m["narration"]) <= 900, (i, len(m["narration"]))
        d = dict(date=m["date"], title=m["title"], ambience=m.get("ambience", "day"), text=m["text"],
                 narration=m["narration"], focus=m["focus"], sourceIds=m.get("src", []))
        if changes[i]:
            d["changes"] = changes[i]
        out_moments.append(d)
    for c in claims:
        assert len(c["text"]) <= 200, c
    plan = dict(version=1, title=title, summary=summary, origin=origin, ground=dict(color=ground),
                objects=out_objects, sources=sources, moments=out_moments, claims=claims)
    with open(OUT + name + ".json", "w", encoding="utf-8") as f:
        json.dump(plan, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(name, len(out_objects), "objects,", n, "moments")
