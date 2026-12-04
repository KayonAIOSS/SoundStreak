# SoundStreak

An Android app for learning kanji through their **sound parts** (phonetic components), built for people with
aphantasia: no picture-story mnemonics, no daily streaks.

Most kanji are two parts: one hints at the meaning, the other gives the sound. 青 (セイ) → 清 晴 精 静 請 all read セイ.
Learn the rule once and you can guess the on'yomi of kanji you've never seen.

## What's in it
- **The rule**: how sound parts work, on'yomi vs kun'yomi, and where the rule breaks.
- **Families**: 132 sound-part families. Each member is marked *same*, *close* (voiced or shifted), *branch*
  (a second regular sound) or *odd one out*. Mark families "got it"; the next unmarked one is outlined.
- **Guess**: see a kanji and its meaning, guess its sound, then see the whole family.
- **Meaning**: the common meaning parts (氵 water, 言 words, …).
- Tap any kanji to look it up in Jisho: a Jisho app that accepts text gets it directly; a launch-only one (like JishoX) opens with the kanji on the clipboard; otherwise jisho.org.

Every on'yomi was checked against KANJIDIC (via kanjiapi.dev), the dictionary data behind Jisho's kanji pages.
The data lives in `app/src/main/assets/kanji.json`.

Dark mode only, OLED black.

## Build
```
./gradlew assembleRelease
```
Needs Android SDK 37. The release build is signed with the debug key.
