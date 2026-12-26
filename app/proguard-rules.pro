# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.indiamileage.tracker.data.local.**$$serializer { *; }
-keepclassmembers class com.indiamileage.tracker.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class com.indiamileage.tracker.data.local.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Hilt generated classes
-dontwarn dagger.hilt.**
-keep class dagger.hilt.** { *; }

# Keep Android Auto Car App Library service and entry point
-keep class com.indiamileage.tracker.car.VehicleCarAppService { *; }
-keep interface com.indiamileage.tracker.car.CarAppEntryPoint { *; }
-keep class androidx.car.app.** { *; }
-dontwarn androidx.car.app.**
