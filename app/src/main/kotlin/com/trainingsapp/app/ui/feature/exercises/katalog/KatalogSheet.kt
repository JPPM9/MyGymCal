package com.trainingsapp.app.ui.feature.exercises.katalog

import com.trainingsapp.app.core.designsystem.component.UebungsBild
import androidx.compose.foundation.layout.size
import com.trainingsapp.app.core.common.standardText
import com.trainingsapp.app.core.common.tr
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trainingsapp.app.core.designsystem.component.AppFilterChip
import com.trainingsapp.app.core.designsystem.component.appTextFieldColors
import com.trainingsapp.app.core.designsystem.icons.AppIcons
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.data.model.MuscleGroup
import com.trainingsapp.app.domain.katalog.KatalogEintrag
import com.trainingsapp.app.domain.katalog.KatalogMapping

/**
 * „Aus Katalog hinzufügen“: Suche in rund 700 mitgelieferten Übungen (englische Namen). Beim Übernehmen vergibst
 * du den Namen selbst — typischerweise auf Deutsch — und bekommst die Anleitung mit dazu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KatalogSheet(
    uiState: KatalogUiState,
    onSucheChange: (String) -> Unit,
    onGruppeChange: (MuscleGroup?) -> Unit,
    onHinzufuegen: (KatalogEintrag, String, (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var ausgewaehlt by remember { mutableStateOf<KatalogEintrag?>(null) }
    // Der Text bleibt im Feld, statt über den verzögerten ViewModel-Zustand zurückzukommen (sonst gehen Zeichen verloren).
    var eingabe by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .padding(horizontal = Dimens.ScreenPadding)
                .navigationBarsPadding(),
        ) {
            Text(tr("Aus Katalog hinzufügen", "Add from catalogue"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                tr("Übungen aus der freien Datenbank „free-exercise-db“. Namen und Anleitungen sind englisch.", "Exercises from the free database “free-exercise-db”."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = Dimens.SpaceS),
            )
            OutlinedTextField(
                value = eingabe,
                onValueChange = {
                    eingabe = it
                    onSucheChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(tr("z. B. squat, curl, row …", "e.g. squat, curl, row …"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                singleLine = true,
                shape = pillenForm,
                colors = appTextFieldColors(),
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                items(MuscleGroup.entries.filter { it != MuscleGroup.GANZKOERPER }) { gruppe ->
                    AppFilterChip(
                        label = gruppe.anzeigename,
                        selected = uiState.gruppe == gruppe,
                        onClick = { onGruppeChange(gruppe) },
                    )
                }
            }
            when {
                uiState.laedt -> Text(tr("Katalog wird geladen …", "Loading catalogue …"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                uiState.treffer.isEmpty() -> Text(
                    tr("Keine Treffer. Der Katalog ist englisch — suche z. B. nach „press“ statt „Drücken“.", "No results. Try a shorter word."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                else -> LazyColumn(modifier = Modifier.weight(1f)) {
                    items(uiState.treffer, key = { it.eintrag.id }) { zeile ->
                        val eintrag = zeile.eintrag
                        val muskel = KatalogMapping.muskel(eintrag.muscle)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.TouchTarget)
                                .clickable(enabled = !zeile.bereitsVorhanden) { ausgewaehlt = eintrag }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                eintrag.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (zeile.bereitsVorhanden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                listOfNotNull(
                                    muskel.untergruppe?.let(::standardText) ?: muskel.gruppe.anzeigename,
                                    KatalogMapping.ausstattung(eintrag.equipment).geraet?.anzeigename,
                                    if (zeile.bereitsVorhanden) tr("bereits hinzugefügt", "already added") else null,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    ausgewaehlt?.let { eintrag ->
        KatalogDetailDialog(
            eintrag = eintrag,
            onHinzufuegen = onHinzufuegen,
            onFertig = { ausgewaehlt = null },
        )
    }
}

@Composable
private fun KatalogDetailDialog(
    eintrag: KatalogEintrag,
    onHinzufuegen: (KatalogEintrag, String, (String?) -> Unit) -> Unit,
    onFertig: () -> Unit,
) {
    var name by remember { mutableStateOf(eintrag.name) }
    var fehler by remember { mutableStateOf<String?>(null) }
    val muskel = KatalogMapping.muskel(eintrag.muscle)
    val anleitung = KatalogMapping.anleitung(eintrag)

    AlertDialog(
        onDismissRequest = onFertig,
        title = { Text(tr("Übung übernehmen", "Add this exercise")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; fehler = null },
                    label = { Text(tr("Name (gern auf Deutsch)", "Name")) },
                    isError = fehler != null,
                    supportingText = fehler?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        listOfNotNull(
                            muskel.gruppe.anzeigename,
                            muskel.untergruppe?.let(::standardText),
                            KatalogMapping.ausstattung(eintrag.equipment).geraet?.anzeigename,
                            KatalogMapping.stufe(eintrag.level),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UebungsBild(
                    eintrag.name,
                    eintrag.id,
                    Modifier.align(Alignment.CenterHorizontally).size(160.dp),
                    animiert = true,
                    beschreibung = tr("Zeichnung der Ausführung", "Drawing of the movement"),
                )
                if (anleitung != null) {
                    Text(tr("Anleitung (englisch)", "Instructions"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(anleitung, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onHinzufuegen(eintrag, name) { meldung ->
                    if (meldung == null) onFertig() else fehler = meldung
                }
            }) { Text(tr("Hinzufügen", "Add")) }
        },
        dismissButton = { TextButton(onClick = onFertig) { Text(tr("Abbrechen", "Cancel")) } },
    )
}
