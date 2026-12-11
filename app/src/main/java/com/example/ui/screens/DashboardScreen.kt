package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CaseCategory
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.SavedCalculation
import com.example.data.model.UserProfile
import com.example.ui.components.CompactPillTabRow
import com.example.ui.components.CorporateToolTile
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.InstitutionalPhotoCard
import com.example.ui.components.InstitutionalStatCard
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.viewmodel.DateRangeFilter
import com.example.ui.viewmodel.UiState
import com.example.util.ExportHelper
import java.util.concurrent.TimeUnit

@Composable
fun DashboardScreen(
    initialSubView: Int = 0,
    navGeneration: Int = 0,
    userProfileState: UiState<UserProfile?>,
    casesState: UiState<List<LegalCase>>,
    calculationsState: UiState<List<SavedCalculation>>,
    alertsState: UiState<List<LegalAlert>>,
    isOnline: Boolean,
    onSubTabChange: (Int) -> Unit = {},
    onNavigateToLexia: () -> Unit,
    onNavigateToCalc: () -> Unit,
    onNavigateToModules: () -> Unit,
    onNavigateToCsjSearch: () -> Unit = onNavigateToModules,
    onNavigateToVigilancia: () -> Unit,
    onNavigateToAlerts: () -> Unit = onNavigateToVigilancia,
    onNavigateToSources: () -> Unit,
    onOpenLegalFramework: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val profile = (userProfileState as? UiState.Success)?.data
    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val calculations = (calculationsState as? UiState.Success)?.data ?: emptyList()
    val alerts = (alertsState as? UiState.Success)?.data ?: emptyList()

    var subView by rememberSaveable(initialSubView, navGeneration) { mutableIntStateOf(initialSubView) }
    var selectedRange by remember { mutableStateOf(DateRangeFilter.DAYS_30) }
    var selectedCategory by remember { mutableStateOf<CaseCategory?>(null) }
    var selectedBarCategory by remember { mutableStateOf<CaseCategory?>(null) }

    val nowMs = System.currentTimeMillis()
    val filteredCases = remember(cases, selectedRange, selectedCategory) {
        cases.filter { item ->
            val inRange = selectedRange.days?.let { days ->
                val ts = (item.updatedAt ?: item.createdAt)?.toDate()?.time ?: nowMs
                nowMs - ts <= TimeUnit.DAYS.toMillis(days.toLong())
            } ?: true
            val inCat = selectedCategory == null || item.categoryEnum() == selectedCategory
            inRange && inCat
        }
    }

    val unreadAlertsCount = alerts.count { !it.leida }
    val totalMontoGs = filteredCases.sumOf { it.montoGs }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CompactPillTabRow(
            tabs = listOf("Resumen del despacho", "Analítica & Exportar", "Entorno e Identidad"),
            selectedIndex = subView,
            onSelect = {
                subView = it
                onSubTabChange(it)
            }
        )

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = subView,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dashboard_subview_transition"
            ) { currentView ->
                when (currentView) {
                    0 -> DashboardSummaryPane(
                        profile = profile,
                        filteredCasesCount = filteredCases.size,
                        totalMontoGs = totalMontoGs,
                        calculationsCount = calculations.size,
                        unreadAlertsCount = unreadAlertsCount,
                        isOnline = isOnline,
                        onNavigateToLexia = onNavigateToLexia,
                        onNavigateToCalc = onNavigateToCalc,
                        onNavigateToModules = onNavigateToModules,
                        onNavigateToCsjSearch = onNavigateToCsjSearch,
                        onNavigateToVigilancia = onNavigateToVigilancia,
                        onNavigateToAlerts = onNavigateToAlerts,
                        onOpenAnalytics = {
                            subView = 1
                            onSubTabChange(1)
                        },
                        onOpenEntorno = {
                            subView = 2
                            onSubTabChange(2)
                        }
                    )

                    1 -> DashboardAnalyticsPane(
                        profileName = profile?.displayName ?: "Profesional Legal",
                        filteredCases = filteredCases,
                        calculations = calculations,
                        alerts = alerts,
                        syncError = (casesState as? UiState.Error)?.message,
                        selectedRange = selectedRange,
                        selectedCategory = selectedCategory,
                        selectedBarCategory = selectedBarCategory,
                        onSelectRange = { selectedRange = it },
                        onSelectCategory = { cat ->
                            selectedCategory = if (selectedCategory == cat) null else cat
                            selectedBarCategory = selectedCategory
                        },
                        onClearCategory = {
                            selectedCategory = null
                            selectedBarCategory = null
                        },
                        onSelectBarCategory = { cat ->
                            selectedBarCategory = if (selectedBarCategory == cat) null else cat
                        },
                        onExportPdf = {
                            ExportHelper.exportReportPdf(
                                context = context,
                                userName = profile?.displayName ?: "Profesional Legal",
                                cases = filteredCases,
                                calculations = calculations,
                                alerts = alerts
                            ).onSuccess { shareIntent ->
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Exportar informe PDF")
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    onShowMessage("No se encontró una aplicación compatible para abrir/compartir PDF.")
                                }
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Error al generar PDF.")
                            }
                        },
                        onExportCsv = {
                            ExportHelper.exportReportCsv(
                                context = context,
                                cases = filteredCases,
                                calculations = calculations,
                                alerts = alerts
                            ).onSuccess { shareIntent ->
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Exportar datos CSV")
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    onShowMessage("No se encontró una aplicación compatible para compartir CSV.")
                                }
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Error al generar CSV.")
                            }
                        }
                    )

                    else -> DashboardIdentityPane(
                        onNavigateToSources = onNavigateToSources,
                        onNavigateToLexia = onNavigateToLexia,
                        onNavigateToVigilancia = onNavigateToVigilancia,
                        onNavigateToModules = onNavigateToModules,
                        onOpenLegalFramework = onOpenLegalFramework
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardSummaryPane(
    profile: UserProfile?,
    filteredCasesCount: Int,
    totalMontoGs: Long,
    calculationsCount: Int,
    unreadAlertsCount: Int,
    isOnline: Boolean,
    onNavigateToLexia: () -> Unit,
    onNavigateToCalc: () -> Unit,
    onNavigateToModules: () -> Unit,
    onNavigateToCsjSearch: () -> Unit,
    onNavigateToVigilancia: () -> Unit,
    onNavigateToAlerts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenEntorno: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val heroHeight = if (maxHeight >= 720.dp) 186.dp else 152.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Banner Hero fotográfico fiel a la maqueta (Sede corporativa al atardecer)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, LineNavyGold, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.photo_hero_sede),
                    contentDescription = "Sede corporativa de LexIAParaguay al atardecer",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Navy950.copy(alpha = 0.40f),
                                0.35f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Navy950.copy(alpha = 0.90f),
                                0.55f to Navy900.copy(alpha = 0.68f),
                                1.0f to Navy900.copy(alpha = 0.22f)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ASISTENTE JURÍDICO INTELIGENTE · PARAGUAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            letterSpacing = 1.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = Navy950.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, LineNavyGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isOnline) "Nube sincronizada" else "Modo sin conexión",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF6EFDD)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Panel del despacho: expedientes, plazos y normativa en un solo entorno",
                        style = if (isWide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF6EFDD),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoldPrimaryButton(
                            text = "Chat Lexia",
                            icon = Icons.Default.AutoAwesome,
                            onClick = onNavigateToLexia,
                            compact = true,
                            modifier = Modifier.testTag("hero_open_lexia_button")
                        )
                        OutlinedButton(
                            onClick = onNavigateToCalc,
                            modifier = Modifier.testTag("hero_calc_button"),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, Color(0xFFF0E6D2).copy(alpha = 0.40f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White.copy(alpha = 0.08f),
                                contentColor = Color(0xFFF0E6D2)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Honorarios", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (isWide) {
                            OutlinedButton(
                                onClick = onNavigateToCsjSearch,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, LineNavyGold),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    contentColor = GoldLight
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fallos CSJ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            Text(
                                text = "Bienvenido, ${profile?.displayName ?: "Profesional"} · ${profile?.roleEnum()?.label ?: "Abogado"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF0E6D2).copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4 Indicadores Estadísticos (4 columnas en tablet / 2x2 en móvil)
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InstitutionalStatCard(
                        title = "Módulos LEX IA",
                        value = "12",
                        subtitle = "+3.000 fallos CSJ",
                        icon = Icons.Default.Description,
                        onClick = onNavigateToModules,
                        modifier = Modifier.weight(1f)
                    )
                    InstitutionalStatCard(
                        title = "Expedientes",
                        value = "$filteredCasesCount",
                        subtitle = ExportHelper.formatGs(totalMontoGs),
                        icon = Icons.Default.FolderCopy,
                        onClick = onNavigateToVigilancia,
                        modifier = Modifier.weight(1f)
                    )
                    InstitutionalStatCard(
                        title = "Cálculos guardados",
                        value = "$calculationsCount",
                        subtitle = "Ley 1376/88 y 213/93",
                        icon = Icons.Default.Calculate,
                        onClick = onNavigateToCalc,
                        modifier = Modifier.weight(1f)
                    )
                    InstitutionalStatCard(
                        title = "Alertas activas",
                        value = "$unreadAlertsCount",
                        subtitle = "Monitoreo 3× diario",
                        icon = Icons.Default.NotificationsActive,
                        onClick = onNavigateToAlerts,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstitutionalStatCard(
                            title = "Módulos LEX IA",
                            value = "12",
                            subtitle = "+3.000 fallos CSJ",
                            icon = Icons.Default.Description,
                            onClick = onNavigateToModules,
                            modifier = Modifier.weight(1f)
                        )
                        InstitutionalStatCard(
                            title = "Expedientes",
                            value = "$filteredCasesCount",
                            subtitle = ExportHelper.formatGs(totalMontoGs),
                            icon = Icons.Default.FolderCopy,
                            onClick = onNavigateToVigilancia,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstitutionalStatCard(
                            title = "Cálculos guardados",
                            value = "$calculationsCount",
                            subtitle = "Ley 1376/88 y 213/93",
                            icon = Icons.Default.Calculate,
                            onClick = onNavigateToCalc,
                            modifier = Modifier.weight(1f)
                        )
                        InstitutionalStatCard(
                            title = "Alertas activas",
                            value = "$unreadAlertsCount",
                            subtitle = "Monitoreo 3× diario",
                            icon = Icons.Default.NotificationsActive,
                            onClick = onNavigateToAlerts,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Cabecera sección Accesos de trabajo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accesos de trabajo",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onNavigateToCsjSearch)
                            .testTag("dashboard_csj_search_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fallos CSJ", style = MaterialTheme.typography.labelSmall, color = GoldDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.clickable { onOpenEntorno() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Entorno",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Cuadrícula de herramientas sin scroll (ocupa el resto del alto disponible)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CorporateToolTile(
                            title = "Chat Ley Py",
                            description = "Asistente jurídico multi-turno y análisis de normativa.",
                            icon = Icons.Default.AutoAwesome,
                            onClick = onNavigateToLexia,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Visor de Expedientes",
                            description = "Carpetas, juzgados, partes y control documental.",
                            icon = Icons.Default.FolderCopy,
                            onClick = onNavigateToVigilancia,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Honorarios & Liquidación",
                            description = "Ley N° 1376/88 y Código del Trabajo Ley 213/93.",
                            icon = Icons.Default.EditNote,
                            onClick = onNavigateToCalc,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CorporateToolTile(
                            title = "12 Módulos & Leyes",
                            description = "Buscador normativo, jurisprudencia CSJ y Ley 7593/2025.",
                            icon = Icons.Default.Gavel,
                            onClick = onNavigateToModules,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Plazos procesales",
                            description = "Agenda de términos judiciales y alertas de vencimientos.",
                            icon = Icons.Default.EventAvailable,
                            onClick = onNavigateToAlerts,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Analítica & Reportes",
                            description = "Métricas del despacho, gráficos y exportación PDF/CSV.",
                            icon = Icons.Default.Analytics,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CorporateToolTile(
                            title = "Chat Ley Py",
                            description = "Consultas y análisis IA",
                            icon = Icons.Default.AutoAwesome,
                            onClick = onNavigateToLexia,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Expedientes CSJ",
                            description = "Carpetas y seguimiento",
                            icon = Icons.Default.FolderCopy,
                            onClick = onNavigateToVigilancia,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CorporateToolTile(
                            title = "Calculadoras",
                            description = "Ley 1376/88 y 213/93",
                            icon = Icons.Default.Calculate,
                            onClick = onNavigateToCalc,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "12 Módulos LEX IA",
                            description = "Leyes y herramientas",
                            icon = Icons.Default.Gavel,
                            onClick = onNavigateToModules,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CorporateToolTile(
                            title = "Plazos & Alertas",
                            description = "Vencimientos 3× día",
                            icon = Icons.Default.EventAvailable,
                            onClick = onNavigateToAlerts,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CorporateToolTile(
                            title = "Analítica & PDF",
                            description = "Gráficos y reportes",
                            icon = Icons.Default.Analytics,
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardAnalyticsPane(
    profileName: String,
    filteredCases: List<LegalCase>,
    calculations: List<SavedCalculation>,
    alerts: List<LegalAlert>,
    syncError: String?,
    selectedRange: DateRangeFilter,
    selectedCategory: CaseCategory?,
    selectedBarCategory: CaseCategory?,
    onSelectRange: (DateRangeFilter) -> Unit,
    onSelectCategory: (CaseCategory) -> Unit,
    onClearCategory: () -> Unit,
    onSelectBarCategory: (CaseCategory) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tablero de Estadísticas · $profileName",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Distribución por fuero, rango de fechas y exportación integral",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${filteredCases.size} causas · ${calculations.size} cálc.",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Filtros de fecha y categoría
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DateRangeFilter.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { onSelectRange(range) },
                        label = { Text(range.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = Color(0xFF1A1408)
                        )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = onClearCategory,
                    label = { Text("Todas") }
                )
                CaseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.label) }
                    )
                }
            }

            val categoryCounts = remember(filteredCases) {
                CaseCategory.entries.map { cat ->
                    cat to filteredCases.count { it.categoryEnum() == cat }
                }
            }
            val maxCount = (categoryCounts.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
            val barColor = GoldPrimary
            val barActiveColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.outlineVariant

            if (syncError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Área central del gráfico proporcional (sin scroll)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (filteredCases.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (calculations.isEmpty()) {
                                    "Aún no registraste expedientes ni cálculos en este periodo."
                                } else {
                                    "Sin expedientes en este filtro (${calculations.size} cálculos guardados listos para exportar)."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Registra un expediente en Vigilancia o ajusta los filtros superiores para visualizar la distribución por fuero.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = 4.dp)
                        ) {
                            val barCount = categoryCounts.size
                            val slotWidth = size.width / barCount
                            val barWidth = slotWidth * 0.48f
                            val chartHeight = (size.height - 12.dp.toPx()).coerceAtLeast(40f)

                            categoryCounts.forEachIndexed { idx, (cat, count) ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 6.dp.toPx()),
                                    size = Size(barWidth, chartHeight),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                val fillRatio = count.toFloat() / maxCount.toFloat()
                                val barH = (chartHeight * fillRatio).coerceAtLeast(if (count > 0) 14f else 0f)
                                if (barH > 0f) {
                                    val topY = 6.dp.toPx() + (chartHeight - barH)
                                    drawRoundRect(
                                        color = if (selectedBarCategory == cat) barActiveColor else barColor,
                                        topLeft = Offset(x, topY),
                                        size = Size(barWidth, barH),
                                        cornerRadius = CornerRadius(14f, 14f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            categoryCounts.forEach { (cat, count) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectBarCategory(cat) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = cat.name.take(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = selectedBarCategory != null) {
                            selectedBarCategory?.let { cat ->
                                val catCases = filteredCases.filter { it.categoryEnum() == cat }
                                val catSum = catCases.sumOf { it.montoGs }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${cat.label}: ${catCases.size} expediente(s) · Cuantía acumulada ${ExportHelper.formatGs(catSum)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Botones Exportar PDF y Exportar CSV fijos en la base
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoldPrimaryButton(
                    text = "Exportar PDF",
                    icon = Icons.Default.PictureAsPdf,
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_pdf_button")
                )
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_button"),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar CSV", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DashboardIdentityPane(
    onNavigateToSources: () -> Unit,
    onNavigateToLexia: () -> Unit,
    onNavigateToVigilancia: () -> Unit,
    onNavigateToModules: () -> Unit,
    onOpenLegalFramework: () -> Unit
) {
    var galleryPage by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "IDENTIDAD CORPORATIVA",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDeep,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Un entorno jurídico a la altura de tus desafíos",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = galleryPage == 0,
                    onClick = { galleryPage = 0 },
                    label = { Text("Entorno") }
                )
                FilterChip(
                    selected = galleryPage == 1,
                    onClick = { galleryPage = 1 },
                    label = { Text("Sede & Firma") }
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val isWide = maxWidth >= 680.dp

            if (galleryPage == 0) {
                // Entorno institucional: 3 tarjetas fotográficas de la maqueta
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_espacios_ejecutivos,
                            title = "Espacios ejecutivos",
                            subtitle = "Una atmósfera de trabajo profesional y organizada.",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onNavigateToVigilancia
                        )
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_sala_juntas,
                            title = "Estrategia legal",
                            subtitle = "Herramientas para decisiones jurídicas informadas.",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onNavigateToLexia
                        )
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_distrito_corporativo,
                            title = "Empresas y clientes",
                            subtitle = "Soluciones jurídicas para organizaciones.",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onNavigateToSources
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_espacios_ejecutivos,
                            title = "Espacios ejecutivos",
                            subtitle = "Una atmósfera de trabajo profesional y organizada.",
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            onClick = onNavigateToVigilancia
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InstitutionalPhotoCard(
                                drawableRes = R.drawable.photo_sala_juntas,
                                title = "Estrategia legal",
                                subtitle = "Decisiones informadas.",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = onNavigateToLexia
                            )
                            InstitutionalPhotoCard(
                                drawableRes = R.drawable.photo_distrito_corporativo,
                                title = "Empresas y clientes",
                                subtitle = "Soluciones corporativas.",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = onNavigateToSources
                            )
                        }
                    }
                }
            } else {
                // Sede institucional + Biblioteca jurídica + Estatua de la justicia
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InstitutionalPhotoCard(
                        drawableRes = R.drawable.photo_recepcion_sede,
                        eyebrow = "Titularidad y Dirección",
                        title = "Abg. Cristhian Paranderi · LexIAParaguay",
                        subtitle = "Barrio Zeballos Cué, Asunción · RUC 4556546-5 · Tocar para Marco Legal",
                        modifier = Modifier.fillMaxWidth().weight(1.1f),
                        onClick = onOpenLegalFramework
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_biblioteca_juridica,
                            title = "Biblioteca jurídica",
                            subtitle = "Archivo, doctrina y 12 módulos LEX IA.",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onNavigateToModules
                        )
                        InstitutionalPhotoCard(
                            drawableRes = R.drawable.photo_estatua_justicia,
                            title = "Servicios legales",
                            subtitle = "Corporativo, laboral, tributario y arbitraje.",
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = onNavigateToSources
                        )
                    }
                }
            }
        }

        // Pie institucional compacto
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenLegalFramework)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "© 2026 LexIAParaguay · Abg. Cristhian Paranderi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Marco Legal y Privacidad ↗",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDeep,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
