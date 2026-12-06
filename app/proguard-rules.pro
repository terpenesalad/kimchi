# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class app.kimchi.data.** {
    *** Companion;
}
-keepclasseswithmembers class app.kimchi.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.kimchi.data.**$$serializer { *; }
