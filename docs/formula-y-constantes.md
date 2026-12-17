# Fórmula y constantes

## Fórmula

Pérdidas insensibles por tramo:

`PI (ml) = peso (kg) × constante según temperatura corporal × número de horas calculadas`

Si la temperatura cambia durante la estancia, se parte por horas en cada condición térmica y se suman los tramos:

`PI total = (peso × constante₁ × horas₁) + (peso × constante₂ × horas₂) + …`

Las horas de fiebre se cuentan desde la hora de signos vitales en que se registró por primera vez la temperatura alta, si no se conoce el inicio exacto.

## Constantes (guía de llenado)

| Condición | Temperatura | Constante |
|---|---|---|
| Hipotermia | < 36 °C | 0.3 |
| Normotermia | 36–37.5 °C | 0.5 |
| Febrícula | 37.6–38 °C | 0.7 |
| Hipertermia | > 38 °C | 1 |

SenseiCalc usa únicamente estas constantes. No mezcla el método de añadir mililitros por hora de fiebre que describe parte de la literatura; son métodos distintos y no deben combinarse.

## Fuente

Los valores son tomados y calculados en base al manual Procedimiento para la Atención Médica en el Proceso de Hospitalización en las Unidades Médicas Hospitalarias de Segundo Nivel, clave 2660-003-056, propiedad del Instituto Mexicano del Seguro Social, en su más reciente actualización. Específicamente, Anexo 5, dato 41 "Pérdidas insensibles": peso × constante según temperatura corporal × número de horas calculadas. SenseiCalc no es un producto del Instituto Mexicano del Seguro Social ni está avalado por él.

Nota: el Anexo 5 dice "número de horas calculadas"; la frase literal "por hora" aparece en la literatura (por ejemplo Vélez-Páez et al. 2022; Ocronos 2022), donde la fórmula basal común es 0.5 ml/kg/h. Matemáticamente es el mismo cálculo por hora.

## Ejemplos verificados

- 57 kg × 0.5 × 7 h = **199.50 ml**
- 70 kg: 36.8 °C × 2 h = 70.00 ml; 38.4 °C × 5 h = 350.00 ml; total **420.00 ml**
- Neonato 3.200 kg, 36.5 °C, 7 h: 3.2 × 0.5 × 7 = **11.20 ml**
