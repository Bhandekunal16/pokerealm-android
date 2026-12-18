# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Room, Moshi, Retrofit, Firestore, and Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# Keep @Keep and Firebase Firestore data models / annotations
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keep class com.example.domain.model.UserAccount { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.** <fields>;
    @com.google.firebase.firestore.** <methods>;
}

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
-dontwarn retrofit2.Platform**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Room entities, DAOs, and generated database implementation
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep domain models & enums used with valueOf or serialization
-keepclassmembers enum com.example.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Credential Manager & Google Identity reflection guards
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# WorkManager Worker subclasses instantiated via reflection
-keep class com.example.data.worker.CatalogSyncWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Strip verbose, debug, and info logs in minified release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
