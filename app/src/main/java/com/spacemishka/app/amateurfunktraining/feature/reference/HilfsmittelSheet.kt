package com.spacemishka.app.amateurfunktraining.feature.reference

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spacemishka.app.amateurfunktraining.core.data.AssetReferenceRepository
import com.spacemishka.app.amateurfunktraining.core.model.Formula
import com.spacemishka.app.amateurfunktraining.core.model.FormulaCategory
import com.spacemishka.app.amateurfunktraining.core.model.FrequenzPlanEntry
import com.spacemishka.app.amateurfunktraining.core.model.IaruBand
import com.spacemishka.app.amateurfunktraining.core.model.RufzeichenPlanDto
import com.spacemishka.app.amateurfunktraining.core.model.RufzeichenSectionDto
import com.spacemishka.app.amateurfunktraining.ui.theme.RadioBlue

enum class HilfsmittelTab(val label: String) {
    BANDPLAN_IARU("IARU-Bandplan"),
    FREQUENZPLAN_AFUV("AFuV-Frequenzplan"),
    RUFZEICHENPLAN("Rufzeichenplan"),
    FORMELSAMMLUNG("Formelsammlung")
}

/**
 * Wählt den Hilfsmittel-Tab passend zur aktuellen Frage vor:
 * IARU-Bandplanfragen (Betrieb BC2/BE4/BF1) -> IARU-Plan,
 * Vorschriftenfragen zu Frequenzbereichen & Leistungen (VD7) -> AFuV-Plan,
 * Rufzeichenfragen (Betrieb BD1/BD2, Vorschriften VD2/VD4) -> Rufzeichenplan,
 * Technik- und Rechenaufgaben (EA1, EB3, EB5, EJ1) -> Formelsammlung.
 */
fun hilfsmittelTabForQuestion(topicId: String?): HilfsmittelTab {
    return when (topicId) {
        "top_vorschriften_vd7" -> HilfsmittelTab.FREQUENZPLAN_AFUV
        "top_betrieb_bd1", "top_betrieb_bd2",
        "top_vorschriften_vd2", "top_vorschriften_vd4" -> HilfsmittelTab.RUFZEICHENPLAN
        "top_technik_ea1", "top_technik_eb3", "top_technik_eb5", "top_technik_ej1" ->
            HilfsmittelTab.FORMELSAMMLUNG
        else -> HilfsmittelTab.BANDPLAN_IARU
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HilfsmittelSheet(
    initialTab: HilfsmittelTab = HilfsmittelTab.BANDPLAN_IARU,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { AssetReferenceRepository(context) }
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var iaruBands by remember { mutableStateOf<List<IaruBand>?>(null) }
    var freqPlan by remember { mutableStateOf<List<FrequenzPlanEntry>?>(null) }
    var rufzeichenPlan by remember { mutableStateOf<RufzeichenPlanDto?>(null) }
    var formulas by remember { mutableStateOf<List<Formula>?>(null) }

    LaunchedEffect(Unit) {
        iaruBands = repository.getIaruBandPlan()
        freqPlan = repository.getFrequenzPlan()
        rufzeichenPlan = repository.getRufzeichenPlan()
        formulas = repository.getAllFormulas()
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hilfsmittel",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Hilfsmittel schließen" }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab.ordinal) {
                HilfsmittelTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                HilfsmittelTab.BANDPLAN_IARU -> IaruBandPlanContent(iaruBands)
                HilfsmittelTab.FREQUENZPLAN_AFUV -> FrequenzPlanContent(freqPlan)
                HilfsmittelTab.RUFZEICHENPLAN -> RufzeichenPlanContent(rufzeichenPlan)
                HilfsmittelTab.FORMELSAMMLUNG -> FormelsammlungContent(formulas)
            }
        }
    }
}

@Composable
private fun IaruBandPlanContent(bands: List<IaruBand>?) {
    if (bands == null) {
        SheetLoading()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Empfehlung der IARU Region 1 zur Bandsegmentierung " +
                        "(CW unten, digitale Betriebsarten darunter, Telefonie oben). " +
                        "Kein Rechtsdruck — maßgeblich ist die AFuV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        items(bands) { band ->
            IaruBandCard(band)
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun IaruBandCard(band: IaruBand) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = band.band,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = RadioBlue
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = band.bereich,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = band.hinweis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            band.segmente.forEachIndexed { index, segment ->
                Column(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(
                        text = "${segment.von} – ${segment.bis}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = segment.nutzung,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (index < band.segmente.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FrequenzPlanContent(entries: List<FrequenzPlanEntry>?) {
    if (entries == null) {
        SheetLoading()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Anlage 1 zur Amateurfunk-verordnung (AFuV), Tabelle A: " +
                        "Frequenzbereiche, Höchstleistung und max. belegte Bandbreite je Klasse. " +
                        "Klasse E = Einstiegsberechtigung; 6,1 W ERP ≈ 10 W EIRP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        item {
            BandUebersichtCard(entries)
        }
        items(entries) { entry ->
            FrequenzPlanRow(entry)
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FrequenzPlanRow(entry: FrequenzPlanEntry) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!entry.band.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = entry.band,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                }
                Text(
                    text = entry.bereich,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.size(8.dp))
                val isPrimar = entry.status.equals("primär", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isPrimar) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                    }
                ) {
                    Text(
                        text = entry.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPrimar) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (entry.maxBandbreite.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Max. belegte Bandbreite: ${entry.maxBandbreite}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Klasse A: ${entry.klasseA}   ·   Klasse E: ${entry.klasseE}   ·   Klasse N: ${entry.klasseN}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.bemerkung.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.bemerkung,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = RadioBlue
                )
            }
        }
    }
}

/**
 * Schnellübersicht der benannten Bänder: gruppiert die AFuV-Frequenzplan-Einträge
 * nach Bandname und zeigt je Band die zusammengefasste Anfangs- und Endfrequenz.
 * Damit lassen sich Bandgrenzen-Fragen (z. B. "13 cm-Band") direkt beantworten.
 */
@Composable
private fun BandUebersichtCard(entries: List<FrequenzPlanEntry>) {
    val groups = linkedMapOf<String, MutableList<FrequenzPlanEntry>>()
    for (e in entries) {
        val b = e.band
        if (!b.isNullOrBlank()) {
            groups.getOrPut(b) { mutableListOf() }.add(e)
        }
    }
    if (groups.isEmpty()) return
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                text = "Bänder im Überblick",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Zusammengefasste Anfangs- und Endfrequenz je Band " +
                        "(aus den Einzelbereichen der AFuV-Tabelle darunter).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            for ((band, list) in groups) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = band,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.width(72.dp)
                    )
                    Text(
                        text = combinedRange(list),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/** Zusammengefasste Anfangs- bis Endfrequenz aller Einträge eines Bands (z. B. "2320–2450 MHz"). */
private fun combinedRange(list: List<FrequenzPlanEntry>): String {
    val first = list.first().bereich
    val last = list.last().bereich
    if ('\u2013' !in first || '\u2013' !in last) return first
    val start = first.substringBefore('\u2013').trim()
    val endPart = last.substringAfter('\u2013').trim()
    val end = endPart.substringBefore(' ').trim()
    val unit = endPart.substringAfter(' ', "").trim()
    return "$start\u2013$end $unit".trim()
}

@Composable
private fun RufzeichenPlanContent(plan: RufzeichenPlanDto?) {
    if (plan == null) {
        SheetLoading()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = plan.aufbau,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        items(plan.sections) { section ->
            RufzeichenSectionCard(section)
        }
        item {
            Text(
                text = plan.quelle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun RufzeichenSectionCard(section: RufzeichenSectionDto) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)) {
            Text(
                text = section.titel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = RadioBlue
            )
            if (section.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = section.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (section.spalten.isNotEmpty() && section.zeilen.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    section.spalten.forEachIndexed { index, spalte ->
                        Text(
                            text = spalte,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(if (index == 0) 1f else 1.4f)
                                .padding(end = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                section.zeilen.forEachIndexed { rowIndex, zeile ->
                    Row(modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)) {
                        zeile.forEachIndexed { index, zelle ->
                            Text(
                                text = zelle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (index == 0) RadioBlue else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(if (index == 0) 1f else 1.4f)
                                    .padding(end = 6.dp)
                            )
                        }
                    }
                    if (rowIndex < section.zeilen.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormelsammlungContent(formulas: List<Formula>?) {
    if (formulas == null) {
        SheetLoading()
        return
    }
    var selectedCategory by rememberSaveable { mutableStateOf<FormulaCategory?>(null) }
    val vorhandeneKategorien = FormulaCategory.entries.filter { cat ->
        formulas.any { it.category == cat }
    }
    val sichtbar: List<Formula> =
        formulas.filter { selectedCategory == null || it.category == selectedCategory }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("Alle") }
            )
            vorhandeneKategorien.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.displayName) }
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(sichtbar) { formula ->
                FormulaCard(formula)
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FormulaCard(formula: Formula) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)) {
            Text(
                text = formula.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = RadioBlue
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formula.formula,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formula.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (formula.variables.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                formula.variables.forEach { variable ->
                    Text(
                        text = "${variable.symbol} = ${variable.name} (${variable.einheit})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
            if (formula.alternatives.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Umstellungen: " + formula.alternatives.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Beispiel: ${formula.example}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Prüfungstipp: ${formula.examTip}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = RadioBlue
            )
        }
    }
}

@Composable
private fun SheetLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}