# Reglas de ofuscacion del proyecto SyncPass
-keep class cl.duoc.syncpass.data.remote.model.** { *; }
-keep class cl.duoc.syncpass.data.remote.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn retrofit2.**
