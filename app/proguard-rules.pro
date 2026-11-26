# kotlinx.serialization: keep generated serializers for backup models.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class app.pwrflow.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
