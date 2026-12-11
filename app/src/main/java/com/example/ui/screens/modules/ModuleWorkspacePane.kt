package com.example.ui.screens.modules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LegalFrameworkContent
import com.example.data.model.LexModuleInfo
import com.example.data.model.LexParaguayCatalog
import com.example.ui.components.CompactPillTabRow
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy900
import com.example.ui.viewmodel.ModuleAiUiState

private val AI_FOCUS_TYPES = listOf(
    "Análisis Jurídico",
    "Borrador de Escrito",
    "Checklist Procesal",
    "Criterio CSJ"
)

@Composable
fun ModuleWorkspacePane(
    module: LexModuleInfo,
    moduleAiState: ModuleAiUiState,
    onClose: () -> Unit,
    onRunModuleAi: (LexModuleInfo, String, String, String) -> Unit,
    onClearModuleAi: () -> Unit,
    onSendToLexia: (String) -> Unit,
    onOpenCalculatorMode: (Int) -> Unit,
    onGoToVigilancia: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    BackHandler { onClose() }

    var workspaceTab by rememberSaveable(module.id) { mutableIntStateOf(0) }
    var queryInput by rememberSaveable(module.id) { mutableStateOf(module.aiPromptTemplate) }
    var factContextInput by rememberSaveable(module.id) { mutableStateOf("") }
    var selectedFocus by rememberSaveable(module.id) { mutableStateOf(AI_FOCUS_TYPES.first()) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("module_workspace_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Cabecera del módulo seleccionado
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Navy900,
            border = BorderStroke(1.dp, LineNavyGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("module_workspace_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver a los 12 módulos",
                        tint = GoldLight
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldPrimary
                        ) {
                            Text(
                                text = module.number,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1A1408),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = module.fueroBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF6EFDD),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { onOpenUrl(module.officialUrl) }) {
                    Text("Fuente ↗", color = GoldLight, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Navegación interna sin recargar el listado
        CompactPillTabRow(
            tabs = listOf("Herramienta", "IA Especializada", "Leyes y Fuentes"),
            selectedIndex = workspaceTab,
            onSelect = { workspaceTab = it },
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (workspaceTab) {
                0 -> {
                    ModuleSpecializedTool(
                        module = module,
                        onConsultAiWithSummary = { query, ctx ->
                            queryInput = query
                            factContextInput = ctx
                            selectedFocus = AI_FOCUS_TYPES.first()
                            workspaceTab = 1
                            onRunModuleAi(module, query, ctx, selectedFocus)
                        },
                        onOpenCalculatorMode = onOpenCalculatorMode,
                        onGoToVigilancia = onGoToVigilancia
                    )
                    OutlinedButton(
                        onClick = { workspaceTab = 1 },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("module_switch_to_ai_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ir a Consulta IA Especializada en ${module.shortName}")
                    }
                }

                1 -> {
                    ModuleSpecializedAiPane(
                        module = module,
                        queryInput = queryInput,
                        onQueryChange = { queryInput = it },
                        factContextInput = factContextInput,
                        onFactContextChange = { factContextInput = it },
                        selectedFocus = selectedFocus,
                        onFocusChange = { selectedFocus = it },
                        aiState = moduleAiState,
                        onRunQuery = { onRunModuleAi(module, queryInput, factContextInput, selectedFocus) },
                        onClearResult = onClearModuleAi,
                        onContinueInChat = { answerText ->
                            val transferPrompt = buildString {
                                appendLine("Continuación de consulta especializada (${module.number} · ${module.title}):")
                                appendLine("Pregunta: $queryInput")
                                if (factContextInput.isNotBlank()) appendLine("Contexto: $factContextInput")
                                if (answerText.isNotBlank()) appendLine("\nResumen previo:\n${answerText.take(600)}")
                            }
                            onSendToLexia(transferPrompt)
                        },
                        onOpenUrl = onOpenUrl
                    )
                }

                else -> {
                    ModuleLawsAndSourcesPane(
                        module = module,
                        onOpenUrl = onOpenUrl,
                        onOpenAiTab = { workspaceTab = 1 }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ModuleSpecializedAiPane(
    module: LexModuleInfo,
    queryInput: String,
    onQueryChange: (String) -> Unit,
    factContextInput: String,
    onFactContextChange: (String) -> Unit,
    selectedFocus: String,
    onFocusChange: (String) -> Unit,
    aiState: ModuleAiUiState,
    onRunQuery: () -> Unit,
    onClearResult: () -> Unit,
    onContinueInChat: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Consultas frecuentes — ${module.shortName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                module.specializedPresets.forEach { preset ->
                    FilterChip(
                        selected = queryInput == preset.prompt,
                        onClick = {
                            onQueryChange(preset.prompt)
                            onFocusChange(preset.focusType)
                        },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        )
                    )
                }
            }

            Text(
                text = "Enfoque jurídico",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AI_FOCUS_TYPES.forEach { focus ->
                    FilterChip(
                        selected = selectedFocus == focus,
                        onClick = { onFocusChange(focus) },
                        label = { Text(focus) }
                    )
                }
            }

            OutlinedTextField(
                value = queryInput,
                onValueChange = onQueryChange,
                label = { Text("Consulta jurídica especializada") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("module_ai_query_input")
            )

            OutlinedTextField(
                value = factContextInput,
                onValueChange = onFactContextChange,
                label = { Text("Hechos o datos del expediente (opcional)") },
                placeholder = { Text(module.draftingPlaceholder) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val isRunning = (aiState as? ModuleAiUiState.Thinking)?.moduleId == module.id ||
                (aiState as? ModuleAiUiState.Streaming)?.moduleId == module.id

            GoldPrimaryButton(
                text = if (isRunning) "Analizando en ${module.fueroBadge}..." else "Consultar IA Especializada",
                icon = Icons.Default.AutoAwesome,
                enabled = !isRunning && queryInput.isNotBlank(),
                onClick = onRunQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("module_ai_submit_button")
            )
        }
    }

    // Panel de respuesta en vivo de Firebase AI Logic
    when (aiState) {
        is ModuleAiUiState.Thinking -> if (aiState.moduleId == module.id) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.5.dp)
                    Text(
                        text = "Consultando normativa paraguaya y criterios de ${module.title}...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        is ModuleAiUiState.Streaming -> if (aiState.moduleId == module.id) {
            AiAnswerCard(
                header = "${module.shortName} · ${aiState.focusType} (en curso...)",
                text = aiState.text,
                urls = aiState.sources,
                isStreaming = true,
                onOpenUrl = onOpenUrl,
                onContinueInChat = { onContinueInChat(aiState.text) },
                onClear = onClearResult
            )
        }

        is ModuleAiUiState.Completed -> if (aiState.moduleId == module.id) {
            AiAnswerCard(
                header = "${module.shortName} · ${aiState.focusType}",
                text = aiState.text,
                urls = aiState.sources,
                isStreaming = false,
                onOpenUrl = onOpenUrl,
                onContinueInChat = { onContinueInChat(aiState.text) },
                onClear = onClearResult
            )
        }

        is ModuleAiUiState.Error -> if (aiState.moduleId == module.id) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "No se pudo completar la consulta",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    OutlinedButton(onClick = onRunQuery, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reintentar consulta")
                    }
                }
            }
        }

        ModuleAiUiState.Idle -> Unit
    }

    // Aviso legal de IA
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = LegalFrameworkContent.CHAT_DISCLAIMER_TEXT,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun AiAnswerCard(
    header: String,
    text: String,
    urls: List<String>,
    isStreaming: Boolean,
    onOpenUrl: (String) -> Unit,
    onContinueInChat: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LineNavyGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module_ai_result_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(16.dp))
                    Text(
                        text = header,
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!isStreaming) {
                    TextButton(onClick = onClear) {
                        Text("Limpiar")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (urls.isNotEmpty()) {
                Text(
                    text = "Fuentes oficiales recomendadas:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    urls.forEach { url ->
                        OutlinedButton(
                            onClick = { onOpenUrl(url) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = url.removePrefix("https://").removePrefix("www.").substringBefore("/").uppercase(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            if (!isStreaming) {
                GoldPrimaryButton(
                    text = "Continuar conversación en Chat Lexia",
                    icon = Icons.Default.AutoAwesome,
                    compact = true,
                    onClick = onContinueInChat,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ModuleLawsAndSourcesPane(
    module: LexModuleInfo,
    onOpenUrl: (String) -> Unit,
    onOpenAiTab: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Normativa Paraguaya Aplicable",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = module.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            module.keyLaws.forEach { law ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = law,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Portales Oficiales de Verificación",
                style = MaterialTheme.typography.titleMedium
            )
            module.secondaryUrls.forEach { source ->
                OutlinedButton(
                    onClick = { onOpenUrl(source.url) },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(source.name, style = MaterialTheme.typography.labelLarge)
                        Text(source.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = "Portales nacionales transversales:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LexParaguayCatalog.officialSources.take(4).forEach { src ->
                    FilterChip(
                        selected = false,
                        onClick = { onOpenUrl(src.url) },
                        label = { Text(src.name) }
                    )
                }
            }
        }
    }

    GoldPrimaryButton(
        text = "Consultar este marco normativo con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = onOpenAiTab,
        modifier = Modifier.fillMaxWidth()
    )
}
