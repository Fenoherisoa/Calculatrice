# Keep SQLCipher native bindings and helper classes
-keep class net.zetetic.database.** { *; }
-keepclassmembers class net.zetetic.database.** { *; }

# Keep Room entities & DAOs
-keep class com.rfcoffice.calculatorvault.data.local.entity.** { *; }
-keep class com.rfcoffice.calculatorvault.data.backup.model.** { *; }

# Gson models
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
