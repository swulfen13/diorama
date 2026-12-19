"""Pre-recorded voices for the bundled scene plans, made offline with Chatterbox (expressive TTS with
voice cloning) on the local GPU. No key, no network at runtime.

For every narration (moment) and every figure line in app/app/src/main/assets/scenes/*.json this writes
    app/app/src/main/assets/voice/<key>.mp3
where <key> is the first 16 hex digits of SHA-1 over the UTF-8 text (trimmed). The app computes the same
key (VoiceClips.kt) and plays the clip; texts without a clip fall back to Android text-to-speech.

Each speaker has its own cloned voice: a short reference is spoken with Kokoro (tools/voice/refs, made on
first run), and Chatterbox speaks the lines in that voice with more emotion (exaggeration).

Run with the Chatterbox environment:
    "C:\\Users\\Admin\\claude projekts\\tools\\tts-chatterbox\\.venv\\Scripts\\python.exe" tools/voice/generate_voices.py [--force] [--only <plan>]
"""
import argparse
import hashlib
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
SCENES = REPO / "app" / "app" / "src" / "main" / "assets" / "scenes"
OUT = REPO / "app" / "app" / "src" / "main" / "assets" / "voice"
REFS = HERE / "refs"
KOKORO = Path(r"C:\Users\Admin\claude projekts\tools\tts-kokoro\say.cmd")

# (Kokoro voice for the reference, exaggeration, cfg_weight). More exaggeration = more emotion;
# lower cfg = slower, more deliberate delivery.
NARRATOR = ("am_onyx", 0.6, 0.35)
# The documentary tours each have their own narrator (voices from docs/scenes).
NARRATORS = {
    "troy": ("bm_george", 0.5, 0.4),
    "titanic": ("bm_fable", 0.5, 0.4),
    "hannibal": ("bm_george", 0.55, 0.4),
    "apollo11": ("af_heart", 0.5, 0.4),
    "endurance": ("bf_emma", 0.5, 0.4),
}
CAST = {
    "austerlitz": {
        "napoleon": ("am_fenrir", 0.8, 0.3),
        "fr_rapp": ("am_liam", 0.85, 0.3),
        "fr_soldier": ("am_puck", 0.7, 0.35),
        "kutuzov": ("bm_george", 0.5, 0.4),
        "alexander": ("bm_lewis", 0.65, 0.35),
        "ru_soldier": ("am_adam", 0.75, 0.35),
    },
    "mary_celeste": {
        "mc_crew_1": ("am_michael", 0.55, 0.4),
        "mc_crew_2": ("bm_daniel", 0.5, 0.4),
        "dg_morehouse": ("am_eric", 0.6, 0.4),
        "dg_deveau": ("bm_fable", 0.6, 0.4),
    },
    "pompeii": {
        "person_1": ("am_echo", 0.55, 0.4),
        "person_2": ("bf_emma", 0.8, 0.3),
        "person_3": ("af_heart", 0.85, 0.3),
        "excavators": ("bm_george", 0.45, 0.45),
    },
    "troy": {
        "guard": ("am_michael", 0.7, 0.35),
        "odysseus": ("bm_lewis", 0.55, 0.4),
        "crowd_1": ("am_echo", 0.9, 0.3),
        "sinon": ("am_puck", 0.75, 0.35),
        "laocoon": ("bm_daniel", 0.9, 0.3),
        "cassandra": ("bf_isabella", 0.9, 0.3),
        "archaeologist": ("af_heart", 0.5, 0.45),
    },
    "titanic": {
        "third_class": ("af_bella", 0.8, 0.3),
        "phillips": ("am_michael", 0.75, 0.3),
        "fleet": ("bm_lewis", 0.9, 0.3),
        "andrews": ("bm_daniel", 0.6, 0.4),
        "smith_late": ("bm_george", 0.55, 0.4),
        "passenger": ("bf_emma", 0.8, 0.3),
        "survivor": ("bf_isabella", 0.85, 0.3),
    },
    "hannibal": {
        "hannibal": ("am_fenrir", 0.6, 0.35),
        "hannibal_pass": ("am_fenrir", 0.7, 0.35),
        "raft_elephant": ("am_adam", 0.65, 0.35),
        "elephant_1": ("am_adam", 0.7, 0.35),
        "guide": ("bm_lewis", 0.7, 0.35),
        "soldier_1": ("am_puck", 0.8, 0.3),
        "roman_scout": ("am_michael", 0.9, 0.3),
    },
    "apollo11": {
        "saturn_v": ("bm_lewis", 0.6, 0.4),
        "columbia": ("bm_lewis", 0.55, 0.4),
        "bales": ("am_puck", 0.75, 0.3),
        "capcom": ("am_fenrir", 0.7, 0.3),
        "eagle_high": ("am_michael", 0.5, 0.4),
        "eagle_low": ("am_michael", 0.45, 0.45),
        "armstrong": ("am_michael", 0.45, 0.45),
        "aldrin": ("am_adam", 0.55, 0.4),
    },
    "endurance": {
        "endurance": ("bm_george", 0.6, 0.4),
        "shackleton": ("bm_george", 0.55, 0.4),
        "cross_1": ("bm_george", 0.5, 0.4),
        "yelcho": ("bm_george", 0.8, 0.3),
        "station_1": ("am_michael", 0.8, 0.3),
        "wreck": ("af_heart", 0.75, 0.35),
        "crean": ("am_fenrir", 0.8, 0.3),
        "hurley": ("am_puck", 0.75, 0.35),
        "wild": ("bm_daniel", 0.65, 0.35),
        "caird": ("bm_lewis", 0.6, 0.4),
    },
}
DEFAULT_FIGURE = ("am_michael", 0.6, 0.4)

REF_TEXT = ("I have travelled a long way to tell you this story. Some of it is certain, some of it is legend, "
            "and some of it we will never know. Listen carefully, and judge for yourself.")
GAP_S = 0.32


def key(text: str) -> str:
    return hashlib.sha1(text.strip().encode("utf-8")).hexdigest()[:16]


# ---- Spoken form (only the audio changes, the key is always the original text) ----

ONES = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split()
TENS = "_ _ twenty thirty forty fifty sixty seventy eighty ninety".split()
ORD = {1: "first", 2: "second", 3: "third", 5: "fifth", 8: "eighth", 9: "ninth", 12: "twelfth"}
MONTHS = "January February March April May June July August September October November December".split()


def words(n: int) -> str:
    if n < 20:
        return ONES[n]
    if n < 100:
        return TENS[n // 10] + ("" if n % 10 == 0 else "-" + ONES[n % 10])
    if n < 1000:
        return ONES[n // 100] + " hundred" + ("" if n % 100 == 0 else " and " + words(n % 100))
    return words(n // 1000) + " thousand" + ("" if n % 1000 == 0 else " " + words(n % 1000))


def ordinal(n: int) -> str:
    if n in ORD:
        return ORD[n]
    if n < 20:
        return ONES[n] + "th"
    if n % 10 == 0:
        return TENS[n // 10][:-1] + "ieth"
    return TENS[n // 10] + "-" + ordinal(n % 10)


def year(n: int) -> str:
    hi, lo = divmod(n, 100)
    if lo == 0:
        return words(hi) + " hundred"
    return words(hi) + " " + ("oh " + ONES[lo] if lo < 10 else words(lo))


ROMAN = {"I": 1, "II": 2, "III": 3, "IV": 4, "V": 5, "VI": 6, "VII": 7, "VIII": 8, "IX": 9, "X": 10}


def decade(n: int) -> str:
    w = year(n)
    return w[:-1] + "ies" if w.endswith("y") else w + "s"


def spoken(text: str) -> str:
    t = text.replace("–", ", ").replace("—", ", ").replace(" - ", ", ")
    t = re.sub(r"\b(I|II|III|IV|V|VI|VII|VIII|IX) to (I|II|III|IV|V|VI|VII|VIII|IX|X)\b",
               lambda m: f"{ONES[ROMAN[m.group(1)]]} to {ONES[ROMAN[m.group(2)]]}", t)
    # Numbered city layers and kings: "Troy VII" -> "Troy seven", "Troy VIIa" -> "Troy seven A".
    t = re.sub(r"\b(Troy|Troia) (I|II|III|IV|V|VI|VII|VIII|IX|X)([ab]?)\b",
               lambda m: f"{m.group(1)} {ONES[ROMAN[m.group(2)]]}" + (f" {m.group(3).upper()}" if m.group(3) else ""), t)
    t = re.sub(r"\b(1[0-9]{3})s\b", lambda m: decade(int(m.group(1))), t)
    t = re.sub(r"\bc\. ", "around ", t)
    month = "|".join(MONTHS)
    t = re.sub(rf"\b(\d{{1,2}}) ({month})\b", lambda m: f"the {ordinal(int(m.group(1)))} of {m.group(2)}", t)
    t = re.sub(r"\b(\d{1,3}),(\d{3})\b", lambda m: m.group(1) + m.group(2), t)
    t = re.sub(r"\b(1[0-9]{3})\b", lambda m: year(int(m.group(1))), t)
    t = re.sub(r"\b(\d{1,6})\b", lambda m: words(int(m.group(1))), t)
    return t


def sentences(text: str) -> list[str]:
    parts = [p.strip() for p in re.split(r"(?<=[.!?])\s+", text.strip()) if p.strip()]
    # Very short sentences ("Not yet, Soult.") read better together with the next one.
    merged: list[str] = []
    for p in parts:
        if merged and len(merged[-1].split()) < 4:
            merged[-1] = merged[-1] + " " + p
        else:
            merged.append(p)
    return merged


# ---- Jobs ----

def jobs(only: str | None):
    for plan_file in sorted(SCENES.glob("*.json")):
        if only and plan_file.stem != only:
            continue
        plan = json.loads(plan_file.read_text(encoding="utf-8"))
        for i, moment in enumerate(plan["moments"]):
            narration = (moment.get("narration") or "").strip()
            if narration:
                yield plan_file.stem, f"moment {i + 1}", narration, NARRATORS.get(plan_file.stem, NARRATOR)
        for obj in plan["objects"]:
            for i, line in enumerate(obj.get("speech") or []):
                if line and line.strip():
                    yield plan_file.stem, f"{obj['id']} @{i + 1}", line.strip(), CAST.get(plan_file.stem, {}).get(obj["id"], DEFAULT_FIGURE)


def ensure_ref(voice: str) -> Path:
    REFS.mkdir(parents=True, exist_ok=True)
    ref = REFS / f"{voice}.wav"
    if not ref.exists():
        subprocess.run([str(KOKORO), REF_TEXT, str(ref), voice, "0.95"], check=True, shell=True)
    return ref


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--force", action="store_true", help="regenerate clips that already exist")
    ap.add_argument("--only", help="plan file stem, e.g. austerlitz")
    args = ap.parse_args()

    todo = [j for j in jobs(args.only) if args.force or not (OUT / f"{key(j[2])}.mp3").exists()]
    print(f"{len(todo)} clips to make", flush=True)
    if not todo:
        return
    for voice in {j[3][0] for j in todo}:
        ensure_ref(voice)

    import torch
    import torchaudio
    from chatterbox.tts import ChatterboxTTS

    model = ChatterboxTTS.from_pretrained(device="cuda")
    OUT.mkdir(parents=True, exist_ok=True)
    gap = torch.zeros(1, int(model.sr * GAP_S))
    for plan, where, text, (voice, exaggeration, cfg) in todo:
        k = key(text)
        pieces = []
        for s, sentence in enumerate(sentences(text)):
            say = spoken(sentence)
            n_words = len(say.split())
            # Chatterbox sometimes rushes, trails off or babbles: retry when the length is implausible.
            for attempt in range(4):
                torch.manual_seed(int(k[:8], 16) + s * 101 + attempt * 7919)
                w = model.generate(say, audio_prompt_path=str(REFS / f"{voice}.wav"), exaggeration=exaggeration, cfg_weight=cfg)
                rate = n_words / (w.shape[1] / model.sr)
                if 1.1 <= rate <= 3.8:
                    break
                print(f"  retry {where} sentence {s + 1}: {rate:.2f} words/s", flush=True)
            pieces += [w, gap]
        audio = torch.cat(pieces[:-1], dim=1)
        with tempfile.TemporaryDirectory() as tmp:
            wav = Path(tmp) / "clip.wav"
            torchaudio.save(str(wav), audio, model.sr)
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-b:a", "64k",
                            str(OUT / f"{k}.mp3")], check=True)
        print(f"{plan:13} {where:16} {voice:10} {audio.shape[1] / model.sr:5.1f}s  {k}  {text[:60]}", flush=True)
    print("DONE", flush=True)


if __name__ == "__main__":
    sys.exit(main())
