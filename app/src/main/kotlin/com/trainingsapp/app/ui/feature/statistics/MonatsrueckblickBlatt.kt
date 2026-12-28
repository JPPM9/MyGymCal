package com.trainingsapp.app.ui.feature.statistics

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.trainingsapp.app.R
import com.trainingsapp.app.core.common.Sprache
import com.trainingsapp.app.core.common.formatTausend
import com.trainingsapp.app.core.common.formatVolumen
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import com.trainingsapp.app.core.designsystem.component.AppPrimaryButton
import com.trainingsapp.app.core.designsystem.component.KoerperKarte
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.numberHero
import com.trainingsapp.app.core.designsystem.theme.numberMedium
import com.trainingsapp.app.data.backup.RUECKBLICK_ORDNER
import com.trainingsapp.app.domain.statistics.Monatsrueckblick
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Blatt mit der Monatskarte: Monat wählen und als Bild teilen. [monate] ist nicht leer, der neueste zuerst. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonatsrueckblickBlatt(monate: List<Monatsrueckblick>, onDismiss: () -> Unit) {
    var stelle by rememberSaveable { mutableStateOf(0) }
    val index = stelle.coerceIn(monate.indices)
    val rueckblick = monate[index]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Im Blatt angelegt: Es ist ein eigenes Fenster, die Ebene muss zu diesem gehören.
        val karte = rememberGraphicsLayer()
        var teilt by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { stelle = index + 1 }, enabled = index < monate.lastIndex) { Text(tr("‹ Früher", "‹ Earlier")) }
                TextButton(onClick = { stelle = index - 1 }, enabled = index > 0) { Text(tr("Später ›", "Later ›")) }
            }
            // Die Karte wird beim Zeichnen mitgeschnitten — genau das wird geteilt.
            MonatsKarte(
                rueckblick,
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .drawWithContent {
                        karte.record { this@drawWithContent.drawContent() }
                        drawLayer(karte)
                    },
            )
            AppPrimaryButton(
                text = tr("Teilen", "Share"),
                // Gesperrt, solange das Bild entsteht: zwei Aufrufe würden dieselbe Datei beschreiben.
                enabled = !teilt,
                onClick = {
                    teilt = true
                    scope.launch {
                        try {
                            teile(context, karte.toImageBitmap().asAndroidBitmap(), rueckblick.monat)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) { // z. B. Speicher voll
                            Toast.makeText(context, tr("Teilen ist fehlgeschlagen", "Sharing failed"), Toast.LENGTH_LONG).show()
                        } finally {
                            teilt = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MonatsKarte(rueckblick: Monatsrueckblick, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val monat = rueckblick.monat.format(DateTimeFormatter.ofPattern("LLLL yyyy", Sprache.locale))
    val laeuft = rueckblick.monat == YearMonth.now()
    Column(
        // Deckender Grund: das Bild steht für sich, ohne den Hintergrund der App.
        modifier.background(colors.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = colors.primary)
        Text(
            if (laeuft) tr("$monat (bisher)", "$monat (so far)") else monat,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(rueckblick.trainings.formatTausend(), style = MaterialTheme.typography.numberHero, color = colors.onBackground)
            Text(if (rueckblick.trainings == 1) tr("Training", "workout") else tr("Trainings", "workouts"), color = colors.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth()) {
            Wert(rueckblick.minuten.formatTausend(), tr("Minuten", "minutes"), Modifier.weight(1f))
            Wert(rueckblick.saetze.formatTausend(), tr("Sätze", "sets"), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            Wert(rueckblick.volumenKg.formatVolumen(), tr("kg bewegt", "kg lifted"), Modifier.weight(1f))
            Wert(rueckblick.rekorde.formatTausend(), tr("Rekorde", "records"), Modifier.weight(1f))
        }
        val meiste = rueckblick.saetzeJeMuskel.values.maxOrNull() ?: 0
        if (meiste > 0) {
            KoerperKarte(
                farben = rueckblick.saetzeJeMuskel.mapValues { (_, anzahl) -> colors.primary.copy(alpha = 0.35f + 0.65f * anzahl / meiste) },
                ohneGruppe = colors.onBackground.copy(alpha = 0.08f),
                onTippen = {},
                modifier = Modifier.fillMaxWidth(0.8f),
                ungenutzt = colors.onBackground.copy(alpha = 0.2f),
            )
        }
        rueckblick.haeufigsteUebung?.let {
            Text(tr("Am häufigsten: ${standardText(it)}", "Most frequent: ${standardText(it)}"), color = colors.onBackground)
        }
    }
}

@Composable
private fun Wert(zahl: String, bezeichnung: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(zahl, style = MaterialTheme.typography.numberMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(bezeichnung, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Legt das Bild im Cache ab und öffnet das Teilen-Menü des Systems; die App selbst sendet nichts. */
private suspend fun teile(context: Context, bild: Bitmap, monat: YearMonth) {
    val datei = withContext(Dispatchers.IO) {
        // Je Monat eine Datei: Eine früher geteilte Adresse zeigt nie plötzlich einen anderen Monat.
        File(context.cacheDir, RUECKBLICK_ORDNER).apply { mkdirs() }.resolve("rueckblick-$monat.png").also { ziel ->
            ziel.outputStream().use { check(bild.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.dateien", datei)
    val senden = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    senden.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(senden, tr("Rückblick teilen", "Share recap")))
}
