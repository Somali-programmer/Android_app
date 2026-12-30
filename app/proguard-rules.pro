# Keep Room and Kotlinx Serialization classes intact if minification is enabled later
-keepattributes *Annotation*
-keep class kotlinx.serialization.** { *; }
