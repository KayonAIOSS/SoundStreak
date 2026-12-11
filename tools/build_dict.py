"""Builds app/src/main/assets/dict.tsv from jmdict-simplified (jmdict-eng-common).

Usage: python tools/build_dict.py path/to/jmdict-eng-common-*.json

One line per entry, tab-separated:
  kanji forms   "form=reading|form=reading" (reading = the first kana that applies to that form)
  kana forms    "kana|kana"
  word types    "v1,v5k,adj-i,uk,..." (only the ones the app's conjugation rules care about; uk = usually kana)
  meanings      senses joined by " / ", glosses in a sense joined by "; "
JMdict is by the Electronic Dictionary Research and Development Group, CC BY-SA 4.0.
"""
import json
import sys

PARTICLES = set("はがをにへでともの")
KEEP_POS = {"adj-na", "vs", "v1", "v1-s", "vk", "vs-i", "vs-s", "vz", "adj-i", "adj-ix", "v5aru", "v5k-s", "v5r-i", "v5u-s"}


def pos_tags(entry):
    tags = set()
    for s in entry["sense"]:
        for p in s["partOfSpeech"]:
            if p in KEEP_POS or (p.startswith("v5") and len(p) <= 3):
                tags.add(p)
        if "uk" in s["misc"]:
            tags.add("uk")  # usually written in kana
    return ",".join(sorted(tags))


def main(path):
    words = json.load(open(path, encoding="utf-8"))["words"]
    out = []
    for e in words:
        kana = [k["text"] for k in e["kana"]]
        kanji = []
        pos = {p for sn in e["sense"] for p in sn["partOfSpeech"]}
        for k in e["kanji"]:
            # Set phrases with a particle inside (今日は "hello", 雨が降る) would swallow ordinary
            # sentences (今日は "today is"), so they're only found by their kana spelling.
            if pos & {"exp", "int"} and any(c in PARTICLES for c in k["text"]):
                continue
            reading = next((r["text"] for r in e["kana"]
                            if "*" in r["appliesToKanji"] or k["text"] in r["appliesToKanji"]), kana[0])
            kanji.append(f'{k["text"]}={reading}')
        senses = []
        for s in e["sense"][:3]:
            gl = [g["text"] for g in s["gloss"]][:3]
            if gl:
                senses.append("; ".join(gl))
        line = "\t".join(["|".join(kanji), "|".join(kana), pos_tags(e), " / ".join(senses)])
        out.append(line.replace("\n", " "))
    with open("app/src/main/assets/dict.tsv", "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(out) + "\n")
    print(len(out), "entries")


if __name__ == "__main__":
    main(sys.argv[1])
