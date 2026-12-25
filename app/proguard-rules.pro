# Preserve model classes & reflection metadata for Gson and Firestore
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.nabda.couples.data.model.** { *; }
-keep class com.google.gson.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# osmdroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Firebase & Play Services
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn javax.annotation.**
