# REPUBLIC release rules.
# Release builds are not minified in this version, so no keep rules are needed yet.
# Keep Room and Health Connect names if minification is turned on later.
-keep class androidx.room.** { *; }
-keep class androidx.health.connect.** { *; }
