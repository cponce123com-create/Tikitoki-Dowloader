# NewPipe usa modelos y extractores cargados dinámicamente.
-keep class org.schabi.newpipe.extractor.** { *; }

# youtubedl-android y FFmpeg cargan componentes nativos y se comunican con procesos externos.
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }

# Room utiliza implementaciones generadas y acceso reflexivo a la base de datos.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class **_Impl { *; }
-keep class androidx.room.** { *; }

# Media3 descubre componentes y servicios de reproducción a través de sus APIs.
-keep class androidx.media3.** { *; }

# Coil descubre decodificadores y componentes registrados por la aplicación.
-keep class coil.** { *; }

# Android proporciona org.json; conserva nombres usados al procesar metadatos.
-keep class org.json.** { *; }

# Rhino incluye una conversión opcional de JavaBeans no disponible en Android.
# Debe verificarse en dispositivo que los extractores usados no requieran esa ruta.
-dontwarn java.beans.**

# getInfo usa Jackson y tipos genéricos en la versión minificada.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class com.fasterxml.jackson.** { *; }

# Clases opcionales que Rhino y Jackson mencionan y que Android no incluye. Sin estas reglas
# R8 detiene la compilación de la release.
-dontwarn javax.script.**
-dontwarn org.w3c.dom.bootstrap.**
