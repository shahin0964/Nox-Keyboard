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

class NoxStatusPill extends StatelessWidget {
  const NoxStatusPill({
    super.key,
    required this.label,
    required this.color,
  });

  final String label;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(NoxRadius.pill),
        border: Border.all(color: color.withValues(alpha: 0.35)),
      ),
      child: Text(
        label,
        style: TextStyle(
          color: color,
          fontSize: 12,
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}

class NoxFeatureTile extends StatelessWidget {
  const NoxFeatureTile({
    super.key,
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.onTap,
  });

  final IconData icon;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final tokens = Theme.of(context).extension<NoxColorTokens>() ??
        NoxColorTokens.light;
    final textTheme = Theme.of(context).textTheme;

    return Card(
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(NoxSpacing.md),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 38,
                height: 38,
                decoration: BoxDecoration(
                  color: tokens.accent.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(NoxRadius.md),
                ),
                child: Icon(icon, color: tokens.accent, size: 20),
              ),
              const SizedBox(height: NoxSpacing.sm),
              Text(
                title,
                style: textTheme.titleMedium?.copyWith(fontSize: 14),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
              const SizedBox(height: 2),
              Text(
                subtitle,
                style: textTheme.bodySmall,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
            ],
          ),
        ),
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
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        children: [
          Expanded(child: Text(label, style: textTheme.bodyMedium)),
          NoxStatusPill(label: value, color: valueColor),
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
        padding: const EdgeInsets.all(NoxSpacing.xl),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 56,
              height: 56,
              decoration: BoxDecoration(
                color: tokens.surfaceElevated,
                borderRadius: BorderRadius.circular(NoxRadius.lg),
              ),
              child: Icon(icon, size: 28, color: tokens.textSecondary),
            ),
            const SizedBox(height: NoxSpacing.md),
            Text(
              title,
              style: textTheme.titleMedium,
              textAlign: TextAlign.center,
            ),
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
