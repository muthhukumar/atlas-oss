# The Reader's JavaScript bridge is called by name from the page.
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
