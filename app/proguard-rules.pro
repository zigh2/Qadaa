# The release build shrinks the libraries but keeps the app's own classes as they are: Room, the widget, the alarm
# receivers and the backup worker reach them by name, and the app is small enough that obfuscating it gains little.
-keep class com.qadaa.app.** { *; }

# R8 full mode keeps a class without its no-argument constructor, but Room and WorkManager create these by reflection.
# Without this the app closes as soon as it opens (WorkManager cannot create its own database).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
