package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CalculationType
import com.example.data.model.CsjFalloResult
import com.example.data.model.CsjSearchFilter
import com.example.data.model.CsjSearchUiState
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.LexModuleInfo
import com.example.data.model.LexParaguayCatalog
import com.example.data.model.ModuleBranchCategory
import com.example.data.model.ParaguayanModuleId
import com.example.data.model.SavedCalculation
import com.example.ui.components.openExternalSafely
import com.example.ui.screens.modules.CalculatorsPane
import com.example.ui.screens.modules.CsjJurisprudenceSearchPane
import com.example.ui.screens.modules.ModuleWorkspacePane
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.viewmodel.HonorariosInstancia
import com.example.ui.viewmodel.HonorariosModalidad
import com.example.ui.viewmodel.HonorariosResult
import com.example.ui.viewmodel.LaboralResult
import com.example.ui.viewmodel.ModuleAiUiState
import com.example.ui.viewmodel.UiState

@Composable
fun ModulesAndCalcScreen(
    initialSubTab: Int,
    initialCalcMode: Int = 0,
    navGeneration: Int = 0,
    calculationsState: UiState<List<SavedCalculation>>,
    casesState: UiState<List<LegalCase>>,
    alertsState: UiState<List<LegalAlert>>,
    moduleAiState: ModuleAiUiState,
    csjSearchState: CsjSearchUiState,
    onSubTabChange: (Int) -> Unit = {},
    onCalculateHonorarios: (Long, HonorariosInstancia, HonorariosModalidad) -> HonorariosResult,
    onCalculateLaboral: (Long, Int, Int, Boolean, Int) -> LaboralResult,
    onSaveCalculation: (CalculationType, String, Long, Long, Long, String, String) -> Unit,
    onDeleteCalculation: (String) -> Unit,
    onRunModuleAi: (LexModuleInfo, String, String, String) -> Unit,
    onClearModuleAi: () -> Unit,
    onSearchCsj: (CsjSearchFilter) -> Unit,
    onClearCsjSearch: () -> Unit,
    onSaveCsjFalloAsAlert: (CsjFalloResult) -> Unit,
    onSendToLexia: (String) -> Unit,
    onGoToVigilancia: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by rememberSaveable(initialSubTab, navGeneration) { mutableIntStateOf(initialSubTab) }
    var calcMode by rememberSaveable(initialCalcMode, navGeneration) { mutableIntStateOf(initialCalcMode) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ModuleBranchCategory.TODOS) }
    var modulePage by rememberSaveable { mutableIntStateOf(0) }
    var selectedModuleId by rememberSaveable { mutableStateOf<ParaguayanModuleId?>(null) }

    LaunchedEffect(navGeneration) {
        selectedModuleId = null
    }

    val selectedModule = remember(selectedModuleId) {
        selectedModuleId?.let { id -> LexParaguayCatalog.modules.firstOrNull { it.id == id } }
    }

    val openUrlSafely: (String) -> Unit = { url ->
        if (!openExternalSafely(context, url)) {
            onShowMessage("No se encontró un navegador para abrir $url")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra de pestañas superior compacta
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (activeSubTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            activeSubTab = 0
                            onSubTabChange(0)
                        }
                        .testTag("subtab_modules")
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "12 Módulos",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeSubTab == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (activeSubTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (activeSubTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            selectedModuleId = null
                            activeSubTab = 1
                            onSubTabChange(1)
                        }
                        .testTag("subtab_calculators")
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Calculadoras",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeSubTab == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (activeSubTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (activeSubTab == 2) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            selectedModuleId = null
                            activeSubTab = 2
                            onSubTabChange(2)
                        }
                        .testTag("subtab_csj_search")
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Fallos CSJ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeSubTab == 2) FontWeight.Bold else FontWeight.Medium,
                        color = if (activeSubTab == 2) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (activeSubTab) {
            0 -> {
                AnimatedContent(
                    targetState = selectedModule,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "modules_workspace_transition",
                    modifier = Modifier.weight(1f)
                ) { activeModule ->
                    if (activeModule != null) {
                        ModuleWorkspacePane(
                            module = activeModule,
                            moduleAiState = moduleAiState,
                            onClose = { selectedModuleId = null },
                            onRunModuleAi = onRunModuleAi,
                            onClearModuleAi = onClearModuleAi,
                            onSendToLexia = { prompt ->
                                selectedModuleId = null
                                onSendToLexia(prompt)
                            },
                            onOpenCalculatorMode = { mode ->
                                selectedModuleId = null
                                calcMode = mode
                                activeSubTab = 1
                                onSubTabChange(1)
                            },
                            onGoToVigilancia = {
                                selectedModuleId = null
                                onGoToVigilancia()
                            },
                            onOpenUrl = openUrlSafely
                        )
                    } else {
                        ModulesCatalogGridPane(
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            modulePage = modulePage,
                            onSearchChange = {
                                searchQuery = it
                                modulePage = 0
                            },
                            onSelectCategory = {
                                selectedCategory = it
                                modulePage = 0
                            },
                            onPageChange = { modulePage = it },
                            onSelectModule = { mod ->
                                selectedModuleId = mod.id
                            }
                        )
                    }
                }
            }
            1 -> {
                Box(modifier = Modifier.weight(1f)) {
                    CalculatorsPane(
                        calcMode = calcMode,
                        onChangeCalcMode = { calcMode = it },
                        calculationsState = calculationsState,
                        casesState = casesState,
                        alertsState = alertsState,
                        onCalculateHonorarios = onCalculateHonorarios,
                        onCalculateLaboral = onCalculateLaboral,
                        onSaveCalculation = onSaveCalculation,
                        onDeleteCalculation = onDeleteCalculation,
                        onOpenUrl = openUrlSafely,
                        onShowMessage = onShowMessage
                    )
                }
            }
            else -> {
                Box(modifier = Modifier.weight(1f)) {
                    CsjJurisprudenceSearchPane(
                        searchState = csjSearchState,
                        onSearch = onSearchCsj,
                        onClearSearch = onClearCsjSearch,
                        onSaveFalloAsAlert = onSaveCsjFalloAsAlert,
                        onAnalyzeInLexia = onSendToLexia,
                        onOpenUrl = openUrlSafely
                    )
                }
            }
        }
    }
}

@Composable
private fun ModulesCatalogGridPane(
    searchQuery: String,
    selectedCategory: ModuleBranchCategory,
    modulePage: Int,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ModuleBranchCategory) -> Unit,
    onPageChange: (Int) -> Unit,
    onSelectModule: (LexModuleInfo) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Buscar fuero, ley (213, 1286, 6380, 7593)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("modules_search_input")
        )

        // Filtros por rama jurídica paraguaya
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModuleBranchCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary,
                        selectedLabelColor = Color(0xFF1A1408)
                    ),
                    modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}")
                )
            }
        }

        val filteredModules = remember(searchQuery, selectedCategory) {
            val q = searchQuery.trim().lowercase()
            LexParaguayCatalog.modules.filter { mod ->
                val matchesCat = selectedCategory == ModuleBranchCategory.TODOS || mod.category == selectedCategory
                val matchesQuery = q.isEmpty() ||
                    mod.title.lowercase().contains(q) ||
                    mod.summary.lowercase().contains(q) ||
                    mod.legalBasis.lowercase().contains(q) ||
                    mod.number.lowercase().contains(q) ||
                    mod.fueroBadge.lowercase().contains(q) ||
                    mod.keyLaws.any { it.lowercase().contains(q) }
                matchesCat && matchesQuery
            }
        }

        // Paginación compacta (6 módulos por pantalla en grid 2x3 / 3x2)
        val pageSize = 6
        val pageCount = ((filteredModules.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        val safePage = modulePage.coerceIn(0, pageCount - 1)
        val pageItems = filteredModules.drop(safePage * pageSize).take(pageSize)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mostrando ${pageItems.size} de ${filteredModules.size} fueros",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (pageCount > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (p in 0 until pageCount) {
                        val label = if (p == 0) "01 – 06" else "07 – 12"
                        FilterChip(
                            selected = safePage == p,
                            onClick = { onPageChange(p) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = Color(0xFF1A1408)
                            )
                        )
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val columns = if (maxWidth >= 700.dp) 3 else 2
            val rows = pageItems.chunked(columns)

            if (filteredModules.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No se encontraron módulos legales para \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { mod ->
                                ModuleGridCard(
                                    mod = mod,
                                    onClick = { onSelectModule(mod) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("module_card_${mod.id.name.lowercase()}")
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleGridCard(
    mod: LexModuleInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${mod.number.removePrefix("MÓDULO ")} · ${mod.fueroBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = iconForModule(mod.id),
                    contentDescription = null,
                    tint = GoldDeep,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column {
                Text(
                    text = mod.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = mod.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${mod.actionHint} · IA →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun iconForModule(id: ParaguayanModuleId): ImageVector = when (id) {
    ParaguayanModuleId.CIVIL -> Icons.Default.Balance
    ParaguayanModuleId.PENAL -> Icons.Default.Gavel
    ParaguayanModuleId.LABORAL -> Icons.Default.Work
    ParaguayanModuleId.CONSTITUCIONAL -> Icons.Default.AccountBalance
    ParaguayanModuleId.ADMINISTRATIVO -> Icons.Default.Description
    ParaguayanModuleId.COMERCIAL -> Icons.Default.Business
    ParaguayanModuleId.NINEZ -> Icons.Default.ChildCare
    ParaguayanModuleId.TRIBUTARIO -> Icons.Default.ReceiptLong
    ParaguayanModuleId.PROCESAL_CIVIL -> Icons.Default.Description
    ParaguayanModuleId.FAMILIA -> Icons.Default.FamilyRestroom
    ParaguayanModuleId.AMBIENTAL_AGRARIO -> Icons.Default.Eco
    ParaguayanModuleId.PRIVACIDAD_IA -> Icons.Default.Security
}
