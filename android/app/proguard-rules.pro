# kotlinx.serialization and Room ship their own consumer rules.
# Keep navigation route classes' serializers (type-safe navigation).
-keep,includedescriptorclasses class app.luckysyndrome.ui.**$$serializer { *; }
-keepclassmembers class app.luckysyndrome.ui.** {
    *** Companion;
}
