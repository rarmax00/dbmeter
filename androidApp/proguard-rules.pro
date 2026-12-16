-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Kotlinx Serialization (захист @Serializable моделей, серіалізаторів та enum-ів)
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class com.example.dbmeter.**$$serializer { *; }
-keepclassmembers class com.example.dbmeter.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.dbmeter.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers enum com.example.dbmeter.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
