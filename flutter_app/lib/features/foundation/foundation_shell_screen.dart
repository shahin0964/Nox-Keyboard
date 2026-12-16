import 'package:flutter/material.dart';

import '../../core/constants/app_identity.dart';
import '../../core/di/service_locator.dart';
import '../../design_system/nox_colors.dart';
import '../../design_system/nox_icons.dart';
import '../../design_system/nox_spacing.dart';

/// Minimal Patch 01 foundation shell.
/// Displays verified app identity and environment without building future feature screens.
class FoundationShellScreen extends StatelessWidget {
  const FoundationShellScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final tokens = Theme.of(context).extension<NoxColorTokens>() ??
        NoxColorTokens.light;
    final textTheme = Theme.of(context).textTheme;
    final config = ServiceLocator.instance.config;

    return Scaffold(
      body: SafeArea(
        child: Center(
          child: Padding(
            padding: const EdgeInsets.all(NoxSpacing.lg),
            child: Card(
              child: Padding(
                padding: const EdgeInsets.all(NoxSpacing.lg),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(
                      NoxIcons.keyboard,
                      size: 32,
                      color: tokens.accent,
                    ),
                    const SizedBox(height: NoxSpacing.md),
                    Text(
                      AppIdentity.applicationName,
                      style: textTheme.headlineSmall,
                    ),
                    const SizedBox(height: NoxSpacing.xs),
                    Text(
                      '${AppIdentity.organization} · ${AppIdentity.packageName}',
                      style: textTheme.bodySmall,
                    ),
                    const SizedBox(height: NoxSpacing.md),
                    Text(
                      'Environment: ${config.environment.id}',
                      style: textTheme.bodyMedium,
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
