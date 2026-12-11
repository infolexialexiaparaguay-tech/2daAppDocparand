package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.LegalFrameworkContent
import com.example.data.model.LexParaguayCatalog
import com.example.data.model.OfficialSource
import com.example.data.model.PlanTier
import com.example.data.model.SavedCalculation
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.security.BiometricHelper
import com.example.ui.components.CompactPillTabRow
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.findFragmentActivity
import com.example.ui.components.openExternalSafely
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.viewmodel.UiState
import com.example.util.ExportHelper
import com.example.util.NotificationHelper

@Composable
fun AccountAndSourcesScreen(
    initialSubTab: Int,
    navGeneration: Int = 0,
    userProfileState: UiState<UserProfile?>,
    casesState: UiState<List<LegalCase>>,
    calculationsState: UiState<List<SavedCalculation>>,
    alertsState: UiState<List<LegalAlert>>,
    localBiometricEnabled: Boolean,
    localDailyReminder: Boolean,
    onSubTabChange: (Int) -> Unit = {},
    onToggleBiometric: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSaveProfileSettings: (String, UserRole, Boolean, Boolean) -> Unit,
    onSelectPlan: (PlanTier) -> Unit,
    onClearChatHistory: () -> Unit,
    onOpenLegalFramework: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by rememberSaveable(initialSubTab, navGeneration) { mutableIntStateOf(initialSubTab) }

    val openUrlSafely: (String) -> Unit = { url ->
        if (!openExternalSafely(context, url)) {
            onShowMessage("No se encontró una aplicación compatible para abrir el enlace.")
        }
    }

    val profile = (userProfileState as? UiState.Success)?.data
    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val calculations = (calculationsState as? UiState.Success)?.data ?: emptyList()
    val alerts = (alertsState as? UiState.Success)?.data ?: emptyList()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.showLegalNotification(
                context,
                "Recordatorios LEX IA activos",
                "Recibirás avisos diarios sobre vencimientos procesales y novedades BACN/CSJ."
            )
            onShowMessage("Permiso de notificaciones concedido.")
        } else {
            onShowMessage("Permiso de notificaciones denegado por el sistema.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CompactPillTabRow(
            tabs = listOf("Fuentes", "Planes", "Cuenta", "Firma Web"),
            selectedIndex = subTab,
            onSelect = {
                subTab = it
                onSubTabChange(it)
            }
        )

        Box(modifier = Modifier.weight(1f)) {
            when (subTab) {
                0 -> SourcesPane(onOpenUrl = openUrlSafely)
                1 -> PlansAndProtocolPane(
                    activePlan = profile?.planEnum(),
                    onSelectPlan = onSelectPlan
                )
                2 -> AccountSecurityPane(
                    profile = profile,
                    cases = cases,
                    calculations = calculations,
                    alerts = alerts,
                    localBiometricEnabled = localBiometricEnabled,
                    localDailyReminder = localDailyReminder,
                    onToggleBiometric = onToggleBiometric,
                    onToggleReminder = onToggleReminder,
                    onSaveProfileSettings = onSaveProfileSettings,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onExportPdf = {
                        ExportHelper.exportReportPdf(
                            context,
                            profile?.displayName ?: "Profesional",
                            cases,
                            calculations,
                            alerts
                        ).onSuccess { shareIntent ->
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Exportar PDF")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure {
                                onShowMessage("No se encontró una aplicación para compartir PDF.")
                            }
                        }.onFailure { onShowMessage(it.localizedMessage ?: "Error PDF") }
                    },
                    onExportCsv = {
                        ExportHelper.exportReportCsv(context, cases, calculations, alerts)
                            .onSuccess { shareIntent ->
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Exportar CSV")
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    onShowMessage("No se encontró una aplicación para compartir CSV.")
                                }
                            }.onFailure { onShowMessage(it.localizedMessage ?: "Error CSV") }
                    },
                    onClearChatHistory = onClearChatHistory,
                    onOpenLegalFramework = onOpenLegalFramework,
                    onOpenUrl = openUrlSafely,
                    onSignOut = onSignOut,
                    onShowMessage = onShowMessage
                )
                else -> InstitutionalWebShowcasePane(
                    onOpenUrl = openUrlSafely,
                    onOpenLegalFramework = onOpenLegalFramework
                )
            }
        }
    }
}

@Composable
private fun SourcesPane(onOpenUrl: (String) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val all = LexParaguayCatalog.officialSources

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Fuentes oficiales del Estado paraguayo",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "LEX IA PARAGUAY orienta y resume. La fuente oficial manda. Toca cualquier portal para verificar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = page == 0, onClick = { page = 0 }, label = { Text("1 – 4") })
                FilterChip(selected = page == 1, onClick = { page = 1 }, label = { Text("5 – 8") })
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 680.dp
            val itemsToShow = if (isWide) all else all.drop(page * 4).take(4)
            val cols = if (isWide) 2 else 1
            val rows = itemsToShow.chunked(cols)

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
                        rowItems.forEach { src ->
                            SourceTileCard(
                                src = src,
                                onClick = { onOpenUrl(src.url) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceTileCard(
    src: OfficialSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = src.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = src.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = src.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.Default.OpenInNew,
                contentDescription = "Abrir ${src.name}",
                tint = GoldDeep,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PlansAndProtocolPane(
    activePlan: PlanTier?,
    onSelectPlan: (PlanTier) -> Unit
) {
    val tiers = remember { PlanTier.entries.filter { it != PlanTier.FREE } }
    var selectedSection by rememberSaveable { mutableIntStateOf(1) } // 0 = Honorarios Pro, 1 = Jurisprudencia, 2 = Miembro Fundador, 3 = Protocolo LEX IA

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Planes en Guaraníes (IVA incluido)",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tiers.forEachIndexed { idx, plan ->
                FilterChip(
                    selected = selectedSection == idx,
                    onClick = { selectedSection = idx },
                    label = { Text(plan.title.removePrefix("LEX IA ")) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary,
                        selectedLabelColor = Color(0xFF1A1408)
                    )
                )
            }
            FilterChip(
                selected = selectedSection == 3,
                onClick = { selectedSection = 3 },
                label = { Text("Protocolo LEX IA") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldPrimary,
                    selectedLabelColor = Color(0xFF1A1408)
                )
            )
        }

        if (selectedSection in 0..2) {
            val plan = tiers[selectedSection]
            val isSelected = activePlan == plan
            val isFounder = plan == PlanTier.MIEMBRO_FUNDADOR

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isFounder) Navy900 else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isFounder) LineNavyGold else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (isFounder) Color(0xFFF6EFDD) else MaterialTheme.colorScheme.onSurface
                            )
                            if (plan.highlight) {
                                Surface(
                                    color = GoldPrimary,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        "Más elegido",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1A1408),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${plan.priceGs} · ${plan.cadence}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isFounder) GoldLight else GoldDeep
                        )

                        HorizontalDivider(
                            color = if (isFounder) LineNavyGold else MaterialTheme.colorScheme.outlineVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            plan.features.forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isFounder) GoldLight else GoldDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = feat,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isFounder) Color(0xFFF0E6D2) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    GoldPrimaryButton(
                        text = if (isSelected) "Plan Activo en Perfil" else "Seleccionar ${plan.title}",
                        onClick = { onSelectPlan(plan) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Protocolo LEX IA", style = MaterialTheme.typography.titleLarge)
                    LexParaguayCatalog.protocolRules.forEach { rule ->
                        Text("✓ $rule", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Normativa de referencia", style = MaterialTheme.typography.titleLarge)
                    LexParaguayCatalog.referenceNorms.forEach { norm ->
                        Text("• $norm", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountSecurityPane(
    profile: UserProfile?,
    cases: List<LegalCase>,
    calculations: List<SavedCalculation>,
    alerts: List<LegalAlert>,
    localBiometricEnabled: Boolean,
    localDailyReminder: Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSaveProfileSettings: (String, UserRole, Boolean, Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onClearChatHistory: () -> Unit,
    onOpenLegalFramework: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var accountSubView by rememberSaveable { mutableIntStateOf(0) } // 0 = Perfil & Rol, 1 = Seguridad & Exportar
    var nameDraft by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Profesional Legal")
    }
    var roleDraft by remember(profile?.role) {
        mutableStateOf(profile?.roleEnum() ?: UserRole.ABOGADO)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = accountSubView == 0,
                        onClick = { accountSubView = 0 },
                        label = { Text("Perfil y Rol") }
                    )
                    FilterChip(
                        selected = accountSubView == 1,
                        onClick = { accountSubView = 1 },
                        label = { Text("Biometría y Exportación") }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isWide || accountSubView == 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = GoldDeep)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(profile?.displayName ?: "Cuenta Google", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = profile?.email ?: "Autenticado con Google",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    label = { Text("Nombre profesional") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Rol en el estudio / plataforma", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    UserRole.entries.forEach { r ->
                                        FilterChip(
                                            selected = roleDraft == r,
                                            onClick = { roleDraft = r },
                                            label = { Text(r.label) }
                                        )
                                    }
                                }
                                Text(
                                    text = roleDraft.permissionsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            GoldPrimaryButton(
                                text = "Guardar rol y perfil",
                                onClick = {
                                    val cleanName = nameDraft.trim()
                                    if (cleanName.isEmpty()) {
                                        onShowMessage("Ingresa un nombre profesional válido.")
                                    } else {
                                        onSaveProfileSettings(
                                            cleanName,
                                            roleDraft,
                                            localBiometricEnabled,
                                            localDailyReminder
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (isWide || accountSubView == 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Seguridad Biométrica y Alertas", style = MaterialTheme.typography.titleLarge)

                                val safeName = nameDraft.trim().ifEmpty {
                                    profile?.displayName?.takeIf { it.isNotBlank() } ?: "Profesional Legal"
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = GoldDeep)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("Bloqueo biométrico", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "Solicita huella o PIN al abrir la app",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = localBiometricEnabled,
                                        onCheckedChange = { enable ->
                                            val activity = context.findFragmentActivity()
                                            if (enable && activity != null && BiometricHelper.isBiometricOrDeviceCredentialAvailable(activity)) {
                                                BiometricHelper.authenticate(
                                                    activity = activity,
                                                    title = "Activar Protección Biométrica",
                                                    subtitle = "Verifica tu huella o PIN para activar el bloqueo",
                                                    onSuccess = {
                                                        onToggleBiometric(true)
                                                        onSaveProfileSettings(safeName, roleDraft, true, localDailyReminder)
                                                    },
                                                    onError = { msg -> onShowMessage(msg) }
                                                )
                                            } else {
                                                onToggleBiometric(enable)
                                                onSaveProfileSettings(safeName, roleDraft, enable, localDailyReminder)
                                            }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Notifications, contentDescription = null, tint = GoldDeep)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("Recordatorios diarios", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "Avisos de plazos y cambios legales",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = localDailyReminder,
                                        onCheckedChange = { enable ->
                                            onToggleReminder(enable)
                                            onSaveProfileSettings(safeName, roleDraft, localBiometricEnabled, enable)
                                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !NotificationHelper.hasNotificationPermission(context)
                                            ) {
                                                onRequestNotificationPermission()
                                            }
                                        }
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            onRequestNotificationPermission()
                                        } else {
                                            NotificationHelper.showLegalNotification(
                                                context,
                                                "Recordatorio LEX IA PARAGUAY",
                                                "Control de actuaciones CSJ (7:01, 9:30, 13:01) activo."
                                            )
                                            onShowMessage("Notificación de prueba enviada.")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(11.dp)
                                ) {
                                    Text("Probar notificación de recordatorio")
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenLegalFramework,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Marco Legal", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onClearChatHistory,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Borrar Chat", maxLines = 1)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onExportPdf,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("PDF Total")
                                    }
                                    OutlinedButton(
                                        onClick = onExportCsv,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("CSV Total")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun InstitutionalWebShowcasePane(
    onOpenUrl: (String) -> Unit,
    onOpenLegalFramework: () -> Unit
) {
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Visión, 1 = Servicios, 2 = Clientes, 3 = Contacto

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Visión", "Servicios legales", "Clientes", "Contacto").forEachIndexed { idx, label ->
                FilterChip(
                    selected = sectionIndex == idx,
                    onClick = { sectionIndex = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary,
                        selectedLabelColor = Color(0xFF1A1408)
                    )
                )
            }
        }

        val bgRes = when (sectionIndex) {
            0 -> R.drawable.photo_recepcion_sede
            1 -> R.drawable.photo_estatua_justicia
            2 -> R.drawable.photo_distrito_corporativo
            else -> R.drawable.photo_biblioteca_juridica
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, LineNavyGold, RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = "Sección institucional LexIAParaguay",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Navy950.copy(alpha = 0.94f),
                            0.60f to Navy900.copy(alpha = 0.78f),
                            1.0f to Navy900.copy(alpha = 0.35f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (sectionIndex) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "ESTUDIO JURÍDICO CORPORATIVO",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                letterSpacing = 1.8.sp
                            )
                            Text(
                                text = "Nuestra visión, tu confianza",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF6EFDD)
                            )
                            Text(
                                text = "Excelencia legal, compromiso empresarial. En LexIAParaguay combinamos experiencia, innovación y compromiso para brindar soluciones legales efectivas en el entorno paraguayo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4CCBA)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column {
                                Text("+15", style = MaterialTheme.typography.headlineSmall, color = GoldLight)
                                Text("Años de experiencia", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC3BCA9))
                            }
                            Column {
                                Text("+200", style = MaterialTheme.typography.headlineSmall, color = GoldLight)
                                Text("Clientes atendidos", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC3BCA9))
                            }
                            Column {
                                Text("100%", style = MaterialTheme.typography.headlineSmall, color = GoldLight)
                                Text("Compromiso", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC3BCA9))
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SERVICIOS LEGALES",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                letterSpacing = 1.8.sp
                            )
                            Text(
                                text = "Soluciones jurídicas para un mundo empresarial",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFF6EFDD)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val services = listOf(
                                "Derecho Corporativo",
                                "Derecho Comercial y Contractual",
                                "Fusiones y Adquisiciones",
                                "Derecho Tributario y Fiscal",
                                "Litigios y Arbitraje",
                                "Asesoría en Cumplimiento"
                            )
                            services.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { svc ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Navy800.copy(alpha = 0.75f),
                                            border = BorderStroke(1.dp, LineNavyGold),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = svc,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFF0E9D8),
                                                modifier = Modifier.padding(10.dp),
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Compromiso. Estrategia. Resultados.",
                            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                            color = GoldLight
                        )
                    }

                    2 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "CLIENTES Y EMPRESAS",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                letterSpacing = 1.8.sp
                            )
                            Text(
                                text = "Grandes empresas confían en nosotros",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFF6EFDD)
                            )
                            Text(
                                text = "Acompañamos el crecimiento de empresas líderes en Paraguay y la región, construyendo relaciones de largo plazo basadas en la confianza.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD4CCBA)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val clients = listOf(
                                "Grupo Mercosur" to "Industria",
                                "Financiera Sur" to "Finanzas",
                                "Energía Central" to "Energía",
                                "Construpar" to "Construcción",
                                "Litoral Trade" to "Comercio exterior",
                                "Servicios del Este" to "Logística"
                            )
                            clients.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (name, sector) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Navy950.copy(alpha = 0.65f),
                                            border = BorderStroke(1.dp, LineNavyGold),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(name, style = MaterialTheme.typography.titleSmall, color = Color(0xFFF0E9D8))
                                                Text(sector.uppercase(), style = MaterialTheme.typography.labelSmall, color = GoldLight)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "TITULAR Y RESPONSABLE · CONTACTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                letterSpacing = 1.8.sp
                            )
                            Text(
                                text = LegalFrameworkContent.HOLDER_NAME,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFF6EFDD)
                            )
                            Text(
                                text = "C.I. ${LegalFrameworkContent.HOLDER_CI} · RUC ${LegalFrameworkContent.HOLDER_RUC}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldLight
                            )
                            ContactInfoRow(
                                icon = Icons.Default.Phone,
                                label = "Teléfono / WhatsApp",
                                value = LegalFrameworkContent.HOLDER_PHONE_DISPLAY,
                                onClick = { onOpenUrl(LegalFrameworkContent.HOLDER_WHATSAPP_URL) }
                            )
                            ContactInfoRow(
                                icon = Icons.Default.Email,
                                label = "Correo electrónico / Derechos ARCO",
                                value = LegalFrameworkContent.HOLDER_EMAIL,
                                onClick = {
                                    onOpenUrl("mailto:${LegalFrameworkContent.HOLDER_EMAIL}?subject=Consulta%20LexIAParaguay")
                                }
                            )
                            ContactInfoRow(
                                icon = Icons.Default.LocationOn,
                                label = "Domicilio",
                                value = LegalFrameworkContent.HOLDER_ADDRESS
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoldPrimaryButton(
                                text = "Ver Marco Legal",
                                icon = Icons.Default.Gavel,
                                onClick = onOpenLegalFramework,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onOpenUrl(LegalFrameworkContent.DOMAIN_URL) },
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("www.lexiapy.com ↗", color = GoldLight, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(GoldPrimary.copy(alpha = 0.18f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
        }
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFFF0E9D8))
            Text(value, style = MaterialTheme.typography.bodySmall, color = Color(0xFFC6BFAE))
        }
    }
}
