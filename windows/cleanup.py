"""Rule-based cleanup for dictated text. Same rules as the phone app (cleanup.js)."""
import re

FILLERS = re.compile(r"\b(?:um+|uh+|uhm+|erm+|er|ah+|hmm+|mm+|mhm)\b[,.]?\s*", re.I)
SPOKEN = [
    (re.compile(r"\s*\bnew paragraph\b\s*", re.I), "\n\n"),
    (re.compile(r"\s*\bnew line\b\s*", re.I), "\n"),
    (re.compile(r"\s*\b(?:full stop|period)\b", re.I), "."),
    (re.compile(r"\s*\bcomma\b", re.I), ","),
    (re.compile(r"\s*\bquestion mark\b", re.I), "?"),
    (re.compile(r"\s*\bexclamation (?:mark|point)\b", re.I), "!"),
    (re.compile(r"\s*\bcolon\b", re.I), ":"),
]
SCRATCH = re.compile(r"(^|[.!?\n])[^.!?\n]*?\bscratch that\b[.,!?]?", re.I)


def apply_dictionary(text, dictionary):
    for heard, written in (dictionary or {}).items():
        if heard.strip():
            text = re.sub(r"\b" + re.escape(heard.strip()) + r"\b", written, text, flags=re.I)
    return text


def cleanup(text, dictionary=None, spoken_punctuation=True):
    t = " " + (text or "") + " "
    while re.search(r"\bscratch that\b", t, re.I):
        t = SCRATCH.sub(r"\1", t, count=1)
    t = FILLERS.sub("", t)
    if spoken_punctuation:
        for rx, rep in SPOKEN:
            t = rx.sub(rep, t)
    t = re.sub(r"\b(\w+)(\s+\1\b)+", r"\1", t, flags=re.I)
    t = apply_dictionary(t, dictionary)
    t = re.sub(r"[ \t]+", " ", t)
    t = re.sub(r" +([,.!?:;])", r"\1", t)
    t = re.sub(r"([,.!?:;])(?=[A-Za-z])", r"\1 ", t)
    t = re.sub(r",([.!?])", r"\1", t)
    t = re.sub(r" *\n *", "\n", t).strip()
    t = re.sub(r"\bi\b(?=[\s',.!?]|$)", "I", t)
    t = re.sub(r"(^|[.!?]\s+|\n)([a-z])", lambda m: m.group(1) + m.group(2).upper(), t)
    if t and re.search(r"[A-Za-z0-9)]$", t) and len(t.split()) >= 3:
        t += "."
    return t
