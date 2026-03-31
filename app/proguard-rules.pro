# ============================================
# Paw Relief — ProGuard / R8 Rules
# ============================================

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.abemedia.pawrelief.data.**$$serializer { *; }
-keepclassmembers class com.abemedia.pawrelief.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.abemedia.pawrelief.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Supabase SDK ---
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# --- Retrofit ---
-keepattributes Signature, Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# --- OkHttp ---
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Google Play Services / Maps ---
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# --- Coil ---
-dontwarn coil3.**

# --- Vico Charts ---
-keep class com.patrykandpatrick.vico.** { *; }

# --- Keep data classes used with Supabase ---
-keep class com.abemedia.pawrelief.data.** { *; }
-keep class com.abemedia.pawrelief.data.remote.** { *; }

# --- Keep BuildConfig (API keys at runtime) ---
-keep class com.abemedia.pawrelief.BuildConfig { *; }

# --- Google Play Billing ---
-keep class com.android.vending.billing.** { *; }
-keep class com.android.billingclient.** { *; }

# --- Credential Manager / Google Sign-In ---
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }

# --- General Android ---
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
