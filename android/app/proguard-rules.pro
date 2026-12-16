# Nox Keyboard — R8 / ProGuard Configuration
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep InputMethodService and Platform Channel contracts
-keep class com.nox.keyboard.ime.KeyboardService { *; }
-keep class com.nox.keyboard.core.bridge.** { *; }
-keep class com.nox.keyboard.core.config.** { *; }
