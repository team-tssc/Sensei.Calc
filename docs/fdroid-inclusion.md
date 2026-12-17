# Solicitud de inclusión en F-Droid (RFP) — texto listo

Pegar en https://gitlab.com/fdroid/rfp/-/issues al crear el issue, sustituyendo la URL del repositorio.

---

**Title:** SenseiCalc

**App name:** SenseiCalc
**Package:** com.sensei.calc2
**Source code:** <URL del repositorio público>
**License:** GPL-3.0
**Author:** TEAM (The Sad Sheep Company)

**Description:**
SenseiCalc is a native Android calculator for insensible fluid losses, aimed at nursing staff. It computes losses per stay segment (weight × temperature-based constant × hours), with Adult, Pediatric and Neonatal modes; in Neonatal mode kilograms and grams are separate sliders (10 g steps) for specific calculations. Constants are only those of the filling guide (0.3 / 0.5 / 0.7 / 1). The values are taken and calculated based on the manual Procedimiento para la Atención Médica en el Proceso de Hospitalización en las Unidades Médicas Hospitalarias de Segundo Nivel, clave 2660-003-056, owned by the Instituto Mexicano del Seguro Social, in its most recent update. Specifically, Anexo 5, dato 41. SenseiCalc is not a product of the Instituto Mexicano del Seguro Social and is not endorsed by it. Result is shown with two decimals in an always-visible floating bar. The UI uses a liquid-glass material (AGSL shaders, SDF refraction, reactive specular).

**Anti-features:** None. No internet permission, no ads, no trackers, no analytics, no Google Play Services, no Firebase. The app collects and transmits no data.

**Build:** Gradle wrapper included, JDK 17, compileSdk/targetSdk 35, minSdk 33 (AGSL RuntimeShader requires Android 13+). Dependencies only from google() and mavenCentral() (AndroidX/Compose, JUnit for tests). Fastlane metadata in `fastlane/metadata/android/en-US/` (fallback) and `es-MX/`. First release is tagged v1.0 (versionName 1.0, versionCode 1); latest release v1.0.1 (versionName 1.0.1, versionCode 2).

**Why it should be included:** Free/libre, privacy-respecting clinical calculation tool with a documented formula source; useful for nursing staff who currently compute insensible losses by hand per segment when temperature changes during a shift.
