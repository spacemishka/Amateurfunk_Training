package com.spacemishka.app.amateurfunktraining.feature.reference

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.spacemishka.app.amateurfunktraining.core.model.FrequenzPlanEntry
import com.spacemishka.app.amateurfunktraining.core.model.IaruBand
import com.spacemishka.app.amateurfunktraining.ui.theme.RadioBlue

enum class HilfsmittelTab(val label: String) {
    BANDPLAN_IARU("IARU-Bandplan"),
    FREQUENZPLAN_AFUV("AFuV-Frequenzplan")
}

/**
 * Wählt den Hilfsmittel-Tab passend zur aktuellen Frage vor:
 * IARU-Bandplanfragen (Betrieb BC2/BE4/BF1) -> IARU-Plan,
 * Vorschriftenfragen zu Frequenzbereichen & Leistungen (VD7) -> AFuV-Plan.
 */
fun hilfsmittelTabForQuestion(topicId: String?): HilfsmittelTab {
    return when (topicId) {
        "top_vorschriften_vd7" -> HilfsmittelTab.FREQUENZPLAN_AFUV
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

    LaunchedEffect(Unit) {
        iaruBands = repository.getIaruBandPlan()
        freqPlan = repository.getFrequenzPlan()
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