# Nox Keyboard — Global Language Support Matrix (Patch 04)

Every language pack in `android/languages` contains:
- **Metadata** (`id`, `localeTag`, `displayName`, `nativeName`, `script`, `direction`, `version`)
- **Language-specific Keyboard Layout & Punctuation**
- **Real Composition Engine** (`TextComposer`)
- **Offline Core Dictionary** (curated real vocabulary; zero placeholder words)
- **Prediction Configuration** (strictly disabled in sensitive fields)
- **License Attribution** (`Apache-2.0`, Nox Studios Core Linguistic Pack)

## Language Matrix (20 Target Languages / 21 Packs)

| # | Language | Pack ID | Script & Direction | Input Method | Real Composition & Verification Scope |
| --- | --- | --- | --- | --- | --- |
| 1 | English | `en_US` | Latin (LTR) | Direct | QWERTY + prefix dictionary + NFC |
| 2a | Bengali (Phonetic) | `bn_BD_phonetic` | Bengali (LTR) | Phonetic | Avro-style vowels, kar (`া ি ী ...`), hasanta (`্`) conjuncts (`ক্ত`, `ন্দ`, `ক্র`, `বাংলা`, `আমি`), `।` dari |
| 2b | Bengali (Native) | `bn_BD_native` | Bengali (LTR) | Indic Composition | Native Bengali layout + automatic vowel→kar + `্` conjuncts + `।` |
| 3 | Hindi | `hi_IN` | Devanagari (LTR) | Indic Composition | Native Devanagari layout + automatic matra (`ा ि ी ...`) + `्` halant conjuncts (`नमस्ते`, `क्ष`) + `।` |
| 4 | Arabic | `ar` | Arabic (RTL) | RTL Direct | Native Arabic RTL layout + `،` `؟` `؛` + combining harakat support |
| 5 | Urdu | `ur_PK` | Arabic/Nastaliq (RTL) | RTL Direct | Native Urdu RTL layout (`پ ٹ ڈ ڑ ں ہ ے`) + `،` `؟` `۔` |
| 6 | Spanish | `es_ES` | Latin (LTR) | Direct | Spanish layout with `ñ`, `¿`, `¡` + diacritics |
| 7 | French | `fr_FR` | Latin (LTR) | Direct | French AZERTY layout + `é`, `ç`, `«`, `»` |
| 8 | German | `de_DE` | Latin (LTR) | Direct | German QWERTZ layout + `ä`, `ö`, `ü`, `ß` |
| 9 | Portuguese | `pt_BR` | Latin (LTR) | Direct | Portuguese layout + `ç` + diacritics |
| 10 | Russian | `ru_RU` | Cyrillic (LTR) | Direct | Native Cyrillic ЙЦУКЕН layout |
| 11 | Turkish | `tr_TR` | Latin (LTR) | Direct | Turkish layout with `ı`, `ş`, `ö`, `ç`, `ğ`, `ü` |
| 12 | Chinese (Pinyin) | `zh_CN` | Han (LTR) | Pinyin IME | Pinyin buffer + offline Hanzi candidate selection (`nihao → 你好`, `zhongguo → 中国`) + `，` `。` |
| 13 | Japanese (Romaji) | `ja_JP` | Kana/Kanji (LTR) | Romaji IME | Romaji→Hiragana (gojūon, voiced, palatalized, sokuon `っ`) + Kanji candidate selection (`nihon → にほん → 日本`) + `、` `。` |
| 14 | Korean (Hangul) | `ko_KR` | Hangul (LTR) | Hangul Automata | Real Unicode Jamo automata (`0xAC00` formula), compound vowels/batchim, batchim splitting (`ㅎㅏㄴㄱㅡㄹ → 한글`, `ㄱㅏㄴㅏ → 가나`) |
| 15 | Indonesian | `id_ID` | Latin (LTR) | Direct | Latin layout + Indonesian core dictionary |
| 16 | Vietnamese | `vi_VN` | Latin (LTR) | Telex Diacritic | Real Telex composer (`aa→â`, `aw→ă`, `ee→ê`, `oo→ô`, `ow→ơ`, `uw→ư`, `dd→đ` + tones `s/f/r/x/j` NFC) |
| 17 | Thai | `th_TH` | Thai (LTR) | Direct | Native Thai layout + combining vowels/tone marks |
| 18 | Persian | `fa_IR` | Arabic (RTL) | RTL Direct | Native Persian RTL layout (`پ گ چ ژ ک ی`) + `،` `؟` |
| 19 | Italian | `it_IT` | Latin (LTR) | Direct | Latin layout + Italian diacritics & core dictionary |
| 20 | Dutch | `nl_NL` | Latin (LTR) | Direct | Latin layout + Dutch core dictionary |

## Honest Scope Notes

- **Dictionary Scale:** Patch 04 bundles verified offline core vocabularies for immediate offline functionality and unit-tested composition. Full multi-thousand-word frequency corpora per language will be packaged as versioned offline dictionary assets in a future patch without changing the `LanguagePack` contract.
- **No AI / Cloud Sync:** Strictly offline per Patch 04 rules.
