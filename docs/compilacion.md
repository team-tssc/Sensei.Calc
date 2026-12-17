# Guía de compilación desde cero

## Requisitos

- JDK 17
- Android SDK con plataforma 35 y build-tools 35.0.0
- Conexión para descargar dependencias de `google()` y `mavenCentral()` la primera vez

## Pasos

```bash
git clone <url-del-repositorio> senseicalc
cd senseicalc
echo "sdk.dir=/ruta/a/tu/Android/sdk" > local.properties
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Notas

- `minSdk 33`, `targetSdk 35`, `compileSdk 35`. La interfaz usa AGSL (`RuntimeShader`), disponible desde Android 13.
- Sin dependencias privativas: solo AndroidX/Compose y JUnit para pruebas. Sin Google Play Services, Firebase, publicidad ni rastreadores.
- Para una versión de publicación firmada, genera tu propia llave y configúrala fuera del repositorio; nunca subas claves al código. En F-Droid, la compilación y firma las hace F-Droid desde este fuente.
