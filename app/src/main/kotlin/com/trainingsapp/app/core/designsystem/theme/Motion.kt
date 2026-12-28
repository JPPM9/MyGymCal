package com.trainingsapp.app.core.designsystem.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import android.animation.ValueAnimator
import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import com.trainingsapp.app.core.common.formatTausend

/**
 * Dezente Bewegungs-Tokens: feste Dauern, ruhige Kurven, keine Dauerschleifen.
 * Ist in den Systemeinstellungen „Animationen entfernen“ aktiv (`animator_duration_scale == 0`), liefern die Helfer
 * sofortige Übergänge (`snap` bzw. `None`) ohne Zwischenframes.
 */
object Motion {
    const val KURZ_MS = 150
    const val MITTEL_MS = 250
    const val LANG_MS = 400

    val StandardEasing: Easing = FastOutSlowInEasing
    val EinblendenEasing: Easing = LinearOutSlowInEasing
    val AusblendenEasing: Easing = FastOutLinearInEasing

    val SatzHaptik: HapticFeedbackType
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackType.Confirm
        } else {
            HapticFeedbackType.VirtualKey
        }

    fun sindAnimationenAktiv(animatorDauerSkala: Float): Boolean = animatorDauerSkala > 0f

    fun <T> spec(
        dauerMs: Int = MITTEL_MS,
        easing: Easing = StandardEasing,
        aktiv: Boolean,
    ): FiniteAnimationSpec<T> = if (aktiv) tween(durationMillis = dauerMs, easing = easing) else snap()

    fun ueberblenden(aktiv: Boolean): ContentTransform =
        if (aktiv) {
            fadeIn(tween(KURZ_MS, easing = EinblendenEasing)) togetherWith
                fadeOut(tween(KURZ_MS, easing = AusblendenEasing))
        } else {
            EnterTransition.None togetherWith ExitTransition.None
        }

    fun aufklappen(aktiv: Boolean): EnterTransition =
        if (aktiv) {
            fadeIn(tween(KURZ_MS, easing = EinblendenEasing)) +
                expandVertically(tween(MITTEL_MS, easing = StandardEasing))
        } else {
            EnterTransition.None
        }

    fun zuklappen(aktiv: Boolean): ExitTransition =
        if (aktiv) {
            fadeOut(tween(KURZ_MS, easing = AusblendenEasing)) +
                shrinkVertically(tween(MITTEL_MS, easing = StandardEasing))
        } else {
            ExitTransition.None
        }

    internal fun zerlegeGanzzahl(zahl: String): AnimierbareZahl? {
        val match = GANZZAHL_MUSTER.matchEntire(zahl) ?: return null
        val vorzeichen = match.groupValues[1]
        val ziffern = match.groupValues[2]
        val nachspann = match.groupValues[3]
        val betrag = ziffern.filter(Char::isDigit).toIntOrNull() ?: return null
        return AnimierbareZahl(
            vorzeichen = vorzeichen,
            betrag = betrag,
            mitTausenderPunkt = !ziffern.all(Char::isDigit),
            nachspann = nachspann,
        )
    }

    private val GANZZAHL_MUSTER = Regex("^([+\\u2212-])?(\\d{1,3}(?:[.,]\\d{3})+|\\d+)( (?:von|of) \\d+)?$")
}

internal data class AnimierbareZahl(
    val vorzeichen: String,
    val betrag: Int,
    val mitTausenderPunkt: Boolean,
    val nachspann: String,
) {
    fun formatiere(wert: Int): String {
        val zahlText = if (mitTausenderPunkt) wert.formatTausend() else wert.toString()
        return "$vorzeichen$zahlText$nachspann"
    }
}

private fun leseAnimationenAktiv(resolver: ContentResolver): Boolean =
    runCatching {
        Motion.sindAnimationenAktiv(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
    }.getOrElse { ValueAnimator.areAnimatorsEnabled() }

/** Beobachtet live die Systemeinstellung „Animationen entfernen“ (`animator_duration_scale`). */
@Composable
fun rememberAnimationenAktiv(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var aktiv by remember(resolver) { mutableStateOf(leseAnimationenAktiv(resolver)) }
    DisposableEffect(resolver) {
        aktiv = leseAnimationenAktiv(resolver)
        val uri = runCatching { Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE) }.getOrNull()
        val observer = if (uri != null) {
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    aktiv = leseAnimationenAktiv(resolver)
                }
            }.also { resolver.registerContentObserver(uri, false, it) }
        } else {
            null
        }
        onDispose { observer?.let(resolver::unregisterContentObserver) }
    }
    return aktiv
}

fun Modifier.animierteGroesse(aktiv: Boolean): Modifier =
    if (aktiv) animateContentSize(animationSpec = tween(Motion.MITTEL_MS, easing = Motion.StandardEasing)) else this

fun LazyItemScope.animiertesElement(aktiv: Boolean, modifier: Modifier = Modifier): Modifier =
    if (!aktiv) {
        modifier
    } else {
        modifier.animateItem(
            fadeInSpec = tween(Motion.KURZ_MS, easing = Motion.EinblendenEasing),
            placementSpec = tween(Motion.MITTEL_MS, easing = Motion.StandardEasing),
            fadeOutSpec = tween(Motion.KURZ_MS, easing = Motion.AusblendenEasing),
        )
    }

/** Füllstand von Balken und Ringen: füllt sich beim ersten Erscheinen und gleitet danach auf den neuen Wert. */
@Composable
fun animierterStand(anteil: Float): State<Float> {
    val aktiv = rememberAnimationenAktiv()
    var bereit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { bereit = true }
    return animateFloatAsState(
        targetValue = if (!aktiv || bereit) anteil.coerceIn(0f, 1f) else 0f,
        animationSpec = Motion.spec(Motion.LANG_MS, aktiv = aktiv),
        label = "Stand",
    )
}

/** Fläche gibt beim Drücken leicht nach. Muss vor `clip`/`background` stehen, dieselbe [quelle] geht an `clickable`. */
@Composable
fun Modifier.druckEffekt(quelle: InteractionSource): Modifier {
    val gedrueckt by quelle.collectIsPressedAsState()
    val aktiv = rememberAnimationenAktiv()
    val groesse by animateFloatAsState(
        targetValue = if (aktiv && gedrueckt) 0.97f else 1f,
        animationSpec = Motion.spec(Motion.KURZ_MS, aktiv = aktiv),
        label = "Druck",
    )
    return graphicsLayer {
        scaleX = groesse
        scaleY = groesse
    }
}

/** Blöcke der Startseite erscheinen beim Öffnen kurz nacheinander; [stelle] ist die Reihenfolge. */
@Composable
fun Auftritt(stelle: Int, inhalt: @Composable () -> Unit) {
    val aktiv = rememberAnimationenAktiv()
    var gezeigt by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { gezeigt = true }
    val stand by animateFloatAsState(
        targetValue = if (!aktiv || gezeigt) 1f else 0f,
        animationSpec = if (aktiv) tween(Motion.LANG_MS, delayMillis = stelle * 50, easing = Motion.EinblendenEasing) else snap(),
        label = "Auftritt",
    )
    Box(
        Modifier.graphicsLayer {
            alpha = stand
            translationY = (1f - stand) * 16.dp.toPx()
        },
    ) { inhalt() }
}
