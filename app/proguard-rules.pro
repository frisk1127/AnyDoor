# Keep all app & Xposed hook classes intact
-keep class io.github.zhaoyuxiangyyds_lab.anydoor.** { *; }
-dontwarn de.robv.android.xposed.**

# Keep osmdroid classes used via reflection/config
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
