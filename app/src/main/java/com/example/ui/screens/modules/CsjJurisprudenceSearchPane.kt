package com.example.ui.screens.modules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CsjFalloResult
import com.example.data.model.CsjOrdenFiltro
import com.example.data.model.CsjPeriodoFiltro
import com.example.data.model.CsjResponseParser
import com.example.data.model.CsjSala
import com.example.data.model.CsjSearchCatalog
import com.example.data.model.CsjSearchFilter
import com.example.data.model.CsjSearchUiState
import com.example.data.model.CsjTipoResolucion
import com.example.ui.components.CompactPillTabRow
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950

@Composable
fun CsjJurisprudenceSearchPane(
    searchState: CsjSearchUiState,
    onSearch: (CsjSearchFilter) -> Unit,
    onClearSearch: () -> Unit,
    onSaveFalloAsAlert: (CsjFalloResult) -> Unit,
    onAnalyzeInLexia: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedSala by rememberSaveable { mutableStateOf(CsjSala.TODAS) }
    var selectedTipo by rememberSaveable { mutableStateOf(CsjTipoResolucion.TODOS) }
    var selectedPeriodo by rememberSaveable { mutableStateOf(CsjPeriodoFiltro.RECIENTES) }
    var selectedMateria by rememberSaveable { mutableStateOf("Todas") }
    var magistradoOPartes by rememberSaveable { mutableStateOf("") }
    var selectedOrden by rememberSaveable { mutableStateOf(CsjOrdenFiltro.MAS_RECIENTES) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var resultSubTab by rememberSaveable { mutableIntStateOf(0) }

    fun currentFilter(overrideQuery: String = query): CsjSearchFilter = CsjSearchFilter(
        query = overrideQuery,
        sala = selectedSala,
        tipoResolucion = selectedTipo,
        periodo = selectedPeriodo,
        materia = selectedMateria,
        magistradoOPartes = magistradoOPartes,
        orden = selectedOrden
    )

    fun triggerSearch(overrideQuery: String = query) {
        filtersExpanded = false
        resultSubTab = 0
        onSearch(currentFilter(overrideQuery))
    }

    val activeFiltersCount = currentFilter().activeAdvancedCount()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra compacta de búsqueda + filtros avanzados colapsables
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                "Buscar Acuerdo y Sentencia, tema, ley...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar consulta")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("csj_search_input")
                    )

                    GoldPrimaryButton(
                        text = "Buscar",
                        icon = Icons.Default.Gavel,
                        onClick = { triggerSearch() },
                        compact = true,
                        enabled = searchState !is CsjSearchUiState.Searching,
                        modifier = Modifier.testTag("csj_search_button")
                    )
                }

                // Temas rápidos + botón de filtros avanzados
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = filtersExpanded || activeFiltersCount > 0,
                        onClick = { filtersExpanded = !filtersExpanded },
                        leadingIcon = {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        trailingIcon = {
                            Icon(
                                if (filtersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                if (activeFiltersCount > 0) "Filtros ($activeFiltersCount)" else "Filtros avanzados"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        ),
                        modifier = Modifier.testTag("csj_filters_toggle")
                    )

                    CsjSearchCatalog.quickTopics.forEach { (chipLabel, topicQuery) ->
                        FilterChip(
                            selected = query.equals(topicQuery, ignoreCase = true),
                            onClick = {
                                query = topicQuery
                                triggerSearch(topicQuery)
                            },
                            label = { Text(chipLabel) }
                        )
                    }
                }

                AnimatedVisibility(visible = filtersExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        FilterChipGroupRow(
                            title = "Sala CSJ",
                            options = CsjSala.entries,
                            selected = selectedSala,
                            labelOf = { it.label },
                            onSelect = { selectedSala = it }
                        )

                        FilterChipGroupRow(
                            title = "Tipo de resolución",
                            options = CsjTipoResolucion.entries,
                            selected = selectedTipo,
                            labelOf = { it.label },
                            onSelect = { selectedTipo = it }
                        )

                        FilterChipGroupRow(
                            title = "Período",
                            options = CsjPeriodoFiltro.entries,
                            selected = selectedPeriodo,
                            labelOf = { it.label },
                            onSelect = { selectedPeriodo = it }
                        )

                        FilterChipGroupRow(
                            title = "Materia / Fuero",
                            options = CsjSearchCatalog.materias,
                            selected = selectedMateria,
                            labelOf = { it },
                            onSelect = { selectedMateria = it }
                        )

                        FilterChipGroupRow(
                            title = "Orden",
                            options = CsjOrdenFiltro.entries,
                            selected = selectedOrden,
                            labelOf = { it.label },
                            onSelect = { selectedOrden = it }
                        )

                        OutlinedTextField(
                            value = magistradoOPartes,
                            onValueChange = { magistradoOPartes = it },
                            label = { Text("Ministro preopinante o carátula / partes (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    selectedSala = CsjSala.TODAS
                                    selectedTipo = CsjTipoResolucion.TODOS
                                    selectedPeriodo = CsjPeriodoFiltro.RECIENTES
                                    selectedMateria = "Todas"
                                    magistradoOPartes = ""
                                    selectedOrden = CsjOrdenFiltro.MAS_RECIENTES
                                }
                            ) {
                                Text("Restablecer filtros")
                            }
                            GoldPrimaryButton(
                                text = "Aplicar y buscar",
                                icon = Icons.Default.Search,
                                onClick = { triggerSearch() },
                                compact = true
                            )
                        }
                    }
                }
            }
        }

        // Área principal de resultados sin alargar la pantalla
        Box(modifier = Modifier.weight(1f)) {
            when (searchState) {
                is CsjSearchUiState.Idle -> {
                    CsjIdleHeroCard(
                        onSearchRecent = {
                            val recentTopic = "fallos recientes acuerdos y sentencias Corte Suprema de Justicia Paraguay 2025 2026"
                            query = recentTopic
                            triggerSearch(recentTopic)
                        },
                        onOpenPortal = { onOpenUrl(CsjResponseParser.DEFAULT_CSJ_JURISPRUDENCIA_URL) }
                    )
                }

                is CsjSearchUiState.Searching -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = GoldPrimary)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Consultando jurisprudencia oficial CSJ Paraguay…",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = searchState.queryLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldDeep,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(onClick = onClearSearch, shape = RoundedCornerShape(10.dp)) {
                                Text("Cancelar búsqueda")
                            }
                        }
                    }
                }

                is CsjSearchUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No se pudo completar la consulta en CSJ",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = searchState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldPrimaryButton(
                                    text = "Reintentar",
                                    icon = Icons.Default.Refresh,
                                    onClick = { triggerSearch() },
                                    compact = true
                                )
                                OutlinedButton(
                                    onClick = { onOpenUrl(CsjResponseParser.DEFAULT_CSJ_JURISPRUDENCIA_URL) },
                                    shape = RoundedCornerShape(11.dp)
                                ) {
                                    Text("Abrir Portal CSJ ↗")
                                }
                            }
                        }
                    }
                }

                is CsjSearchUiState.Success -> {
                    val report = searchState.report
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactPillTabRow(
                            tabs = listOf(
                                "Fallos (${report.fallos.size})",
                                "Síntesis IA",
                                "Fuentes CSJ (${report.sources.size})"
                            ),
                            selectedIndex = resultSubTab,
                            onSelect = { resultSubTab = it }
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            when (resultSubTab) {
                                0 -> {
                                    if (report.fallos.isEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(15.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Síntesis disponible",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = report.sintesisDoctrinal,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 6,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(onClick = { resultSubTab = 1 }) {
                                                        Text("Leer síntesis completa")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onOpenUrl(CsjResponseParser.DEFAULT_CSJ_JURISPRUDENCIA_URL) }
                                                    ) {
                                                        Text("Portal CSJ ↗")
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(bottom = 6.dp)
                                        ) {
                                            items(report.fallos, key = { it.id }) { fallo ->
                                                CsjFalloResultCard(
                                                    fallo = fallo,
                                                    onAnalyzeInLexia = {
                                                        val prompt = buildString {
                                                            append("Analiza el siguiente criterio de la Corte Suprema de Justicia del Paraguay para aplicación práctica:\n")
                                                            append("- Fallo: ${fallo.numeroFallo} (${fallo.fecha})\n")
                                                            append("- Sala: ${fallo.sala} | Tipo: ${fallo.tipoResolucion}\n")
                                                            append("- Carátula/Asunto: ${fallo.caratula}\n")
                                                            append("- Criterio clave: ${fallo.criterioClave}\n")
                                                            if (fallo.normativaCitada.isNotEmpty()) {
                                                                append("- Normativa: ${fallo.normativaCitada.joinToString(", ")}\n")
                                                            }
                                                            append("Detalla alcance procesal, riesgos y cómo invocarlo en un escrito en Paraguay.")
                                                        }
                                                        onAnalyzeInLexia(prompt)
                                                    },
                                                    onSaveAsAlert = { onSaveFalloAsAlert(fallo) },
                                                    onOpenUrl = { onOpenUrl(fallo.fuenteUrl) }
                                                )
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Síntesis Doctrinal CSJ Paraguay",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = report.querySummary,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GoldDeep
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text(
                                                text = report.sintesisDoctrinal,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                GoldPrimaryButton(
                                                    text = "Profundizar en Chat Lexia",
                                                    icon = Icons.Default.AutoAwesome,
                                                    onClick = {
                                                        onAnalyzeInLexia(
                                                            "Profundiza en el criterio jurisprudencial CSJ Paraguay sobre ${report.querySummary}:\n${report.sintesisDoctrinal}"
                                                        )
                                                    },
                                                    compact = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedButton(
                                                    onClick = onClearSearch,
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Limpiar")
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(bottom = 6.dp)
                                    ) {
                                        items(report.sources, key = { it.uri }) { src ->
                                            Surface(
                                                shape = RoundedCornerShape(13.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .clickable { onOpenUrl(src.uri) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.Public,
                                                        contentDescription = null,
                                                        tint = GoldDeep,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = src.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = src.uri,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GoldDeep,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.OpenInNew,
                                                        contentDescription = "Abrir fuente oficial",
                                                        tint = GoldDeep,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CsjIdleHeroCard(
    onSearchRecent: () -> Unit,
    onOpenPortal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Navy950, Navy900, Navy800)))
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GoldPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LineNavyGold)
                ) {
                    Text(
                        text = "CSJ · IIJ · PODER JUDICIAL PARAGUAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Búsqueda Avanzada de Fallos Recientes de la Corte Suprema de Justicia",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFF6EFDD)
                )

                Text(
                    text = "Consulta Acuerdos y Sentencias y Autos Interlocutorios recientes por Sala (Constitucional, Civil y Comercial, Penal o Pleno), período y materia jurídica con verificación directa en portales oficiales.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD0C8B6)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GoldPrimaryButton(
                    text = "Consultar fallos recientes CSJ 2025–2026",
                    icon = Icons.Default.Search,
                    onClick = onSearchRecent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csj_quick_recent_button")
                )
                OutlinedButton(
                    onClick = onOpenPortal,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, LineNavyGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Sistema IIJ CSJ Jurisprudencia ↗", color = GoldLight)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CsjFalloResultCard(
    fallo: CsjFalloResult,
    onAnalyzeInLexia: () -> Unit,
    onSaveAsAlert: () -> Unit,
    onOpenUrl: () -> Unit
) {
    var expanded by rememberSaveable(fallo.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Cabecera de insignias
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = fallo.sala,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDeep,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = fallo.fecha,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (fallo.verificadoEnWeb) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Fuente web oficial",
                            tint = GoldDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Oficial",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDeep
                        )
                    }
                }
            }

            Text(
                text = fallo.numeroFallo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${fallo.tipoResolucion} · ${fallo.caratula}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) 4 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Text(
                        text = "CRITERIO CLAVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = fallo.criterioClave,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (expanded) 10 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = fallo.resumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (fallo.normativaCitada.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            fallo.normativaCitada.forEach { norm ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = norm,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(if (expanded) "Ocultar detalle" else "Ver detalle")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onAnalyzeInLexia,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lexia", maxLines = 1)
                    }
                    TextButton(
                        onClick = onSaveAsAlert,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guardar", maxLines = 1)
                    }
                    TextButton(
                        onClick = onOpenUrl,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSJ", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> FilterChipGroupRow(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(labelOf(option)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary,
                        selectedLabelColor = Color(0xFF1A1408)
                    )
                )
            }
        }
    }
}
