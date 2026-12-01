import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../layouts/keyboard_layout.dart';
import '../suggestions/dictionary_service.dart';
import 'bangla_phonetic_engine.dart';

/// Fast, 100% offline Glide / Swipe Typing decoder inspired by FlorisBoard / HeliBoard.
class GlideTypingEngine {
  static final GlideTypingEngine _instance = GlideTypingEngine._internal();
  factory GlideTypingEngine() => _instance;
  GlideTypingEngine._internal();

  /// Decodes a normalized swipe path (coordinates in 0..1 across the key grid)
  /// into up to 3 likely words for [languageCode].
  List<String> decodePath({
    required List<Offset> normalizedPoints,
    required KeyboardPage page,
    required String languageCode,
    int limit = 3,
  }) {
    if (normalizedPoints.length < 2) return const [];

    final keyCenters = _computeKeyCenters(page);
    if (keyCenters.isEmpty) return const [];

    final pathKeys = _extractPathKeys(normalizedPoints, keyCenters);
    if (pathKeys.length < 2) return const [];

    final startPt = normalizedPoints.first;
    final endPt = normalizedPoints.last;
    final startChars = _nearbyChars(startPt, keyCenters, 0.16);
    final endChars = _nearbyChars(endPt, keyCenters, 0.16);
    if (startChars.isEmpty || endChars.isEmpty) return const [];

    final dictLang = languageCode == 'bn_avro' ? 'en_US' : languageCode;
    final words = DictionaryService().getWordsForLanguage(dictLang);
    final pathStr = pathKeys.join();

    final scored = <MapEntry<String, double>>[];
    final int maxScan = words.length < 6000 ? words.length : 6000;

    for (int i = 0; i < maxScan; i++) {
      final w = words[i];
      if (w.length < 2 || w.length > 14) continue;
      final low = w.toLowerCase();
      if (!startChars.contains(low[0]) || !endChars.contains(low[low.length - 1])) {
        continue;
      }

      final matchScore = _subsequenceScore(low, pathStr, keyCenters);
      if (matchScore < 0) continue;

      // Combine path fit with word frequency rank
      final freqPenalty = i / 2500.0;
      scored.add(MapEntry(w, matchScore + freqPenalty));
    }

    scored.sort((a, b) => a.value.compareTo(b.value));
    final rawMatches = scored.take(limit).map((e) => e.key).toList();

    if (languageCode == 'bn_avro') {
      final phonetic = BanglaPhoneticEngine();
      final bnResults = <String>[];
      // Also check pathKeys directly in Bangla phonetic engine
      final directBn = phonetic.getPhoneticSuggestions(pathStr, limit: 2);
      for (final b in directBn) {
        if (!bnResults.contains(b)) bnResults.add(b);
      }
      for (final rm in rawMatches) {
        if (!bnResults.contains(rm)) bnResults.add(rm);
      }
      return bnResults.take(limit).toList();
    }

    return rawMatches;
  }

  Map<String, Offset> _computeKeyCenters(KeyboardPage page) {
    final centers = <String, Offset>{};
    final rowCount = page.rows.length;
    if (rowCount == 0) return centers;

    for (int r = 0; r < rowCount - 1; r++) {
      final row = page.rows[r];
      final totalFlex = row.keys.fold<int>(0, (sum, k) => sum + k.flex);
      if (totalFlex <= 0) continue;

      int accFlex = 0;
      final cy = (r + 0.5) / rowCount;
      for (final k in row.keys) {
        final cx = (accFlex + k.flex * 0.5) / totalFlex;
        accFlex += k.flex;
        if (k.action == KeyAction.character && k.primary.length == 1) {
          centers[k.primary.toLowerCase()] = Offset(cx, cy);
        }
      }
    }
    return centers;
  }

  List<String> _extractPathKeys(List<Offset> pts, Map<String, Offset> centers) {
    final out = <String>[];
    String last = '';
    for (final p in pts) {
      String bestKey = '';
      double bestDist = 999.0;
      centers.forEach((ch, c) {
        final d = (p - c).distance;
        if (d < bestDist) {
          bestDist = d;
          bestKey = ch;
        }
      });
      if (bestKey.isNotEmpty && bestKey != last && bestDist < 0.14) {
        out.add(bestKey);
        last = bestKey;
      }
    }
    return out;
  }

  Set<String> _nearbyChars(Offset pt, Map<String, Offset> centers, double radius) {
    final out = <String>{};
    centers.forEach((ch, c) {
      if ((pt - c).distance <= radius) out.add(ch);
    });
    return out;
  }

  double _subsequenceScore(String word, String path, Map<String, Offset> centers) {
    int pIdx = 0;
    double penalty = 0.0;
    for (int wIdx = 0; wIdx < word.length; wIdx++) {
      final ch = word[wIdx];
      // Allow repeated consecutive letters (e.g. "hello" -> "helo")
      if (wIdx > 0 && ch == word[wIdx - 1]) continue;

      int foundAt = -1;
      for (int j = pIdx; j < path.length; j++) {
        if (path[j] == ch) {
          foundAt = j;
          break;
        }
      }
      if (foundAt != -1) {
        penalty += (foundAt - pIdx) * 0.15;
        pIdx = foundAt + 1;
      } else {
        // Allow 1 skipped letter if it's close to the current path position
        if (pIdx < path.length) {
          final c1 = centers[ch];
          final c2 = centers[path[pIdx]];
          if (c1 != null && c2 != null && (c1 - c2).distance < 0.22) {
            penalty += 0.6;
            continue;
          }
        }
        return -1.0;
      }
    }
    return penalty + (path.length - word.length).abs() * 0.1;
  }
}
