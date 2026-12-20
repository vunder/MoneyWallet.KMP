# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# Optional/JVM-only deps referenced by Apache POI, xmlbeans, log4j, nimbus-jose (never hit on Android)
-dontwarn aQute.bnd.annotation.**
-dontwarn com.google.crypto.tink.subtle.**
-dontwarn java.awt.**
-dontwarn javax.xml.stream.**
-dontwarn net.sf.saxon.**
-dontwarn org.apache.batik.**
-dontwarn org.osgi.framework.**
-dontwarn com.github.javaparser.**
-dontwarn org.apache.tools.ant.**
-dontwarn com.microsoft.schemas.**
-dontwarn org.openxmlformats.schemas.**
-dontwarn org.etsi.uri.**
-dontwarn org.w3.x2000.**
-dontwarn org.apache.maven.**
-dontwarn com.sun.org.apache.xml.internal.resolver.**

# xmlbeans loads POI's OOXML schema types reflectively
-keep class org.apache.xmlbeans.** { *; }
-keep class org.apache.poi.schemas.** { *; }
-keep class org.openxmlformats.schemas.** { *; }
-keep class com.microsoft.schemas.** { *; }
# commons-compress (via POI) optionally references zstd-jni; not used
-dontwarn com.github.luben.zstd.**

# kotlinx-datetime references JVM-only java.time.zone.ZoneRulesProvider
-dontwarn java.time.zone.ZoneRulesProvider
