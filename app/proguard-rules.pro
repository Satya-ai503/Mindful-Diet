# Production R8 / ProGuard rules for NutriBites

# Preserve readable line numbers for production crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep BuildConfig fields (accessed reflectively for optional Secrets keys)
-keep class com.example.BuildConfig { *; }

# Keep Room database, entities, and DAOs
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase

# Keep Firebase Firestore / Auth / AI Logic models & reflection hooks
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Ignore optional JVM-only desktop/server references in transitive gRPC/Ktor jars
-dontwarn javax.naming.**
-dontwarn java.lang.management.**
-dontwarn io.grpc.internal.JndiResourceResolverFactory**
-dontwarn io.ktor.util.debug.**
