# Keep Room database entities, DAOs, and generated implementations intact under R8
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.** { *; }

# Keep AndroidX FileProvider and XML file paths for Bluetooth/Xender APK sharing
-keep class androidx.core.content.FileProvider { *; }
-keepattributes SourceFile,LineNumberTable
