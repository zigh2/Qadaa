# The release build shrinks the libraries but keeps the app's own classes as they are: Room, the widget, the alarm
# receivers and the backup worker reach them by name, and the app is small enough that obfuscating it gains little.
-keep class com.qadaa.app.** { *; }
