# Add project specific ProGuard rules here.
# https://developer.android.com/build/shrink-code

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep,includedescriptorclasses class com.trainingsapp.app.**$$serializer { *; }
-keepclassmembers class com.trainingsapp.app.** {
    *** Companion;
}
-keep class com.trainingsapp.app.data.backup.** { *; }
-keep class com.trainingsapp.app.core.navigation.AppRoute** { *; }
-keep class com.trainingsapp.app.domain.katalog.KatalogEintrag { *; }
-keep class com.trainingsapp.app.domain.nutrition.KatalogLebensmittel { *; }
