# SenseiCalc

Calculadora de pérdidas insensibles para personal de enfermería. Aplicación Android nativa (Kotlin + Jetpack Compose), sin internet, sin anuncios, sin rastreadores y sin recogida de datos.

**Autor:** TEAM · **Organización:** The Sad Sheep Company · **Licencia:** GPL-3.0

## Qué hace

Calcula las pérdidas insensibles por tramos de estancia: cada tramo tiene su temperatura y sus horas, y el resultado es la suma de todos los tramos, con dos decimales.

`PI = peso (kg) × constante según temperatura × horas`, sumado por tramo.

## Constantes

Únicamente las de la guía de llenado:

| Condición | Temperatura | Constante |
|---|---|---|
| Hipotermia | < 36 °C | 0.3 |
| Normotermia | 36–37.5 °C | 0.5 |
| Febrícula | 37.6–38 °C | 0.7 |
| Hipertermia | > 38 °C | 1 |

Los valores son tomados y calculados en base al manual Procedimiento para la Atención Médica en el Proceso de Hospitalización en las Unidades Médicas Hospitalarias de Segundo Nivel, clave 2660-003-056, propiedad del Instituto Mexicano del Seguro Social, en su más reciente actualización. Específicamente, Anexo 5, dato 41. SenseiCalc no es un producto del Instituto Mexicano del Seguro Social ni está avalado por él. Detalle en [docs/formula-y-constantes.md](docs/formula-y-constantes.md).

## Modos

- **Adulto** y **Pediátrico**: peso en kilogramos y gramos.
- **Neonato**: kilogramos y gramos en dos barras separadas (gramos en pasos de 10 g), para un cálculo específico.

Por defecto: un solo tramo, 36.5 °C, 7 horas; máximo 12 horas por tramo. Se pueden añadir tramos cuando la temperatura cambia durante la estancia.

## Aviso

SenseiCalc es una herramienta de cálculo. No sustituye el criterio clínico ni las indicaciones del servicio donde se utilice. Verifique siempre el resultado antes de registrarlo.

## Compilar

Requiere JDK 17 y Android SDK 35. Ver [docs/compilacion.md](docs/compilacion.md).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Documentación

- [Guía de uso](docs/guia-de-uso.md)
- [Fórmula y constantes](docs/formula-y-constantes.md)
- [Guía de compilación](docs/compilacion.md)
- [Privacidad](PRIVACY.md) · [Seguridad](SECURITY.md) · [Contribuir](CONTRIBUTING.md) · [Cambios](CHANGELOG.md)
- [Solicitud de inclusión en F-Droid](docs/fdroid-inclusion.md)
- [Subida a GitHub o GitLab y tag v1.0](docs/subida-a-github-o-gitlab.md)

## Licencia

GPL-3.0. Ver [LICENSE](LICENSE). Autoría: TEAM, The Sad Sheep Company. Ver [NOTICE](NOTICE).
