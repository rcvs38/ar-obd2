# AR-OBD2 ProGuard kuralları
-keepattributes Signature
-keepattributes *Annotation*

# usb-serial-for-android
-keep class com.hoho.android.usbserial.** { *; }

# Gson / JSON
-keep class org.json.** { *; }

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**
