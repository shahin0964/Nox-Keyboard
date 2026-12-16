# Nox Keyboard — Minimal Premium Design System (Patch 01)

Design tokens are synchronized 1:1 between:
- **Flutter:** `flutter_app/lib/design_system/`
- **Native Android:** `android/themes/src/main/kotlin/com/nox/keyboard/themes/NoxThemeTokens.kt` and `android/app/src/main/res/values/colors.xml`

## Color Tokens

| Token | Light Mode | Dark Mode |
| --- | --- | --- |
| `background` | `#F5F6F8` | `#0B0E14` |
| `surface` | `#FFFFFF` | `#131822` |
| `surfaceElevated` | `#ECEEF2` | `#1C2331` |
| `keyPrimary` | `#FFFFFF` | `#1E2636` |
| `keySecondary` | `#E3E7EE` | `#151B26` |
| `accent` | `#2563EB` | `#60A5FA` |
| `textPrimary` | `#0F172A` | `#F8FAFC` |
| `textSecondary` | `#475569` | `#94A3B8` |
| `borderSubtle` | `#DCE1EB` | `#263042` |

## Spacing & Radius Scale

- **Spacing (4dp grid):** `xxs=4`, `xs=8`, `sm=12`, `md=16`, `lg=24`, `xl=32`
- **Corner Radius:** `sm=8`, `md=12`, `lg=16`, `pill=999`
