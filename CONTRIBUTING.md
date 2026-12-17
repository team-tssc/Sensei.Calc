# Contribuir a SenseiCalc

Gracias por tu interés. SenseiCalc es software libre bajo GPL-3.0, de TEAM / The Sad Sheep Company.

## Antes de proponer cambios

- La fórmula y las constantes son las de la guía de llenado (0.3 / 0.5 / 0.7 / 1). No se cambian sin fuente documental citada.
- Nada de dependencias privativas, publicidad, rastreadores, Firebase ni Google Play Services. La app funciona sin internet y no recoge datos; así debe seguir.
- Cambios visuales: la interfaz es liquid glass (material de superficies con refracción y especular), sin motivos decorativos ajenos a la función.

## Flujo

1. Haz fork del repositorio y crea una rama descriptiva.
2. Compila y pasa las pruebas: `./gradlew testDebugUnitTest assembleDebug`.
3. Si cambias el cálculo, añade o actualiza pruebas unitarias con el ejemplo numérico.
4. Abre la solicitud de fusión describiendo qué cambia y por qué, en español si puedes.

## Reportar errores

Incluye versión de la app, modelo de teléfono, versión de Android, pasos para reproducir y, si es de cálculo, peso, temperatura y horas usados con el resultado esperado.
