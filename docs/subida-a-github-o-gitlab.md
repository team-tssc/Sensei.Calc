# Subida a GitHub o GitLab y solicitud en F-Droid

El ZIP no lleva `.git`, así que el tag `v1.0` no viaja dentro: se crea en la
página del repositorio después de subir los archivos. Sigue este orden.

## 1. Crear el repositorio vacío

- GitHub: https://github.com/new — nombre sugerido `senseicalc`, **Public**,
  y **sin** marcar README, .gitignore ni licencia (el ZIP ya los trae; si la
  página los crea, la subida choca).
- GitLab: https://gitlab.com/projects/new — igual: público y vacío.

## 2. Subir el contenido, no la carpeta

Descomprime el ZIP y sube **todo lo que está dentro** de `senseicalc-fdroid/`,
de modo que en la raíz del repositorio queden `README.md`, `LICENSE`,
`app/`, `fastlane/`, `docs/` y demás. Si subes la carpeta completa, todo
queda un nivel adentro y F-Droid no encuentra los metadatos ni el proyecto.

Ojo con `.gitignore`: es archivo oculto y algunos selectores de archivos del
teléfono no lo muestran. Si no se sube no pasa nada grave, pero súbelo si
puedes.

## 3. Crear el tag v1.0

F-Droid detecta cada versión por su tag, así que este paso no es opcional.

- GitHub: en el repositorio, **Releases → Draft a new release → Choose a tag**,
  escribe `v1.0`, elige **Create new tag: v1.0 on publish**, título
  `SenseiCalc 1.0` y **Publish release**.
- GitLab: **Code → Tags → New tag**, nombre `v1.0`, crear desde `main`.

## 4. Antes de enviar: capturas reales

Las capturas de `fastlane/metadata/android/*/images/phoneScreenshots/` son
generadas del diseño. Reemplázalas por capturas reales de tu Redmi con los
mismos nombres (`1.png`, `2.png`) en `en-US` y en `es-MX`, y vuelve a crear
el tag si ya lo habías creado (borra el tag y la release y repite el paso 3),
para que el tag apunte al contenido final.

## 5. Solicitud de inclusión en F-Droid

Abre el issue en https://gitlab.com/fdroid/rfp/-/issues y pega el texto de
[fdroid-inclusion.md](fdroid-inclusion.md), sustituyendo la URL del
repositorio. La revisión es de voluntarios y puede tardar semanas; F-Droid
compila y firma la app desde este código.
