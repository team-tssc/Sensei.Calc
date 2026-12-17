package com.sensei.calc2

import android.graphics.RuntimeShader
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt

/* ------------------------------------------------------------------ */
/*  AGSL: aurora + superficies SDF de vidrio líquido                   */
/*  Técnica: la aurora se genera en el mismo shader y se refracta     */
/*  matemáticamente desplazando el muestreo según la normal del SDF   */
/*  (gradiente del campo de distancia), con aberración cromática,     */
/*  brillo especular reactivo y fusión smooth-minimum del indicador.    */
/* ------------------------------------------------------------------ */

private const val AURORA_FN = """
// Aurora optimizada: 3 senos y 4 mezclas (antes 6 senos, hash por píxel y 5 mixes).
// Se evalúa UNA vez por píxel en cada superficie; sin aberración con reevaluaciones.
half3 aurora(float2 uv, float t, float alertLevel){
    float w1 = sin(uv.x*2.1 + t*0.35 + sin(uv.y*3.0 - t*0.22)*1.2);
    float w2 = sin(uv.y*2.6 - t*0.28 + sin(uv.x*2.4 + t*0.18)*1.4);
    float w3 = sin((uv.x+uv.y)*1.7 + t*0.20);
    half3 col = half3(0.03,0.10,0.28);
    col = mix(col, half3(0.05,0.35,0.75), smoothstep(-1.0,1.0,w1)*0.85);
    col = mix(col, half3(0.10,0.80,0.95), smoothstep(0.1,1.0,w2)*0.55);
    col = mix(col, half3(0.15,0.90,0.55), smoothstep(0.45,1.0,w3)*0.40);
    col = mix(col, half3(0.80,0.35,0.75), smoothstep(0.55,1.0,w2*w3)*0.30);
    // Alerta por temperatura: febricula ambar; hipertermia ROJO INTENSO
    // (no naranja), con respiracion acelerada: el brillo sube y baja como
    // respirando, mas rapido e intenso conforme sube la alerta.
    half3 amber = half3(0.24,0.08,0.01);
    amber = mix(amber, half3(0.85,0.38,0.03), smoothstep(-1.0,1.0,w1)*0.85);
    amber = mix(amber, half3(1.00,0.62,0.08), smoothstep(0.1,1.0,w2)*0.60);
    half3 red = half3(0.28,0.00,0.00);
    red = mix(red, half3(0.88,0.02,0.02), smoothstep(-1.0,1.0,w1)*0.90);
    red = mix(red, half3(1.00,0.06,0.05), smoothstep(0.1,1.0,w2)*0.65);
    red = mix(red, half3(1.00,0.22,0.16), smoothstep(0.45,1.0,w3)*0.40);
    float hyper = smoothstep(0.55, 0.80, alertLevel);
    half3 warm = mix(amber, red, hyper);
    half3 outCol = mix(col, warm, alertLevel);
    // Respiracion acelerada solo en hipertermia: pulso de brillo ~2.2 Hz
    float breath = 0.5 + 0.5*sin(t*13.8);
    breath = breath*breath;
    outCol *= 1.0 + hyper*(breath*0.55 - 0.18);
    return outCol;
}
float sdRoundBox(float2 p, float2 b, float r){
    float2 q = abs(p) - b + r;
    return length(max(q,0.0)) + min(max(q.x,q.y),0.0) - r;
}
float smin(float a, float b, float k){
    float h = clamp(0.5 + 0.5*(b-a)/k, 0.0, 1.0);
    return mix(b,a,h) - k*h*(1.0-h);
}
"""

private const val BACKGROUND_AGSL = """
uniform float2 resolution;
uniform float time;
uniform float alertLevel;
$AURORA_FN
// Fondo aurora sobrio. Sin burbujas ni gotas decorativas: el liquid glass
// es el material de paneles y controles, no elementos flotantes.
half4 main(float2 fragCoord){
    float2 uv = fragCoord / resolution.y;
    half3 col = aurora(uv, time, alertLevel);
    // Viñeta suave para dar profundidad sin decoración
    float2 c = fragCoord / resolution - 0.5;
    col *= 1.0 - dot(c,c)*0.55;
    return half4(col, 1.0);
}
"""

private const val GLASS_AGSL = """
uniform float2 resolution;
uniform float2 offset;
uniform float2 screen;
uniform float time;
uniform float2 light;
uniform float press;
uniform float radius;
uniform float shape;   // 0 panel, 1 píldora con fusión smooth-minimum, 2 círculo (pulgar)
uniform float morph;
uniform float alertLevel;
$AURORA_FN
float scene(float2 p){
    float2 c = resolution*0.5;
    if(shape > 1.5){
        return length(p-c) - min(resolution.x,resolution.y)*0.5 + 1.5;
    }
    float d = sdRoundBox(p-c, c-1.5, radius);
    if(shape > 0.5){
        float2 dropC = c + float2(-morph*resolution.x*0.55, 0.0);
        float dd = length(p-dropC) - resolution.y*0.42;
        d = smin(d, dd, 34.0);
    }
    return d;
}
half4 main(float2 fragCoord){
    float d = scene(fragCoord);
    float e = 1.6;
    float gx = scene(fragCoord+float2(e,0.0)) - scene(fragCoord-float2(e,0.0));
    float gy = scene(fragCoord+float2(0.0,e)) - scene(fragCoord-float2(0.0,e));
    float2 n = normalize(float2(gx,gy) + 0.0001);
    float inside = smoothstep(1.2, -1.2, d);
    float edge = smoothstep(30.0, 0.0, abs(d));
    float bevel = smoothstep(0.0, -26.0, d) * smoothstep(-64.0, -10.0, d);
    float2 uv = (fragCoord + offset) / screen.y;
    float2 disp = n * (edge*0.060 + bevel*0.020) * (1.0 + press*0.7);
    half3 refr = aurora(uv - disp, time, alertLevel);
    // Aberración cromática barata: tinte por canal según desplazamiento (sin reevaluar)
    refr.r *= 1.0 + disp.x*0.9;
    refr.b *= 1.0 - disp.x*0.9;
    float2 lightDir = normalize(light - (fragCoord+offset)/screen + 0.0001);
    float spec = pow(max(dot(n, lightDir), 0.0), 4.0) * (edge*0.9 + bevel*0.5);
    float fres = pow(1.0 - clamp(-d/46.0, 0.0, 1.0), 2.0);
    half3 col = refr*1.10 + half3(0.09,0.10,0.11);
    col += half3(spec*0.95);
    col += half3(fres*0.28);
    col += half3(press*0.05);
    float hyper = smoothstep(0.55, 0.80, alertLevel);
    float breath = 0.5 + 0.5*sin(time*13.8);
    col += half3(alertLevel*edge*(0.20 + hyper*breath*0.55), alertLevel*edge*0.02, 0.0);
    float alpha = inside * (0.90 + edge*0.10);
    return half4(col, alpha);
}
"""

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge real: el contenido ocupa toda la pantalla, también
        // bajo las barras del sistema y el recorte de cámara.
        try { window.setDecorFitsSystemWindows(false) } catch (e: Throwable) { }
        ocultarBarras()
        setContent { SenseiCalc2() }
    }

    override fun onResume() {
        super.onResume()
        ocultarBarras()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ocultarBarras()
    }

    /** Fullscreen inmersivo: oculta barra de estado y de navegación.
     *  Al deslizar desde el borde aparecen transitorias y se vuelven a ocultar. */
    private fun ocultarBarras() {
        // Defensivo: en algunos OEM (MIUI/HyperOS) tocar insets antes de que
        // la decorView este adjunta puede tronar; se pospone con post y try/catch.
        try {
            window.decorView.post {
                try {
                    window.insetsController?.let { c ->
                        c.systemBarsBehavior =
                            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        c.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    }
                } catch (e: Throwable) { }
            }
        } catch (e: Throwable) { }
    }
}

enum class Modo(val etiqueta: String, val kg: Int, val g: Int, val kgMax: Int, val gMax: Int, val gPaso: Int) {
    ADULTO("Adulto", 70, 0, 150, 950, 50),
    PEDIATRICO("Pediátrico", 20, 0, 60, 990, 10),
    NEONATO("Neonato", 3, 200, 10, 990, 10)
}

@Composable
fun SenseiCalc2() {
    var time by remember { mutableFloatStateOf(0f) }
    // Aurora a ~20 fps: el tiempo solo cambia 20 veces/s, así los shaders
    // no se redibujan a 60 fps. Los springs de toque siguen a 60 fps.
    LaunchedEffect(Unit) {
        var start = -1L
        var last = -100L
        while (isActive) {
            withFrameMillis { frame ->
                if (start < 0) start = frame
                if (frame - last >= 50L) {
                    last = frame
                    time = (frame - start) / 1000f
                }
            }
        }
    }
    var press by remember { mutableFloatStateOf(0f) }
    val pressAnim by animateFloatAsState(
        targetValue = press,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow),
        label = "press"
    )

    var modo by remember { mutableStateOf(Modo.ADULTO) }
    var kg by remember { mutableIntStateOf(Modo.ADULTO.kg) }
    var gramos by remember { mutableIntStateOf(Modo.ADULTO.g) }
    val tramos: SnapshotStateList<Tramo> = remember {
        mutableStateListOf(Tramo(36.5, 7))
    }
    val peso = pesoKg(kg, gramos)
    val total = totalMl(peso, tramos)
    // Alerta visual según la temperatura máxima de los tramos:
    // <=37.5 °C azul/cian (0), 38 °C ámbar (0.55), >=39 °C rojo (1).
    val tempMax = tramos.maxOfOrNull { it.tempC } ?: 36.5
    val alertaObjetivo = alertaDeTemp(tempMax)
    val alerta by animateFloatAsState(
        targetValue = alertaObjetivo,
        animationSpec = tween(durationMillis = 650),
        label = "alerta"
    )
    val acento by animateColorAsState(
        targetValue = colorAlerta(alertaObjetivo),
        animationSpec = tween(durationMillis = 650),
        label = "acento"
    )
    Box(Modifier.fillMaxSize()) {
        // Fondo aurora sobrio, sin burbujas decorativas
        val bgShader = remember { try { RuntimeShader(BACKGROUND_AGSL) } catch (e: Throwable) { null } }
        val bgBrush = remember(bgShader) { bgShader?.let { ShaderBrush(it) } }
        Canvas(Modifier.fillMaxSize()) {
            if (bgShader == null || bgBrush == null) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0B2A4A), Color(0xFF0E4D6E), Color(0xFF123A6D))))
                return@Canvas
            }
            // Fondo a media resolución escalado x2: 1/4 de píxeles de shader
            val w = size.width / 2f
            val h = size.height / 2f
            bgShader.setFloatUniform("resolution", w, h)
            bgShader.setFloatUniform("time", time)
            bgShader.setFloatUniform("alertLevel", alerta)
            withTransform({ scale(2f, 2f, Offset.Zero) }) {
                drawRect(bgBrush, size = androidx.compose.ui.geometry.Size(w, h))
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(ComposeWindowInsets.displayCutout)
                .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Encabezado: solo logo + Sensei.Calc 2 / Pérdidas Insensibles
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF1B6FD1), Color(0xFF0B2A4A)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = "Logo SenseiCalc",
                            modifier = Modifier.size(52.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Sensei.Calc 2",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White
                    )
                }
                Text("Pérdidas Insensibles", color = Color(0xCCFFFFFF), fontSize = 15.sp)
            }

            // Panel paciente
            GlassPanel(time = { time }, press = { pressAnim }, alerta = { alerta }) {
                SectionTitle("Paciente", acento)
                ModeSelector(
                    modo = modo,
                    time = { time },
                    press = { pressAnim },
                    onPressChange = { press = it },
                    onSelect = { m ->
                        modo = m; kg = m.kg; gramos = m.g
                    }
                )
                Spacer(Modifier.height(10.dp))
                val neonato = modo == Modo.NEONATO
                SliderRow(
                    etiqueta = if (neonato) "Kilogramos" else "Peso · kilogramos",
                    valorTexto = "$kg kg",
                    value = kg.toFloat(),
                    range = 0f..modo.kgMax.toFloat(),
                    step = 1f,
                    grande = neonato,
                    time = { time }, press = { pressAnim }, alerta = { alerta },
                    onPressChange = { press = it },
                    onTouch = {}
                ) { kg = it.roundToInt() }
                SliderRow(
                    etiqueta = if (neonato) "Gramos (paso 10 g)" else "Peso · gramos",
                    valorTexto = "$gramos g",
                    value = gramos.toFloat(),
                    range = 0f..modo.gMax.toFloat(),
                    step = modo.gPaso.toFloat(),
                    grande = neonato,
                    time = { time }, press = { pressAnim }, alerta = { alerta },
                    onPressChange = { press = it },
                    onTouch = {}
                ) { gramos = it.roundToInt() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x8C000E24))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "PESO TOTAL",
                        color = Color(0xE6FFFFFF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 2.sp
                    )
                    Text(
                        "${String.format(java.util.Locale.US, "%.3f", peso)} kg",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 3f), 8f))
                    )
                }
            }

            // Tramos
            GlassPanel(time = { time }, press = { pressAnim }, alerta = { alerta }) {
                SectionTitle("Tramos del turno", acento)
                tramos.forEachIndexed { i, t ->
                    val c = constanteGuia(t.tempC)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tramo ${i + 1}", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "${c.nombre} · ${c.valor} · ${fmtMl(t.ml(peso))} ml",
                            color = if (t.tempC > 38.0) Color.White else Color(0xFF08304F),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Brush.verticalGradient(coloresChip(t.tempC)))
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                        if (tramos.size > 1) {
                            Text(
                                "×",
                                color = Color.White,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xD9FF5A5A))
                                    .clickable { tramos.removeAt(i) }
                            )
                        }
                    }
                    SliderRow(
                        etiqueta = "Temperatura",
                        valorTexto = "${String.format(java.util.Locale.US, "%.1f", t.tempC)} °C",
                        value = t.tempC.toFloat(),
                        range = 34f..42f,
                        step = 0.1f,
                        grande = false,
                        time = { time }, press = { pressAnim }, alerta = { alerta },
                        relleno = listOf(Color(0xFF7EE8FA), colorAlerta(alertaDeTemp(t.tempC))),
                        destacado = true,
                        valorColor = colorAlerta(alertaDeTemp(t.tempC)),
                        onPressChange = { press = it },
                        onTouch = {}
                    ) { v -> tramos[i] = t.copy(tempC = (v * 10).roundToInt() / 10.0) }
                    SliderRow(
                        etiqueta = "Horas",
                        valorTexto = "${t.horas} h",
                        value = t.horas.toFloat(),
                        range = 1f..12f,
                        step = 1f,
                        grande = false,
                        time = { time }, press = { pressAnim }, alerta = { alerta },
                        onPressChange = { press = it },
                        onTouch = {}
                    ) { v -> tramos[i] = t.copy(horas = v.roundToInt()) }
                    if (i < tramos.lastIndex) Spacer(Modifier.height(14.dp))
                }
                Spacer(Modifier.height(8.dp))
                GlassButton(
                    texto = "＋ Agregar tramo",
                    time = { time }, press = { pressAnim }, alerta = { alerta },
                    onPressChange = { press = it }
                ) { tramos.add(Tramo(36.5, 7)) }
            }

            // Constantes guía
            GlassPanel(time = { time }, press = { pressAnim }, alerta = { alerta }) {
                SectionTitle("Constantes · Guía de llenado", acento)
                listOf(
                    "Hipotermia · menor de 36 °C" to "0.3",
                    "Normotermia · 36 a 37.5 °C" to "0.5",
                    "Febrícula · 37.6 a 38 °C" to "0.7",
                    "Hipertermia · mayor de 38 °C" to "1"
                ).forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, color = Color(0xD9FFFFFF), fontSize = 15.sp)
                        Text(v, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
                Text(
                    "Fórmula: peso × constante según temperatura corporal × número de horas calculadas. " +
                        "Anexo 5, dato 41, del Procedimiento para la Atención Médica en el Proceso de " +
                        "Hospitalización en las Unidades Médicas Hospitalarias de Segundo Nivel, clave 2660-003-056.",
                    color = Color(0xC7FFFFFF),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Text(
                "SenseiCalc · Autor: TEAM · The Sad Sheep Company",
                color = Color(0xA6FFFFFF),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Barra fija: el total siempre visible sin deslizar
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .liquidGlass({ time }, { pressAnim }, { alerta }, radiusDp = 24f)
                // Fondo oscuro opaco: contraste garantizado del resultado en
                // normal, febrícula e hipertermia roja respirando.
                .background(Color(0xE6120A14), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "PÉRDIDAS INSENSIBLES",
                    color = acento,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "${String.format(java.util.Locale.US, "%.3f", peso)} kg · ${tramos.size} tramo(s)",
                    color = Color(0xD9FFFFFF),
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            // Una sola fila siempre: la fuente se auto-escala según la longitud
            // (p. ej. "1509.75 ml" y valores mayores no parten "ml" abajo).
            val resultado = "${fmtMl(total)} ml"
            Text(
                resultado,
                color = Color.White,
                fontSize = when {
                    resultado.length <= 8 -> 42.sp
                    resultado.length <= 10 -> 34.sp
                    resultado.length <= 12 -> 28.sp
                    else -> 24.sp
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)),
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/** Nivel de alerta 0..1 de una temperatura: normotermia 0, febrícula ámbar, hipertermia rojo. */
private fun alertaDeTemp(tempC: Double): Float = when {
    tempC <= 37.5 -> 0f
    // Febricula: ambar hasta 0.55
    tempC <= 38.0 -> ((tempC - 37.5) / 0.5 * 0.55).toFloat()
    // Hipertermia: salta a rojo intenso (0.80) y llega a 1 a los 39 C
    else -> (0.80 + (tempC - 38.0).coerceAtMost(1.0) * 0.20).toFloat()
}

/** Acento según alerta: cian -> ámbar -> rojo, interpolado. */
private fun colorAlerta(alerta: Float): Color {
    val cian = Color(0xFF7EE8FA)
    val ambar = Color(0xFFFFB020)
    val rojo = Color(0xFFFF0A0A)
    return if (alerta <= 0.55f) {
        androidx.compose.ui.graphics.lerp(cian, ambar, alerta / 0.55f)
    } else {
        androidx.compose.ui.graphics.lerp(ambar, rojo, (alerta - 0.55f) / 0.45f)
    }
}

/** Degradado de la píldora del tramo según su temperatura. */
private fun coloresChip(tempC: Double): List<Color> = when {
    tempC <= 37.5 -> listOf(Color.White, Color(0xFFAEE6FF))
    tempC <= 38.0 -> listOf(Color(0xFFFFE3A3), Color(0xFFFFB020))
    else -> listOf(Color(0xFFFF2A1A), Color(0xFFC40000))
}

@Composable
private fun SectionTitle(texto: String, acento: Color = Color(0xFF7EE8FA)) {
    Text(
        texto.uppercase(),
        color = acento,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

/** Superficie de vidrio líquido: shader AGSL SDF con refracción y especular. */
@Composable
private fun Modifier.liquidGlass(
    time: () -> Float,
    press: () -> Float,
    alerta: () -> Float = { 0f },
    radiusDp: Float = 26f,
    shape: Float = 0f,
    morph: () -> Float = { 0f }
): Modifier {
    val shader = remember { try { RuntimeShader(GLASS_AGSL) } catch (e: Throwable) { null } }
    val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
    var offsetInWindow by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    return this
        .onGloballyPositioned { val p = it.positionInWindow(); if (p != offsetInWindow) offsetInWindow = p }
        .drawWithContentCompat { size, screenW, screenH ->
            if (shader == null || brush == null) {
                drawRect(Color(0x4D7EE8FA))
                drawContent()
                return@drawWithContentCompat
            }
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("offset", offsetInWindow.x, offsetInWindow.y)
            shader.setFloatUniform("screen", screenW, screenH)
            shader.setFloatUniform("time", time())
            // Luz especular que orbita y reacciona a la presión
            val t = time()
            shader.setFloatUniform(
                "light",
                0.5f + 0.38f * kotlin.math.sin(t * 0.45f),
                0.22f + 0.16f * kotlin.math.cos(t * 0.38f)
            )
            shader.setFloatUniform("press", press())
            shader.setFloatUniform("radius", radiusDp * density.density)
            shader.setFloatUniform("shape", shape)
            shader.setFloatUniform("morph", morph())
            shader.setFloatUniform("alertLevel", alerta())
            drawRect(brush)
            drawContent()
        }
}

// drawWithContent con tamaño de pantalla aproximado por el tamaño del lienzo raíz
private fun Modifier.drawWithContentCompat(
    block: androidx.compose.ui.graphics.drawscope.ContentDrawScope.(
        androidx.compose.ui.geometry.Size, Float, Float
    ) -> Unit
): Modifier = this.drawWithContent {
    block(size, 1080f, 2200f)
}

@Composable
private fun GlassPanel(
    time: () -> Float,
    press: () -> Float,
    alerta: () -> Float = { 0f },
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .liquidGlass(time, press, alerta, radiusDp = 26f)
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun GlassButton(
    texto: String,
    time: () -> Float,
    press: () -> Float,
    alerta: () -> Float = { 0f },
    onPressChange: (Float) -> Unit,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) { onPressChange(if (pressed) 1f else 0f) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMediumLow),
        label = "btnScale"
    )
    val squash by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "btnSquash"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = squash }
            .liquidGlass(time, press, alerta, radiusDp = 26f, shape = 1f)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun ModeSelector(
    modo: Modo,
    time: () -> Float,
    press: () -> Float,
    alerta: () -> Float = { 0f },
    onPressChange: (Float) -> Unit,
    onSelect: (Modo) -> Unit
) {
    val modos = Modo.entries
    val target = modos.indexOf(modo).toFloat()
    val pos by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "modePos"
    )
    // morph: cuánto se estira/fusiona el indicador mientras viaja
    val morph = (target - pos).coerceIn(-1f, 1f)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x57041E40))
            .padding(5.dp)
    ) {
        val segW = maxWidth / modos.size
        Box(
            Modifier
                .offset(x = segW * pos)
                .width(segW)
                .fillMaxHeight()
                .graphicsLayer {
                    // deformación elástica al viajar: se estira como líquido
                    scaleX = 1f + abs(morph) * 0.35f
                    scaleY = 1f - abs(morph) * 0.18f
                }
                .liquidGlass(time, press, alerta, radiusDp = 14f, shape = 1f, morph = { morph })
        )
        Row(Modifier.fillMaxSize()) {
            modos.forEach { m ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            onPressChange(1f)
                            onSelect(m)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        m.etiqueta,
                        color = if (m == modo) Color.White else Color(0xBFFFFFFF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
    LaunchedEffect(modo) {
        kotlinx.coroutines.delay(260)
        onPressChange(0f)
    }
}

@Composable
private fun SliderRow(
    etiqueta: String,
    valorTexto: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    grande: Boolean,
    time: () -> Float,
    press: () -> Float,
    alerta: () -> Float = { 0f },
    relleno: List<Color> = listOf(Color(0xFF7EE8FA), Color(0xFF43E97B)),
    destacado: Boolean = false,
    valorColor: Color = Color.White,
    onPressChange: (Float) -> Unit,
    onTouch: (Offset) -> Unit,
    onChange: (Float) -> Unit
) {
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging) 1.45f else 1f,
        animationSpec = spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMediumLow),
        label = "thumb"
    )
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val valorRef = rememberUpdatedState(value)
    val fracRef = rememberUpdatedState(frac)
    fun valorActual(): Float = valorRef.value
    fun fracActual(): Float = fracRef.value
    fun stepPx(): Float = 24f
    Row(
        Modifier.fillMaxWidth().padding(top = if (grande) 12.dp else 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            etiqueta,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (grande || destacado) 17.sp else 15.sp,
            style = TextStyle(shadow = Shadow(Color(0xB3000000), Offset(0f, 2f), 6f))
        )
        Text(
            valorTexto,
            color = valorColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = when {
                destacado -> 34.sp
                grande -> 28.sp
                else -> 24.sp
            },
            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 3f), 8f)),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x8C000E24))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(if (grande) 52.dp else 44.dp)
            .pointerInput(range, step) {
                // Toque proporcional: avanza hacia el punto tocado con la
                // misma ganancia del arrastre (0.85), sin brincar de golpe
                // hasta el dedo y con snap discreto al paso.
                detectTapGestures(
                    onPress = { off ->
                        dragging = true; onPressChange(1f)
                        val thumbX = fracActual() * size.width
                        val dx = off.x - thumbX
                        if (kotlin.math.abs(dx) > stepPx()) {
                            val span = range.endInclusive - range.start
                            val raw = valorActual() + (dx / size.width) * span * 0.85f
                            val snapped = (raw / step).roundToInt() * step
                            onChange(snapped.coerceIn(range.start, range.endInclusive))
                        }
                        tryAwaitRelease()
                        dragging = false; onPressChange(0f)
                    }
                )
            }
            .pointerInput(range, step) {
                // Arrastre RELATIVO con ganancia 0.85: recorrer todo el rango
                // es un arrastre normal de poco mas de un ancho de riel, sin
                // la lentitud de la ganancia 0.32 anterior. El snap discreto
                // al paso permite dejar la cifra exacta.
                var startValue = 0f
                var accumPx = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true; onPressChange(1f)
                        startValue = valorActual()
                        accumPx = 0f
                    },
                    onDragEnd = { dragging = false; onPressChange(0f) },
                    onDragCancel = { dragging = false; onPressChange(0f) }
                ) { change, dragAmount ->
                    change.consume()
                    accumPx += dragAmount
                    val span = range.endInclusive - range.start
                    val raw = startValue + (accumPx / size.width) * span * 0.85f
                    val snapped = (raw / step).roundToInt() * step
                    onChange(snapped.coerceIn(range.start, range.endInclusive))
                    onTouch(Offset(fracActual(), 0.5f))
                }
            }
    ) {
        // Riel sin shader (gradiente): quita una superficie AGSL por slider
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(if (grande) 16.dp else 12.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x59FFFFFF), Color(0x2EFFFFFF), Color(0x1A7EE8FA))
                    )
                )
        )
        // Relleno
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(frac)
                .height(if (grande) 16.dp else 12.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(relleno)
                )
        )
        // Pulgar circular de vidrio líquido que se deforma con resorte
        val thumbSize = if (grande) 40.dp else 34.dp
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (maxWidth - thumbSize) * frac)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = 2f - thumbScale.coerceAtMost(1.45f)
                }
                .liquidGlass(time, press, alerta, radiusDp = 20f, shape = 2f)
        )
    }
}
