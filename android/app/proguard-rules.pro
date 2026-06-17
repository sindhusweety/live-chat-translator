# Add project specific ProGuard rules here.
# Chaquopy requires its Python runtime classes to be kept if minification
# is ever enabled. See https://chaquo.com/chaquopy/doc/current/android.html#proguard
-keep class com.chaquo.python.** { *; }
