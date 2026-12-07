# Nexora Downloader R8 / ProGuard rules
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class com.nexora.downloader.data.db.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
