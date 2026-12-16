import 'package:flutter/material.dart';

import '../../design_system/nox_colors.dart';
import '../../design_system/nox_spacing.dart';

/// Responsive centered container ensuring clean layout on phones, landscape, and tablets.
class NoxResponsiveBody extends StatelessWidget {
  const NoxResponsiveBody({
    super.key,
    required this.child,
  });

  final Widget child;

  @override
  Widget build(BuildContext context) {
    return Align(
      alignment: Alignment.topCenter,
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 720),
        child: child,
      ),
    );
  }
}

class NoxSectionCard extends StatelessWidget {
  const NoxSectionCard({
    super.key,
    this.title,
    required this.children,
  });

  final String? title;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Card(
      margin: const EdgeInsets.only(bottom: NoxSpacing.md),
      child: Padding(
        padding: const EdgeInsets.all(NoxSpacing.md),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (title != null) ...[
              Text(title!, style: textTheme.labelMedium),
              const SizedBox(height: NoxSpacing.sm),
            ],
            ...children,
          ],
        ),
      ),
    );
  }
}

class NoxStatusRow extends StatelessWidget {
  const NoxStatusRow({
    super.key,
    required this.label,
    required this.value,
    this.isPositive,
  });

  final String label;
  final String value;
  final bool? isPositive;

  @override
  Widget build(BuildContext context) {
    final tokens = Theme.of(context).extension<NoxColorTokens>() ??
        NoxColorTokens.light;
    final textTheme = Theme.of(context).textTheme;
    final valueColor = isPositive == null
        ? tokens.textSecondary
        : (isPositive! ? tokens.success : tokens.warning);

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: NoxSpacing.xxs),
      child: Row(
        children: [
          Expanded(child: Text(label, style: textTheme.bodyMedium)),
          Text(
            value,
            style: textTheme.labelMedium?.copyWith(color: valueColor),
          ),
        ],
      ),
    );
  }
}

class NoxEmptyState extends StatelessWidget {
  const NoxEmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.description,
  });

  final IconData icon;
  final String title;
  final String description;

  @override
  Widget build(BuildContext context) {
    final tokens = Theme.of(context).extension<NoxColorTokens>() ??
        NoxColorTokens.light;
    final textTheme = Theme.of(context).textTheme;
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(NoxSpacing.lg),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 36, color: tokens.textSecondary),
            const SizedBox(height: NoxSpacing.sm),
            Text(title, style: textTheme.titleMedium, textAlign: TextAlign.center),
            const SizedBox(height: NoxSpacing.xs),
            Text(
              description,
              style: textTheme.bodySmall,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
