-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

-keepclassmembers class * extends com.google.gson.reflect.TypeToken {
    protected <init>(...);
}
