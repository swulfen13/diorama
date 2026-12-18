"""Checks the recorded clips: transcribes each one locally with Whisper and compares it with its text.
Clips whose words differ too much (Chatterbox now and then swallows or babbles a phrase) are listed, and with
--delete removed, so the next generate_voices.py run makes them again with another seed.

    "C:\\Users\\Admin\\claude projekts\\tools\\tts-chatterbox\\.venv\\Scripts\\python.exe" tools/voice/check_voices.py [--delete]
"""
import argparse
import difflib
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_voices as gv  # noqa: E402

THRESHOLD = 0.8


def norm(text: str) -> list[str]:
    return re.sub(r"[^a-z0-9' ]", " ", gv.spoken(text).lower().replace("-", " ")).split()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--delete", action="store_true")
    args = ap.parse_args()

    import librosa
    from transformers import pipeline

    asr = pipeline("automatic-speech-recognition", model="openai/whisper-small.en", device=0)
    bad = 0
    for plan, where, text, _ in gv.jobs(None):
        clip = gv.OUT / f"{gv.key(text)}.mp3"
        if not clip.exists():
            print(f"MISSING {plan} {where}")
            continue
        audio, _ = librosa.load(str(clip), sr=16000)
        heard = asr(audio, return_timestamps=True)["text"]
        score = difflib.SequenceMatcher(None, norm(text), norm(heard)).ratio()
        ok = score >= THRESHOLD
        bad += not ok
        print(f"{'ok ' if ok else 'BAD'} {score:.2f} {plan:13} {where:16} {'' if ok else '| ' + heard.strip()}", flush=True)
        if not ok and args.delete:
            clip.unlink()
    print(f"{bad} clips below {THRESHOLD}")


if __name__ == "__main__":
    main()
