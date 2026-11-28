# Retrofit & Gson keep rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.examready.app.data.remote.** { *; }
-keep class com.examready.app.domain.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
