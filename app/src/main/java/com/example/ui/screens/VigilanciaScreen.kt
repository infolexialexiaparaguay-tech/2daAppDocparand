package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertCategory
import com.example.data.model.CaseCategory
import com.example.data.model.CaseStatus
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.ui.components.openExternalSafely
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.viewmodel.UiState
import com.example.util.ExportHelper
import com.example.util.NotificationHelper

@Composable
fun VigilanciaScreen(
    initialSubTab: Int = 0,
    navGeneration: Int = 0,
    casesState: UiState<List<LegalCase>>,
    alertsState: UiState<List<LegalAlert>>,
    onSubTabChange: (Int) -> Unit = {},
    onAddCase: (String, String, String, CaseCategory, Long, String?, String?, Boolean) -> Unit,
    onUpdateCase: (String, CaseStatus, String?, String?, Boolean) -> Unit,
    onDeleteCase: (String) -> Unit,
    onAddAlert: (String, String, String, String, AlertCategory) -> Unit,
    onToggleAlertRead: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    var subTab by rememberSaveable(initialSubTab, navGeneration) { mutableIntStateOf(initialSubTab) } // 0 = Expedientes, 1 = Alertas
    var search by rememberSaveable { mutableStateOf("") }
    var filterCat by remember { mutableStateOf<CaseCategory?>(null) }
    var onlyUnreadAlerts by rememberSaveable { mutableStateOf(false) }
    var casesPage by rememberSaveable { mutableIntStateOf(0) }
    var alertsPage by rememberSaveable { mutableIntStateOf(0) }

    val openUrlSafely: (String) -> Unit = { url ->
        if (!openExternalSafely(context, url)) {
            onShowMessage("No se encontró un navegador para abrir $url")
        }
    }

    var showAddCaseDialog by remember { mutableStateOf(false) }
    var editingCase by remember { mutableStateOf<LegalCase?>(null) }
    var showAddAlertDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val alerts = (alertsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (subTab == 0) showAddCaseDialog = true else showAddAlertDialog = true
                },
                containerColor = GoldPrimary,
                contentColor = Color(0xFF1A1408),
                modifier = Modifier.testTag("vigilancia_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar registro")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Selector superior compacto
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
                            .background(if (subTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable {
                                subTab = 0
                                onSubTabChange(0)
                            }
                            .testTag("subtab_expedientes")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Expedientes (${cases.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (subTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (subTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (subTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable {
                                subTab = 1
                                onSubTabChange(1)
                            }
                            .testTag("subtab_alertas")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Alertas (${alerts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (subTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (subTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (subTab == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = {
                        search = it
                        casesPage = 0
                    },
                    placeholder = { Text("Buscar por carátula, N° o juzgado...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = {
                                search = ""
                                casesPage = 0
                            }) {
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
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterCat == null,
                        onClick = {
                            filterCat = null
                            casesPage = 0
                        },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        )
                    )
                    CaseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = filterCat == cat,
                            onClick = {
                                filterCat = if (filterCat == cat) null else cat
                                casesPage = 0
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = Color(0xFF1A1408)
                            )
                        )
                    }
                }

                val filteredCases = remember(cases, search, filterCat) {
                    val q = search.trim().lowercase()
                    cases.filter { c ->
                        val catOk = filterCat == null || c.categoryEnum() == filterCat
                        val qOk = q.isEmpty() ||
                            c.caratula.lowercase().contains(q) ||
                            c.numeroExpediente.lowercase().contains(q) ||
                            c.juzgado.lowercase().contains(q)
                        catOk && qOk
                    }
                }

                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val isWide = maxWidth >= 680.dp
                    val perPage = if (isWide) 6 else 3
                    val totalPages = ((filteredCases.size + perPage - 1) / perPage).coerceAtLeast(1)
                    val safePage = casesPage.coerceIn(0, totalPages - 1)
                    val visibleCases = filteredCases.drop(safePage * perPage).take(perPage)

                    when {
                        casesState is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = GoldPrimary)
                            }
                        }
                        casesState is UiState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = casesState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                        filteredCases.isEmpty() -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = if (cases.isEmpty()) "Sin expedientes registrados" else "Sin coincidencias para el filtro",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (cases.isEmpty()) {
                                            "Toca el botón + para registrar un expediente y activar su seguimiento sincronizado."
                                        } else {
                                            "Ningún expediente coincide con la búsqueda o el fuero seleccionado."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (cases.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                search = ""
                                                filterCat = null
                                                casesPage = 0
                                            },
                                            shape = RoundedCornerShape(11.dp)
                                        ) {
                                            Text("Restablecer filtros")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { openUrlSafely("https://apps.csj.gov.py/ingresos-judiciales") },
                                            shape = RoundedCornerShape(11.dp)
                                        ) {
                                            Text("Consultar Ingresos Judiciales CSJ ↗")
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val columns = if (isWide) 2 else 1
                            val rows = visibleCases.chunked(columns)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { item ->
                                            CaseCompactCard(
                                                item = item,
                                                onClick = { editingCase = item },
                                                onDelete = { onDeleteCase(item.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            if (totalPages > 1) {
                                PagerFooter(
                                    currentPage = safePage,
                                    totalPages = totalPages,
                                    onPrev = { casesPage = (safePage - 1).coerceAtLeast(0) },
                                    onNext = { casesPage = (safePage + 1).coerceAtMost(totalPages - 1) }
                                )
                            }
                        }
                    }
                    }
                }
            } else {
                val filteredAlerts = remember(alerts, onlyUnreadAlerts) {
                    if (onlyUnreadAlerts) alerts.filter { !it.leida } else alerts
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !onlyUnreadAlerts,
                        onClick = {
                            onlyUnreadAlerts = false
                            alertsPage = 0
                        },
                        label = { Text("Todas (${alerts.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        )
                    )
                    FilterChip(
                        selected = onlyUnreadAlerts,
                        onClick = {
                            onlyUnreadAlerts = true
                            alertsPage = 0
                        },
                        label = { Text("Pendientes (${alerts.count { !it.leida }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        )
                    )
                }

                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val isWide = maxWidth >= 680.dp
                    val perPage = if (isWide) 6 else 3
                    val totalPages = ((filteredAlerts.size + perPage - 1) / perPage).coerceAtLeast(1)
                    val safePage = alertsPage.coerceIn(0, totalPages - 1)
                    val visibleAlerts = filteredAlerts.drop(safePage * perPage).take(perPage)

                    when {
                        alertsState is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = GoldPrimary)
                            }
                        }
                        alertsState is UiState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = alertsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                        filteredAlerts.isEmpty() -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = if (onlyUnreadAlerts) "No tienes alertas pendientes por leer." else "Sin alertas ni recordatorios registrados. Toca + para crear uno.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (onlyUnreadAlerts && alerts.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                onlyUnreadAlerts = false
                                                alertsPage = 0
                                            },
                                            shape = RoundedCornerShape(11.dp)
                                        ) {
                                            Text("Ver todas (${alerts.size})")
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val columns = if (isWide) 2 else 1
                            val rows = visibleAlerts.chunked(columns)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { alert ->
                                            AlertCompactCard(
                                                alert = alert,
                                                onToggleRead = { onToggleAlertRead(alert.id, !alert.leida) },
                                                onDelete = { onDeleteAlert(alert.id) },
                                                onOpenSource = { openUrlSafely(alert.fuenteUrl) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            if (totalPages > 1) {
                                PagerFooter(
                                    currentPage = safePage,
                                    totalPages = totalPages,
                                    onPrev = { alertsPage = (safePage - 1).coerceAtLeast(0) },
                                    onNext = { alertsPage = (safePage + 1).coerceAtMost(totalPages - 1) }
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (showAddCaseDialog) {
        var caratula by remember { mutableStateOf("") }
        var numero by remember { mutableStateOf("") }
        var juzgado by remember { mutableStateOf("") }
        var monto by remember { mutableStateOf("0") }
        var actuacion by remember { mutableStateOf("") }
        var vencimiento by remember { mutableStateOf("") }
        var categoria by remember { mutableStateOf(CaseCategory.CIVIL) }
        var vigilancia by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddCaseDialog = false },
            title = { Text("Nuevo Expediente CSJ") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = caratula,
                        onValueChange = { caratula = it },
                        label = { Text("Carátula") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = numero,
                        onValueChange = { numero = it },
                        label = { Text("N° de Expediente / Año") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = juzgado,
                        onValueChange = { juzgado = it },
                        label = { Text("Juzgado / Sala") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it.filter { c -> c.isDigit() } },
                        label = { Text("Cuantía (Gs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = actuacion,
                        onValueChange = { actuacion = it },
                        label = { Text("Última actuación (opcional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = vencimiento,
                        onValueChange = { vencimiento = it },
                        label = { Text("Próximo vencimiento (opcional)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CaseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = categoria == cat,
                                onClick = { categoria = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Monitoreo 3× diario", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = vigilancia, onCheckedChange = { vigilancia = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCase(
                            caratula,
                            numero,
                            juzgado,
                            categoria,
                            monto.toLongOrNull() ?: 0L,
                            actuacion.ifBlank { null },
                            vencimiento.ifBlank { null },
                            vigilancia
                        )
                        showAddCaseDialog = false
                    },
                    enabled = caratula.trim().length >= 2 && numero.trim().length >= 2 && juzgado.trim().length >= 2
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCaseDialog = false }) { Text("Cancelar") }
            }
        )
    }

    editingCase?.let { item ->
        var estado by remember(item.id) { mutableStateOf(item.statusEnum()) }
        var actuacion by remember(item.id) { mutableStateOf(item.ultimaActuacion.orEmpty()) }
        var vencimiento by remember(item.id) { mutableStateOf(item.proximoVencimiento.orEmpty()) }
        var vigilancia by remember(item.id) { mutableStateOf(item.vigilanciaActiva) }
        val isLockedArchived = item.statusEnum() == CaseStatus.ARCHIVADO

        AlertDialog(
            onDismissRequest = { editingCase = null },
            title = { Text("Actualizar ${item.numeroExpediente}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isLockedArchived) {
                        Text(
                            text = "Este expediente está en estado Archivado (cierre definitivo).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CaseStatus.entries.forEach { st ->
                            FilterChip(
                                selected = estado == st,
                                onClick = { if (!isLockedArchived) estado = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = actuacion,
                        onValueChange = { actuacion = it },
                        enabled = !isLockedArchived,
                        label = { Text("Última actuación") }
                    )
                    OutlinedTextField(
                        value = vencimiento,
                        onValueChange = { vencimiento = it },
                        enabled = !isLockedArchived,
                        label = { Text("Próximo vencimiento") }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vigilancia activa", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = vigilancia,
                            onCheckedChange = { if (!isLockedArchived) vigilancia = it }
                        )
                    }
                }
            },
            confirmButton = {
                if (!isLockedArchived) {
                    Button(
                        onClick = {
                            onUpdateCase(
                                item.id,
                                estado,
                                actuacion.ifBlank { null },
                                vencimiento.ifBlank { null },
                                vigilancia
                            )
                            editingCase = null
                        }
                    ) {
                        Text("Actualizar")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCase = null }) { Text("Cerrar") }
            }
        )
    }

    if (showAddAlertDialog) {
        var titulo by remember { mutableStateOf("") }
        var resumen by remember { mutableStateOf("") }
        var categoria by remember { mutableStateOf(AlertCategory.PLAZO) }

        AlertDialog(
            onDismissRequest = { showAddAlertDialog = false },
            title = { Text("Nuevo Recordatorio / Alerta") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título del recordatorio o plazo") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = resumen,
                        onValueChange = { resumen = it },
                        label = { Text("Detalle o actuación a controlar") },
                        minLines = 2
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AlertCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = categoria == cat,
                                onClick = { categoria = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAlert(
                            titulo,
                            resumen,
                            "CSJ Portal",
                            "https://www.csj.gov.py/portal",
                            categoria
                        )
                        // El aviso se emite desde el observador en tiempo real de alertas
                        // (LexIaMainShell), así no se duplica y también llega desde otros dispositivos.
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        showAddAlertDialog = false
                    },
                    enabled = titulo.trim().length >= 2 && resumen.trim().length >= 2
                ) {
                    Text("Crear alerta")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlertDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CaseCompactCard(
    item: LegalCase,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Exp. ${item.numeroExpediente}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.statusEnum().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Eliminar expediente",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = item.caratula,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.juzgado} · ${item.categoryEnum().label} · ${ExportHelper.formatGs(item.montoGs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.ultimaActuacion?.let { "Actuación: $it" } ?: "Sin actuaciones cargadas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!item.proximoVencimiento.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Vence: ${item.proximoVencimiento}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCompactCard(
    alert: LegalAlert,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = if (alert.leida) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = alert.categoryEnum().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDeep,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleRead,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (alert.leida) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                            contentDescription = "Marcar como leída",
                            tint = if (alert.leida) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Eliminar alerta",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = alert.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = alert.resumen,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clickable(onClick = onOpenSource)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Verificar en ${alert.fuenteNombre}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PagerFooter(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 64.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onPrev, enabled = currentPage > 0) {
            Text("← Anterior")
        }
        Text(
            text = "Página ${currentPage + 1} de $totalPages",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onNext, enabled = currentPage < totalPages - 1) {
            Text("Siguiente →")
        }
    }
}
