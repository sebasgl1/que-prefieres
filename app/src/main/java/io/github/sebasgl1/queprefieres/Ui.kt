package io.github.sebasgl1.queprefieres

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Página con contenido que se desliza, título opcional y botones fijos abajo. */
@Composable
fun Page(title: String? = null, onBack: (() -> Unit)? = null, bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (title != null) Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconAction(R.drawable.i_atras, "Volver", "volver", onClick = onBack)
            Text(title, Modifier.padding(start = 6.dp), fontSize = 28.sp, lineHeight = 32.sp, fontFamily = Display, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            content = content,
        )
        if (bottom != null) Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), content = bottom)
    }
}

@Composable
fun BigButton(text: String, tag: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Ink, content: Color = OnInk, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 58.dp).testTag(tag),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = content, disabledContainerColor = Shade, disabledContentColor = InkSoft),
    ) { Text(text, fontSize = 20.sp, fontFamily = Display, textAlign = TextAlign.Center) }
}

@Composable
fun GhostButton(text: String, tag: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag),
        shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, if (enabled) Ink else Shade), contentPadding = PaddingValues(horizontal = 10.dp),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) Ink else InkSoft, textAlign = TextAlign.Center) }
}

@Composable
fun SectionTitle(text: String) =
    Text(text, fontSize = 20.sp, fontFamily = Display, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))

@Composable
fun Soft(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, size: Int = 15) =
    Text(text, color = InkSoft, fontSize = size.sp, lineHeight = (size + 5).sp, textAlign = align, modifier = modifier)

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(Paper, RoundedCornerShape(18.dp)).padding(16.dp), content = content)
}

/** Ícono dibujado para la app, del color que se pida (los emojis cambian según el celular). */
@Composable
fun Icono(@DrawableRes res: Int, color: Color = Ink, size: Int = 22, modifier: Modifier = Modifier) {
    Image(painterResource(res), contentDescription = null, modifier = modifier.size(size.dp), colorFilter = ColorFilter.tint(color))
}

fun categoryIcon(cat: String): Int = when (cat) {
    "Divertidas" -> R.drawable.i_sonrisa
    "Difíciles" -> R.drawable.i_duda
    "Asquerosas" -> R.drawable.i_arana
    "Superpoderes" -> R.drawable.i_rayo
    "Plata y trabajo" -> R.drawable.i_plata
    "Comida" -> R.drawable.i_cubiertos
    "Tecnología" -> R.drawable.i_celular
    "Colombianas" -> R.drawable.i_pin
    "Picante" -> R.drawable.i_fuego
    else -> R.drawable.i_lapiz
}

fun signIcon(s: Sign): Int = when (s) {
    Sign.ARIES -> R.drawable.i_s_aries
    Sign.TAURO -> R.drawable.i_s_tauro
    Sign.GEMINIS -> R.drawable.i_s_geminis
    Sign.CANCER -> R.drawable.i_s_cancer
    Sign.LEO -> R.drawable.i_s_leo
    Sign.VIRGO -> R.drawable.i_s_virgo
    Sign.LIBRA -> R.drawable.i_s_libra
    Sign.ESCORPIO -> R.drawable.i_s_escorpio
    Sign.SAGITARIO -> R.drawable.i_s_sagitario
    Sign.CAPRICORNIO -> R.drawable.i_s_capricornio
    Sign.ACUARIO -> R.drawable.i_s_acuario
    Sign.PISCIS -> R.drawable.i_s_piscis
}

@Composable
fun Chip(text: String, selected: Boolean, tag: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val tint = if (selected) OnInk else Ink
    Row(
        modifier.padding(end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Ink else Shade)
            .clickable(onClick = onClick).semantics { this.selected = selected }.testTag(tag).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icono(icon, tint, 20)
        Text(text, Modifier.padding(start = if (icon != null) 8.dp else 0.dp), color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
    }
}

/** Botón pequeño con solo un ícono. */
@Composable
fun IconAction(@DrawableRes icon: Int, desc: String, tag: String, enabled: Boolean = true, color: Color = Ink, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = desc }.testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Icono(icon, if (enabled) color else InkSoft.copy(alpha = 0.3f)) }
}

@Composable
fun SwitchRow(title: String, desc: String, checked: Boolean, tag: String, @DrawableRes icon: Int, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Paper, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icono(icon, size = 24)
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(title, fontSize = 16.sp)
            if (desc.isNotEmpty()) Soft(desc, Modifier.padding(top = 2.dp), size = 13)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = title }.testTag(tag))
    }
}

@Composable
fun Field(value: String, hint: String, tag: String, modifier: Modifier = Modifier, max: Int, singleLine: Boolean = true, onDone: (() -> Unit)? = null, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.take(max)) }, singleLine = singleLine, placeholder = { Text(hint) },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            capitalization = if (singleLine) androidx.compose.ui.text.input.KeyboardCapitalization.Words else androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
            imeAction = if (onDone != null) androidx.compose.ui.text.input.ImeAction.Next else androidx.compose.ui.text.input.ImeAction.Default,
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = { onDone?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, focusedBorderColor = Ink, unfocusedBorderColor = Shade),
        shape = RoundedCornerShape(16.dp), modifier = modifier.testTag(tag),
    )
}

/** Al salir de una pantalla con campo de texto, cierra el teclado para que no tape los botones. */
@Composable
fun HideKeyboardOnExit() {
    val kb = LocalSoftwareKeyboardController.current
    DisposableEffect(Unit) { onDispose { kb?.hide() } }
}

/** Ficha redonda de una persona; [label] sale de [badgeLabels]. */
@Composable
fun Badge(label: String, color: Int, size: Int = 34, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size.dp).background(White, CircleShape).padding((size / 17).dp).background(PlayerColors[color.mod(PlayerColors.size)], CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = White, fontWeight = FontWeight.Bold, fontSize = (size * if (label.length > 1) 0.36f else 0.44f).sp, maxLines = 1) }
}

/**
 * Duda, la "o" de ¿Qué prefieres?: no se decide y mira un ojo para cada lado. Con [look] mira hacia un lado:
 * -1 arriba, 1 abajo, 0 al frente. [wow] le abre los ojos.
 */
@Composable
fun Duda(modifier: Modifier = Modifier, look: Float? = null, wow: Boolean = false) {
    val lid = remember { Animatable(1f) }
    var side by remember { mutableStateOf(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(kotlin.random.Random.nextLong(1800, 4200))
            lid.animateTo(0.06f, tween(90))
            side = -side
            lid.animateTo(1f, tween(130))
        }
    }
    val left by animateFloatAsState(look ?: -side, tween(220), label = "ojo izquierdo")
    val right by animateFloatAsState(look ?: side, tween(220), label = "ojo derecho")
    val open by animateFloatAsState(if (wow) 1.22f else 1f, tween(260), label = "sorpresa")
    Canvas(modifier) {
        val h = size.minDimension
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(DeepInk, h / 2, c)
        val r = h * 0.16f * open
        listOf(-0.19f to left, 0.19f to right).forEach { (dx, l) ->
            val e = Offset(c.x + dx * h, c.y)
            val ry = r * lid.value
            drawOval(White, Offset(e.x - r, e.y - ry), Size(r * 2, ry * 2))
            val p = h * 0.074f
            val py = minOf(p, ry)
            drawOval(DeepInk, Offset(e.x - p, e.y + l * r * 0.5f * lid.value - py), Size(p * 2, py * 2))
        }
    }
}

/** Las dos opciones, cada una en su mitad de la pantalla, con Duda en el medio. */
@Composable
fun Halves(
    a: String, b: String, modifier: Modifier = Modifier,
    onA: (() -> Unit)? = null, onB: (() -> Unit)? = null,
    look: Float? = null, wow: Boolean = false, dim: Char? = null, small: Boolean = false,
    corner: (@Composable (Char) -> Unit)? = null, extra: (@Composable ColumnScope.(Char) -> Unit)? = null,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxSize()) {
            listOf(Triple('A', a, onA), Triple('B', b, onB)).forEach { (side, text, tap) ->
                val top = side == 'A'
                val shape = if (top) RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp) else RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
                val base = if (top) ColorA else ColorB
                Box(
                    Modifier.weight(1f).fillMaxWidth().clip(shape).background(base).then(if (dim == side) Modifier.background(Back.copy(alpha = 0.62f)) else Modifier)
                        .then(if (tap != null) Modifier.clickable(onClick = tap) else Modifier).testTag("card-$side"),
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = if (top) 14.dp else 38.dp, bottom = if (top) 38.dp else 14.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val fs = (if (text.length > 70) 23 else if (text.length > 42) 27 else 32) - if (small) 6 else 0
                        Text(text, fontSize = fs.sp, lineHeight = (fs * 1.18f).sp, fontFamily = Display, textAlign = TextAlign.Center,
                            color = if (dim == side) Ink.copy(alpha = 0.7f) else DeepInk)
                        extra?.invoke(this, side)
                    }
                    if (corner != null) Box(Modifier.align(if (top) Alignment.TopEnd else Alignment.BottomEnd)) { corner(side) }
                }
            }
        }
        Duda(Modifier.size(if (small) 56.dp else 72.dp), look, wow)
    }
}

/** Pantalla que tapa la respuesta anterior mientras el celular cambia de manos. */
@Composable
fun PassCover(name: String, label: String, color: Int) {
    Column(
        Modifier.fillMaxSize().background(Back).clickable(enabled = true, onClick = {}).testTag("tapa"),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Badge(label, color, 110)
        Spacer(Modifier.height(18.dp))
        Text("Pásale el celular a", fontSize = 20.sp)
        Text(name, fontSize = 46.sp, lineHeight = 52.sp, fontFamily = Display, textAlign = TextAlign.Center)
    }
}

/** Barra de un rasgo: de un lado al otro, con la bolita donde quedó la persona. */
@Composable
fun TraitBar(t: Trait, level: Double) {
    val x by animateFloatAsState(level.toFloat(), tween(900), label = "rasgo")
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics { contentDescription = "${t.name(level > 0)}, ${Math.round(kotlin.math.abs(level) * 100)} %" }, verticalAlignment = Alignment.CenterVertically) {
        Text(t.lo, Modifier.width(98.dp), fontSize = 13.sp, fontWeight = if (level < 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        Canvas(Modifier.weight(1f).height(22.dp).padding(horizontal = 6.dp)) {
            val r = 9.dp.toPx()
            val y = size.height / 2
            val mid = size.width / 2
            drawLine(Shade, Offset(r, y), Offset(size.width - r, y), 9.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
            val px = mid + x * (mid - r)
            drawLine(if (x > 0) ColorA else ColorB, Offset(mid, y), Offset(px, y), 9.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(Ink, r, Offset(px, y))
        }
        Text(t.hi, Modifier.width(76.dp), fontSize = 13.sp, fontWeight = if (level > 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1, textAlign = TextAlign.End)
    }
}

@Composable
fun Confetti() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2200)) }
    val pieces = remember {
        val rnd = kotlin.random.Random(System.nanoTime())
        List(70) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat() * 0.4f, 0.6f + rnd.nextFloat(), rnd.nextFloat() * 360f, rnd.nextInt(3).toFloat()) }
    }
    val colors = listOf(Ink, ColorA, ColorB)
    Canvas(Modifier.fillMaxSize()) {
        val p = t.value
        if (p >= 1f) return@Canvas
        pieces.forEach { a ->
            val y = (a[1] - 0.4f + p * a[2] * 1.6f) * size.height
            val x = a[0] * size.width + sin((p * 6 + a[3]).toDouble()).toFloat() * 18f
            rotate(a[3] + p * 540f, Offset(x, y)) {
                drawRect(colors[a[4].toInt()].copy(alpha = 1f - p * 0.6f), Offset(x - 6f, y - 10f), Size(12f, 20f))
            }
        }
    }
}
