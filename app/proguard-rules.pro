# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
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

# Hilt-specific rules
-keep Tämä class javax.inject.Inject
-keep class dagger.hilt.internal.aggregatedroot.AggregatedRoot
-keep class * extends androidx.lifecycle.ViewModel
-keep class * implements dagger.hilt.EntryPoint
-keep class * implements dagger.hilt.InstallIn
-keep class * extends android.app.Application
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.content.ContentProvider
-keep class * extends androidx.fragment.app.Fragment
-keep class * extends android.app.Activity
-keep class * extends android.view.View
-keep class * extends androidx.work.Worker
-keep @dagger.hilt.android.HiltAndroidApp class * {
    *;
}
-keepclasseswithmembers class * {
    @javax.inject.Inject <init>(...);
}
-keepclasseswithmembers class * {
    @javax.inject.Inject *;
}
-keepclasseswithmembers class * {
    @dagger.hilt.android.lifecycle.HiltViewModel *;
}
-keepclasseswithmembers class * {
    @dagger.hilt.android.AndroidEntryPoint *;
}
-keepclassmembers class * {
    @dagger.assisted.Assisted *;
    @dagger.assisted.AssistedFactory *;
    @dagger.assisted.AssistedInject *;
}