# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class design.tyncherov.uxtrainer.core.model.**$$serializer { *; }
-keepclassmembers class design.tyncherov.uxtrainer.core.model.** {
    *** Companion;
}
