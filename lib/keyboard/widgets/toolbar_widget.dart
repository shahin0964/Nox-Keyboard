import 'package:flutter/cupertino.dart';
import 'package:flutter/material.dart';
import '../../themes/theme_model.dart';
import '../engine/keyboard_engine.dart';
import '../suggestions/suggestion_engine.dart';
import 'toolbar_tools.dart';

class ToolbarWidget extends StatelessWidget {
  final KeyboardEngine engine;
  final NoxKeyboardTheme theme;

  const ToolbarWidget({
    super.key,
    required this.engine,
    required this.theme,
  });

  @override
  Widget build(BuildContext context) {
    final hasSuggestions = engine.candidates.isNotEmpty && !engine.forceShowToolbar;
    final isToolsOpen = engine.activePanel == KeyboardPanel.toolsGrid;

    return Container(
      height: 40,
      padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 3),
      decoration: BoxDecoration(
        color: theme.toolbarColor.withOpacity(theme.isDark ? 0.90 : 0.95),
        border: Border(
          bottom: BorderSide(
            color: Colors.white.withOpacity(theme.isDark ? 0.06 : 0.15),
            width: 0.8,
          ),
        ),
      ),
      child: Row(
        children: [
          // Left: Gboard-style 4-squares grid icon (or close/back)
          InkWell(
            onTap: () {
              if (isToolsOpen) {
                engine.closePanel();
              } else if (hasSuggestions) {
                engine.toggleForceShowToolbar();
              } else {
                engine.openPanel(KeyboardPanel.toolsGrid);
              }
            },
            borderRadius: BorderRadius.circular(18),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
              margin: const EdgeInsets.only(right: 4),
              decoration: BoxDecoration(
                color: isToolsOpen
                    ? theme.accentColor.withOpacity(0.25)
                    : Colors.white.withOpacity(theme.isDark ? 0.05 : 0.2),
                borderRadius: BorderRadius.circular(18),
                border: Border.all(
                  color: isToolsOpen
                      ? theme.accentColor.withOpacity(0.7)
                      : Colors.white.withOpacity(theme.isDark ? 0.08 : 0.16),
                  width: 0.8,
                ),
              ),
              child: Icon(
                isToolsOpen
                    ? CupertinoIcons.clear
                    : (hasSuggestions ? CupertinoIcons.chevron_right : Icons.grid_view_rounded),
                size: 16,
                color: isToolsOpen ? theme.accentColor : theme.secondaryTextColor,
              ),
            ),
          ),

          // Center: Action Feedback OR typing word suggestions OR one-tap OTP/Link chip OR toolbar pills
          Expanded(
            child: engine.keyCommandFeedback != null
                ? _buildKeyModeBanner()
                : (hasSuggestions
                    ? _buildSuggestionsRow(context)
                    : (engine.clipboardChipLabel != null &&
                            !engine.forceShowToolbar &&
                            engine.activePanel == KeyboardPanel.none
                        ? _buildClipboardChipBanner()
                        : _buildToolsRow(context))),
          ),

          // Right: Permanent Voice (Microphone) button (Gboard style)
          InkWell(
            onTap: () {
              if (engine.activePanel == KeyboardPanel.voice) {
                engine.closePanel();
              } else {
                engine.openPanel(KeyboardPanel.voice);
              }
            },
            borderRadius: BorderRadius.circular(18),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5),
              margin: const EdgeInsets.only(left: 4),
              decoration: BoxDecoration(
                color: engine.activePanel == KeyboardPanel.voice
                    ? theme.accentColor.withOpacity(0.28)
                    : Colors.white.withOpacity(theme.isDark ? 0.05 : 0.22),
                borderRadius: BorderRadius.circular(18),
                border: Border.all(
                  color: engine.activePanel == KeyboardPanel.voice
                      ? theme.accentColor.withOpacity(0.8)
                      : Colors.white.withOpacity(theme.isDark ? 0.08 : 0.18),
                  width: engine.activePanel == KeyboardPanel.voice ? 1.2 : 0.8,
                ),
                boxShadow: engine.activePanel == KeyboardPanel.voice
                    ? [
                        BoxShadow(
                          color: theme.accentColor.withOpacity(0.25),
                          blurRadius: 5,
                          offset: const Offset(0, 1),
                        ),
                      ]
                    : null,
              ),
              child: Icon(
                CupertinoIcons.mic,
                size: 17,
                color: engine.activePanel == KeyboardPanel.voice
                    ? theme.accentColor
                    : theme.secondaryTextColor,
              ),
            ),
          ),
        ],
      ),
    );
  }

  // Word suggestions — Gboard layout: best candidate in the middle, typed word / alternatives
  // on the sides, thin dividers, no pills. Long-press a learned suggestion to remove it.
  Widget _buildSuggestionsRow(BuildContext context) {
    final c = engine.candidates;
    final List<SuggestionCandidate?> slots;
    if (c.length >= 3) {
      slots = [c[1], c[0], c[2]];
    } else if (c.length == 2) {
      slots = [c[1], c[0], null];
    } else {
      slots = [null, c.isNotEmpty ? c[0] : null, null];
    }
    final divider = Container(
      width: 1,
      height: 18,
      color: theme.secondaryTextColor.withOpacity(0.25),
    );
    return Row(
      children: [
        Expanded(child: _suggestionSlot(slots[0], isCenter: false)),
        divider,
        Expanded(child: _suggestionSlot(slots[1], isCenter: true)),
        divider,
        Expanded(child: _suggestionSlot(slots[2], isCenter: false)),
      ],
    );
  }

  Widget _suggestionSlot(SuggestionCandidate? c, {required bool isCenter}) {
    if (c == null) return const SizedBox.shrink();
    final highlight = isCenter && c.isAutocorrect;
    final label = (c.isLiteral && !isCenter && engine.composingWord.isNotEmpty && c.text.contains(RegExp(r'[a-zA-Z]')))
        ? '"${c.text}"'
        : c.text;
    return InkWell(
      onTap: () => engine.selectSuggestion(c),
      onLongPress: c.isUserWord || (!c.isLiteral && !isCenter)
          ? () => engine.forgetSuggestion(c)
          : null,
      borderRadius: BorderRadius.circular(10),
      child: Container(
        alignment: Alignment.center,
        padding: const EdgeInsets.symmetric(horizontal: 4),
        child: Text(
          label,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(
            color: highlight ? theme.accentColor : theme.textColor,
            fontSize: 16,
            fontWeight: isCenter ? FontWeight.w700 : FontWeight.w400,
            letterSpacing: 0.1,
          ),
        ),
      ),
    );
  }

  Widget _buildClipboardChipBanner() {
    final label = engine.clipboardChipLabel ?? '';
    final isLink = label == 'Paste Link';
    return Row(
      children: [
        Expanded(
          child: InkWell(
            onTap: () => engine.pasteClipboardChip(),
            borderRadius: BorderRadius.circular(18),
            child: Container(
              margin: const EdgeInsets.symmetric(horizontal: 4),
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                color: theme.accentColor.withOpacity(0.18),
                borderRadius: BorderRadius.circular(18),
                border: Border.all(color: theme.accentColor.withOpacity(0.65), width: 1.0),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(
                    isLink ? CupertinoIcons.link : CupertinoIcons.doc_on_clipboard_fill,
                    size: 14,
                    color: theme.accentColor,
                  ),
                  const SizedBox(width: 6),
                  Flexible(
                    child: Text(
                      label,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        color: theme.accentColor,
                        fontSize: 12.5,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
        InkWell(
          onTap: () => engine.dismissClipboardChip(),
          borderRadius: BorderRadius.circular(14),
          child: Padding(
            padding: const EdgeInsets.all(4),
            child: Icon(CupertinoIcons.xmark_circle_fill, size: 16, color: theme.secondaryTextColor),
          ),
        ),
      ],
    );
  }

  Widget _buildKeyModeBanner() {
    return Container(
      margin: const EdgeInsets.symmetric(horizontal: 4),
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      decoration: BoxDecoration(
        color: theme.accentColor.withOpacity(0.18),
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: theme.accentColor.withOpacity(0.65), width: 1.0),
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(CupertinoIcons.command, size: 14, color: theme.accentColor),
          const SizedBox(width: 6),
          Flexible(
            child: Text(
              engine.keyCommandFeedback ?? '',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(
                color: theme.accentColor,
                fontSize: 12,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
  }

  // Toolbar icons when not typing — respects customizable order from ToolsGridPanel
  Widget _buildToolsRow(BuildContext context) {
    final orderedIds = engine.toolbarOrder
        .where((id) => id != 'voice' && KeyboardToolSpec.registry.containsKey(id))
        .toList();

    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      physics: const BouncingScrollPhysics(),
      child: Row(
        children: orderedIds.map((id) {
          final spec = KeyboardToolSpec.registry[id]!;
          return _buildPillToolItem(
            icon: spec.icon,
            label: spec.label,
            isActive: spec.isActive(engine),
            onTap: () => spec.onTrigger(engine),
          );
        }).toList(),
      ),
    );
  }

  Widget _buildPillToolItem({
    required IconData icon,
    required String label,
    required bool isActive,
    required VoidCallback onTap,
  }) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(18),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
        margin: const EdgeInsets.symmetric(horizontal: 2.5),
        decoration: BoxDecoration(
          color: isActive
              ? theme.accentColor.withOpacity(0.24)
              : Colors.white.withOpacity(theme.isDark ? 0.05 : 0.22),
          borderRadius: BorderRadius.circular(18),
          border: Border.all(
            color: isActive
                ? theme.accentColor.withOpacity(0.8)
                : Colors.white.withOpacity(theme.isDark ? 0.08 : 0.18),
            width: isActive ? 1.2 : 0.8,
          ),
          boxShadow: isActive
              ? [
                  BoxShadow(
                    color: theme.accentColor.withOpacity(0.25),
                    blurRadius: 5,
                    offset: const Offset(0, 1),
                  ),
                ]
              : null,
        ),
        child: Icon(
          icon,
          size: 17,
          color: isActive ? theme.accentColor : theme.secondaryTextColor,
        ),
      ),
    );
  }
}
