# Keep Kotlinx Serialization models used in Room JSON columns
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class hu.revjog.game.engine.model.** {
    *** Companion;
}
-keepclasseswithmembers class hu.revjog.game.engine.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class hu.revjog.game.data.db.** { *; }
