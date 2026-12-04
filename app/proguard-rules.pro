# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Room, Moshi, Retrofit, and Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# Keep Moshi generated adapters and annotated DTOs
-keepclassmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter { *; }

# Keep Retrofit service interfaces and generic signatures
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.example.data.remote.PokemonApiService { *; }

# Keep Room entities and generated database implementation
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep Firebase / Firestore data model enums used with valueOf
-keepclassmembers enum com.example.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Strip verbose debug logs in minified release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
