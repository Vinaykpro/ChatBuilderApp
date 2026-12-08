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
-dontwarn javax.annotation.Nullable

# Google API Client & Google Drive API ProGuard Rules to prevent InstantiationException
-keepattributes Signature,RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * extends com.google.api.client.util.GenericData {
    <fields>;
    <methods>;
}
-keepclassmembers class * {
    @com.google.api.client.util.Key <fields>;
    @com.google.api.client.util.Key <methods>;
}
-keep class com.google.api.client.** { *; }
-keep class com.google.apis.** { *; }
-keep class com.google.api.services.drive.** { *; }
-keep class com.google.api.client.googleapis.** { *; }
-keep class com.google.api.client.http.** { *; }
-keep class com.google.api.client.json.** { *; }
-keep class com.google.api.client.extensions.android.** { *; }
-keep class com.google.api.client.util.** { *; }

-keepclassmembers class * extends com.google.api.client.util.GenericData {
    <init>(...);
    <fields>;
    <methods>;
}

# Gson & JSON Factory
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.google.api.client.json.gson.** { *; }
-keep class com.google.gson.** { *; }

-dontwarn com.google.api.client.util.escape.**
-dontwarn com.google.api.client.util.pem.**
-dontwarn org.apache.http.**
-dontwarn com.google.api.services.drive.**
