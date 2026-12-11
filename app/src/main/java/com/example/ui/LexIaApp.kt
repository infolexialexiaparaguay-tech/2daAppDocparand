package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.LexParaguayCatalog
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.LegalRepository
import com.example.data.repository.LexiaAiRepository
import com.example.ui.auth.signOut
import com.example.ui.components.LegalFrameworkDialog
import com.example.ui.components.LexIaScalesMark
import com.example.ui.components.SidebarNavRow
import com.example.ui.components.openExternalSafely
import com.example.ui.screens.AccountAndSourcesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LexiaChatScreen
import com.example.ui.screens.ModulesAndCalcScreen
import com.example.ui.screens.VigilanciaScreen
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.SidebarDark
import com.example.ui.theme.SidebarText
import com.example.ui.viewmodel.LexIaViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ConnectivityObserver
import com.example.util.NotificationHelper
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    PANEL("Principal", Icons.Default.Dashboard),
    LEXIA("Chat Lexia", Icons.Default.AutoAwesome),
    MODULOS("Módulos", Icons.Default.GridView),
    VIGILANCIA("Expedientes", Icons.Default.FolderShared),
    CUENTA("Cuenta", Icons.Default.AccountCircle)
}

private enum class SidebarEntryId {
    PRINCIPAL,
    DASHBOARD,
    CHAT_LEY_PY,
    EXPEDIENTES,
    REDACTOR,
    LEYES,
    FALLOS_CSJ,
    PORTALES,
    PLAZOS,
    ANALITICA,
    NOTAS,
    ADMINISTRACION,
    BOVEDA,
    MARCO_LEGAL
}

@Composable
fun LexIaMainShell(
    currentUserId: String,
    isDarkMode: Boolean,
    prefsStore: UserPreferencesStore,
    onToggleTheme: (ThemePreference) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LexIaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = LegalRepository(app)
                val aiRepo = LexiaAiRepository()
                LexIaViewModel(repo, aiRepo, currentUserId)
            }
        }
    )

    val connectivityObserver = remember(context) { ConnectivityObserver(context) }
    val isOnline by connectivityObserver.observeIsOnline().collectAsStateWithLifecycle(initialValue = true)
    val localBiometric by prefsStore.biometricLockLocal.collectAsStateWithLifecycle(initialValue = false)
    val localReminder by prefsStore.dailyReminderLocal.collectAsStateWithLifecycle(initialValue = true)

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val calculationsState by viewModel.calculationsState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val selectedAiMode by viewModel.selectedAiMode.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val moduleAiState by viewModel.moduleAiState.collectAsStateWithLifecycle()
    val liveVoiceActive by viewModel.liveVoiceActive.collectAsStateWithLifecycle()
    val liveVoiceStatus by viewModel.liveVoiceStatus.collectAsStateWithLifecycle()
    val csjSearchState by viewModel.csjSearchState.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.PANEL) }
    var panelSubView by rememberSaveable { mutableIntStateOf(0) }
    var modulesSubTab by rememberSaveable { mutableIntStateOf(0) }
    var calcSubMode by rememberSaveable { mutableIntStateOf(0) }
    var vigilanciaSubTab by rememberSaveable { mutableIntStateOf(0) }
    var accountSubTab by rememberSaveable { mutableIntStateOf(0) }
    var navGeneration by rememberSaveable { mutableIntStateOf(0) }
    var activeSidebarId by rememberSaveable { mutableStateOf(SidebarEntryId.PRINCIPAL) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showLegalFrameworkDialog by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val openUrlSafely: (String) -> Unit = { url ->
        if (!openExternalSafely(context, url)) {
            scope.launch { snackbarHostState.showSnackbar("No se encontró un navegador para abrir $url") }
        }
    }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    BackHandler(enabled = activeTab != MainTab.PANEL || panelSubView != 0) {
        if (activeTab == MainTab.PANEL && panelSubView != 0) {
            panelSubView = 0
            navGeneration++
            activeSidebarId = SidebarEntryId.PRINCIPAL
        } else {
            activeTab = MainTab.PANEL
            panelSubView = 0
            navGeneration++
            activeSidebarId = SidebarEntryId.PRINCIPAL
        }
    }

    fun navigateQuick(tab: MainTab, sub: Int) {
        navGeneration++
        when (tab) {
            MainTab.PANEL -> {
                panelSubView = sub
                activeTab = MainTab.PANEL
                activeSidebarId = when (sub) {
                    1 -> SidebarEntryId.ANALITICA
                    2 -> SidebarEntryId.NOTAS
                    else -> SidebarEntryId.PRINCIPAL
                }
            }
            MainTab.LEXIA -> {
                activeTab = MainTab.LEXIA
                activeSidebarId = SidebarEntryId.CHAT_LEY_PY
            }
            MainTab.MODULOS -> {
                calcSubMode = 0
                modulesSubTab = sub
                activeTab = MainTab.MODULOS
                activeSidebarId = when (sub) {
                    1 -> SidebarEntryId.REDACTOR
                    2 -> SidebarEntryId.FALLOS_CSJ
                    else -> SidebarEntryId.LEYES
                }
            }
            MainTab.VIGILANCIA -> {
                vigilanciaSubTab = sub
                activeTab = MainTab.VIGILANCIA
                activeSidebarId = if (sub == 1) SidebarEntryId.PLAZOS else SidebarEntryId.EXPEDIENTES
            }
            MainTab.CUENTA -> {
                accountSubTab = sub
                activeTab = MainTab.CUENTA
                activeSidebarId = when (sub) {
                    0 -> SidebarEntryId.PORTALES
                    1 -> SidebarEntryId.ADMINISTRACION
                    else -> SidebarEntryId.BOVEDA
                }
            }
        }
    }

    fun selectSidebar(entry: SidebarEntryId) {
        if (entry == SidebarEntryId.MARCO_LEGAL) {
            showLegalFrameworkDialog = true
            return
        }
        activeSidebarId = entry
        navGeneration++
        when (entry) {
            SidebarEntryId.PRINCIPAL -> {
                panelSubView = 0
                activeTab = MainTab.PANEL
            }
            SidebarEntryId.DASHBOARD, SidebarEntryId.ANALITICA -> {
                panelSubView = 1
                activeTab = MainTab.PANEL
            }
            SidebarEntryId.NOTAS -> {
                panelSubView = 2
                activeTab = MainTab.PANEL
            }
            SidebarEntryId.CHAT_LEY_PY -> activeTab = MainTab.LEXIA
            SidebarEntryId.EXPEDIENTES -> {
                vigilanciaSubTab = 0
                activeTab = MainTab.VIGILANCIA
            }
            SidebarEntryId.PLAZOS -> {
                vigilanciaSubTab = 1
                activeTab = MainTab.VIGILANCIA
            }
            SidebarEntryId.REDACTOR -> {
                calcSubMode = 0
                modulesSubTab = 1
                activeTab = MainTab.MODULOS
            }
            SidebarEntryId.LEYES -> {
                modulesSubTab = 0
                activeTab = MainTab.MODULOS
            }
            SidebarEntryId.FALLOS_CSJ -> {
                modulesSubTab = 2
                activeTab = MainTab.MODULOS
            }
            SidebarEntryId.PORTALES -> {
                accountSubTab = 0
                activeTab = MainTab.CUENTA
            }
            SidebarEntryId.ADMINISTRACION -> {
                accountSubTab = 1
                activeTab = MainTab.CUENTA
            }
            SidebarEntryId.BOVEDA -> {
                accountSubTab = 2
                activeTab = MainTab.CUENTA
            }
            SidebarEntryId.MARCO_LEGAL -> Unit
        }
    }

    val profile = (userProfileState as? UiState.Success)?.data
    val unreadAlerts = ((alertsState as? UiState.Success)?.data ?: emptyList()).count { !it.leida }

    // Tiempo real: avisa apenas llega una alerta nueva desde Firestore (otro dispositivo o servidor).
    val alertsEnabled = profile?.alertsEnabled ?: true
    val seenAlertIds = remember(currentUserId) { mutableSetOf<String>() }
    var alertsPrimed by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(alertsState, alertsEnabled) {
        val loaded = (alertsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!alertsPrimed) {
            loaded.forEach { seenAlertIds.add(it.id) }
            alertsPrimed = true
            return@LaunchedEffect
        }
        val newAlerts = loaded.filter { alert ->
            alert.id.isNotBlank() && seenAlertIds.add(alert.id) && !alert.leida
        }
        if (alertsEnabled && newAlerts.isNotEmpty()) {
            newAlerts.take(3).forEach { alert ->
                NotificationHelper.showLegalNotification(
                    context = context,
                    title = alert.titulo,
                    body = alert.resumen
                )
            }
        }
    }

    val breadcrumbSection = when (activeTab) {
        MainTab.PANEL -> when (panelSubView) {
            0 -> "Principal"
            1 -> "Analítica"
            else -> "Entorno institucional"
        }
        MainTab.LEXIA -> "Chat Ley Py"
        MainTab.MODULOS -> when (modulesSubTab) {
            0 -> "Leyes & Módulos"
            1 -> "Calculadoras"
            else -> "Fallos Recientes CSJ"
        }
        MainTab.VIGILANCIA -> if (vigilanciaSubTab == 0) "Visor de Expedientes" else "Plazos y Alertas"
        MainTab.CUENTA -> when (accountSubTab) {
            0 -> "Portales oficiales"
            1 -> "Planes & Protocolo"
            2 -> "Cuenta y Seguridad"
            else -> "Firma Web"
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        val showSearchPillWide = maxWidth >= 820.dp

        if (isWideScreen) {
            // Maqueta de escritorio/tablet: Barra lateral vertical fija (#161A20) + Área principal completa sin scroll
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.navigationBars
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CorporateSidebar(
                        activeEntry = activeSidebarId,
                        onSelectEntry = { selectSidebar(it) },
                        onOpenWebsite = { openUrlSafely("https://www.lexiapy.com") },
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        CorporateTopBar(
                            breadcrumbSection = breadcrumbSection,
                            userName = profile?.displayName ?: "Profesional jurídico",
                            userRole = profile?.roleEnum()?.label ?: "Abogado",
                            unreadAlertsCount = unreadAlerts,
                            isDarkMode = isDarkMode,
                            showMenuButton = false,
                            showSearchPill = showSearchPillWide,
                            onOpenDrawer = {},
                            onOpenSearch = { navigateQuick(MainTab.MODULOS, 2) },
                            onOpenAlerts = { navigateQuick(MainTab.VIGILANCIA, 1) },
                            onOpenHelp = { showHelpDialog = true },
                            onToggleTheme = {
                                onToggleTheme(if (isDarkMode) ThemePreference.LIGHT else ThemePreference.DARK)
                            },
                            onOpenProfile = { navigateQuick(MainTab.CUENTA, 2) },
                            onNavigateQuick = { tab, sub -> navigateQuick(tab, sub) },
                            onOpenLegalFramework = { showLegalFrameworkDialog = true },
                            onOpenUrl = openUrlSafely
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            MainTabContent(
                                activeTab = activeTab,
                                panelSubView = panelSubView,
                                modulesSubTab = modulesSubTab,
                                calcSubMode = calcSubMode,
                                vigilanciaSubTab = vigilanciaSubTab,
                                accountSubTab = accountSubTab,
                                navGeneration = navGeneration,
                                viewModel = viewModel,
                                userProfileState = userProfileState,
                                casesState = casesState,
                                calculationsState = calculationsState,
                                alertsState = alertsState,
                                chatMessagesState = chatMessagesState,
                                selectedAiMode = selectedAiMode,
                                streamState = streamState,
                                moduleAiState = moduleAiState,
                                csjSearchState = csjSearchState,
                                liveVoiceActive = liveVoiceActive,
                                liveVoiceStatus = liveVoiceStatus,
                                isOnline = isOnline,
                                localBiometric = localBiometric,
                                localReminder = localReminder,
                                onNavigateTab = { tab -> navigateQuick(tab, 0) },
                                onOpenCalculators = { navigateQuick(MainTab.MODULOS, 1) },
                                onOpenModules = { navigateQuick(MainTab.MODULOS, 0) },
                                onOpenCsjSearch = { navigateQuick(MainTab.MODULOS, 2) },
                                onOpenCases = { navigateQuick(MainTab.VIGILANCIA, 0) },
                                onOpenAlerts = { navigateQuick(MainTab.VIGILANCIA, 1) },
                                onOpenSources = { navigateQuick(MainTab.CUENTA, 0) },
                                onPanelSubTabChanged = { sub ->
                                    panelSubView = sub
                                    activeSidebarId = when (sub) {
                                        1 -> SidebarEntryId.ANALITICA
                                        2 -> SidebarEntryId.NOTAS
                                        else -> SidebarEntryId.PRINCIPAL
                                    }
                                },
                                onModulesSubTabChanged = { sub ->
                                    modulesSubTab = sub
                                    activeSidebarId = when (sub) {
                                        1 -> SidebarEntryId.REDACTOR
                                        2 -> SidebarEntryId.FALLOS_CSJ
                                        else -> SidebarEntryId.LEYES
                                    }
                                },
                                onVigilanciaSubTabChanged = { sub ->
                                    vigilanciaSubTab = sub
                                    activeSidebarId = if (sub == 1) SidebarEntryId.PLAZOS else SidebarEntryId.EXPEDIENTES
                                },
                                onAccountSubTabChanged = { sub ->
                                    accountSubTab = sub
                                    activeSidebarId = when (sub) {
                                        0 -> SidebarEntryId.PORTALES
                                        1 -> SidebarEntryId.ADMINISTRACION
                                        else -> SidebarEntryId.BOVEDA
                                    }
                                },
                                onOpenLegalFramework = { showLegalFrameworkDialog = true },
                                onToggleBiometric = { scope.launch { prefsStore.setBiometricLock(it) } },
                                onToggleReminder = { scope.launch { prefsStore.setDailyReminder(it) } },
                                onSignOut = { signOut(credentialManager, scope) },
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
            }
        } else {
            // Teléfono compacto (< 600dp): ModalNavigationDrawer con el Sidebar completo + TopBar + BottomBar fija sin scroll de página
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = SidebarDark,
                        modifier = Modifier.width(276.dp)
                    ) {
                        CorporateSidebar(
                            activeEntry = activeSidebarId,
                            onSelectEntry = {
                                selectSidebar(it)
                                scope.launch { drawerState.close() }
                            },
                            onOpenWebsite = {
                                scope.launch { drawerState.close() }
                                openUrlSafely("https://www.lexiapy.com")
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .statusBarsPadding()
                        ) {
                            CorporateTopBar(
                                breadcrumbSection = breadcrumbSection,
                                userName = profile?.displayName ?: "Profesional",
                                userRole = profile?.roleEnum()?.label ?: "Abogado",
                                unreadAlertsCount = unreadAlerts,
                                isDarkMode = isDarkMode,
                                showMenuButton = true,
                                showSearchPill = false,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenSearch = { navigateQuick(MainTab.MODULOS, 2) },
                                onOpenAlerts = { navigateQuick(MainTab.VIGILANCIA, 1) },
                                onOpenHelp = { showHelpDialog = true },
                                onToggleTheme = {
                                    onToggleTheme(if (isDarkMode) ThemePreference.LIGHT else ThemePreference.DARK)
                                },
                                onOpenProfile = { navigateQuick(MainTab.CUENTA, 2) },
                                onNavigateQuick = { tab, sub -> navigateQuick(tab, sub) },
                                onOpenLegalFramework = { showLegalFrameworkDialog = true },
                                onOpenUrl = openUrlSafely
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = SidebarDark,
                            contentColor = SidebarText,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = {
                                        val defaultSub = if (tab == MainTab.CUENTA) 2 else 0
                                        navigateQuick(tab, defaultSub)
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF1A1408),
                                        selectedTextColor = GoldLight,
                                        indicatorColor = GoldPrimary,
                                        unselectedIconColor = SidebarText,
                                        unselectedTextColor = SidebarText
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        MainTabContent(
                            activeTab = activeTab,
                            panelSubView = panelSubView,
                            modulesSubTab = modulesSubTab,
                            calcSubMode = calcSubMode,
                            vigilanciaSubTab = vigilanciaSubTab,
                            accountSubTab = accountSubTab,
                            navGeneration = navGeneration,
                            viewModel = viewModel,
                            userProfileState = userProfileState,
                            casesState = casesState,
                            calculationsState = calculationsState,
                            alertsState = alertsState,
                            chatMessagesState = chatMessagesState,
                            selectedAiMode = selectedAiMode,
                            streamState = streamState,
                            moduleAiState = moduleAiState,
                            csjSearchState = csjSearchState,
                            liveVoiceActive = liveVoiceActive,
                            liveVoiceStatus = liveVoiceStatus,
                            isOnline = isOnline,
                            localBiometric = localBiometric,
                            localReminder = localReminder,
                            onNavigateTab = { tab -> navigateQuick(tab, 0) },
                            onOpenCalculators = { navigateQuick(MainTab.MODULOS, 1) },
                            onOpenModules = { navigateQuick(MainTab.MODULOS, 0) },
                            onOpenCsjSearch = { navigateQuick(MainTab.MODULOS, 2) },
                            onOpenCases = { navigateQuick(MainTab.VIGILANCIA, 0) },
                            onOpenAlerts = { navigateQuick(MainTab.VIGILANCIA, 1) },
                            onOpenSources = { navigateQuick(MainTab.CUENTA, 0) },
                            onPanelSubTabChanged = { sub ->
                                panelSubView = sub
                                activeSidebarId = when (sub) {
                                    1 -> SidebarEntryId.ANALITICA
                                    2 -> SidebarEntryId.NOTAS
                                    else -> SidebarEntryId.PRINCIPAL
                                }
                            },
                            onModulesSubTabChanged = { sub ->
                                modulesSubTab = sub
                                activeSidebarId = when (sub) {
                                    1 -> SidebarEntryId.REDACTOR
                                    2 -> SidebarEntryId.FALLOS_CSJ
                                    else -> SidebarEntryId.LEYES
                                }
                            },
                            onVigilanciaSubTabChanged = { sub ->
                                vigilanciaSubTab = sub
                                activeSidebarId = if (sub == 1) SidebarEntryId.PLAZOS else SidebarEntryId.EXPEDIENTES
                            },
                            onAccountSubTabChanged = { sub ->
                                accountSubTab = sub
                                activeSidebarId = when (sub) {
                                    0 -> SidebarEntryId.PORTALES
                                    1 -> SidebarEntryId.ADMINISTRACION
                                    else -> SidebarEntryId.BOVEDA
                                }
                            },
                            onOpenLegalFramework = { showLegalFrameworkDialog = true },
                            onToggleBiometric = { scope.launch { prefsStore.setBiometricLock(it) } },
                            onToggleReminder = { scope.launch { prefsStore.setDailyReminder(it) } },
                            onSignOut = { signOut(credentialManager, scope) },
                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Protocolo LEX IA & Ayuda") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LexParaguayCatalog.protocolRules.forEach { rule ->
                        Text("✓ $rule", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Entendido")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        showLegalFrameworkDialog = true
                    }
                ) {
                    Text("Ver Marco Legal")
                }
            }
        )
    }

    if (showLegalFrameworkDialog) {
        LegalFrameworkDialog(
            onDismiss = { showLegalFrameworkDialog = false },
            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
        )
    }
}

@Composable
private fun CorporateSidebar(
    activeEntry: SidebarEntryId,
    onSelectEntry: (SidebarEntryId) -> Unit,
    onOpenWebsite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(SidebarDark)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            // Identidad superior de la maqueta
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LexIaScalesMark(size = 36.dp)
                Column {
                    Text(
                        text = "LexIAParaguay",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF4ECDA),
                        maxLines = 1
                    )
                    Text(
                        text = "ESTUDIO JURÍDICO CORPORATIVO",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight,
                        letterSpacing = 1.2.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PLATAFORMA",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7E786B),
                letterSpacing = 2.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                SidebarNavRow("Principal", Icons.Default.Home, activeEntry == SidebarEntryId.PRINCIPAL, { onSelectEntry(SidebarEntryId.PRINCIPAL) })
                SidebarNavRow("Dashboard", Icons.Default.Dashboard, activeEntry == SidebarEntryId.DASHBOARD, { onSelectEntry(SidebarEntryId.DASHBOARD) })
                SidebarNavRow("Chat Ley Py", Icons.Default.AutoAwesome, activeEntry == SidebarEntryId.CHAT_LEY_PY, { onSelectEntry(SidebarEntryId.CHAT_LEY_PY) })
                SidebarNavRow("Visor de Expedientes", Icons.Default.Description, activeEntry == SidebarEntryId.EXPEDIENTES, { onSelectEntry(SidebarEntryId.EXPEDIENTES) })
                SidebarNavRow("Redactor / Cálculos", Icons.Default.EditNote, activeEntry == SidebarEntryId.REDACTOR, { onSelectEntry(SidebarEntryId.REDACTOR) })
                SidebarNavRow("Leyes & Módulos (12)", Icons.Default.Gavel, activeEntry == SidebarEntryId.LEYES, { onSelectEntry(SidebarEntryId.LEYES) })
                SidebarNavRow("Fallos CSJ (Búsqueda)", Icons.Default.Search, activeEntry == SidebarEntryId.FALLOS_CSJ, { onSelectEntry(SidebarEntryId.FALLOS_CSJ) })
                SidebarNavRow("Portales oficiales", Icons.Default.Public, activeEntry == SidebarEntryId.PORTALES, { onSelectEntry(SidebarEntryId.PORTALES) })
                SidebarNavRow("Plazos procesales", Icons.Default.EventAvailable, activeEntry == SidebarEntryId.PLAZOS, { onSelectEntry(SidebarEntryId.PLAZOS) })
                SidebarNavRow("Analítica & Reportes", Icons.Default.Analytics, activeEntry == SidebarEntryId.ANALITICA, { onSelectEntry(SidebarEntryId.ANALITICA) })
                SidebarNavRow("Entorno e Identidad", Icons.Default.Description, activeEntry == SidebarEntryId.NOTAS, { onSelectEntry(SidebarEntryId.NOTAS) })
                SidebarNavRow("Planes y Gestión", Icons.Default.Settings, activeEntry == SidebarEntryId.ADMINISTRACION, { onSelectEntry(SidebarEntryId.ADMINISTRACION) })
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SEGURIDAD",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7E786B),
                letterSpacing = 2.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
            SidebarNavRow("Bóveda de seguridad", Icons.Default.VerifiedUser, activeEntry == SidebarEntryId.BOVEDA, { onSelectEntry(SidebarEntryId.BOVEDA) })
            SidebarNavRow("Marco Legal y Privacidad", Icons.Default.Gavel, activeEntry == SidebarEntryId.MARCO_LEGAL, { onSelectEntry(SidebarEntryId.MARCO_LEGAL) })
        }

        // Tarjeta promocional inferior de la maqueta (side-promo)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Navy700, Navy900)))
                .clickable(onClick = onOpenWebsite)
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = "LexIA Paraguay",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFF0E6D2)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Asistencia jurídica inteligente para el ordenamiento de la República del Paraguay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB7B0A0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "www.lexiapy.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldLight
                )
            }
        }
    }
}

@Composable
private fun CorporateTopBar(
    breadcrumbSection: String,
    userName: String,
    userRole: String,
    unreadAlertsCount: Int,
    isDarkMode: Boolean,
    showMenuButton: Boolean,
    showSearchPill: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenHelp: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateQuick: (MainTab, Int) -> Unit,
    onOpenLegalFramework: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showMenuButton) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Default.Menu, contentDescription = "Abrir menú lateral")
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "LexIAParaguay / $breadcrumbSection",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "www.lexiapy.com",
                style = MaterialTheme.typography.labelSmall,
                color = GoldDeep,
                maxLines = 1
            )
        }

        if (showSearchPill) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.clickable(onClick = onOpenSearch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Buscar norma o módulo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Buscar fallos CSJ, normas…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(onClick = onOpenSearch, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar", modifier = Modifier.size(17.dp))
                }
            }
        }

        // Notificaciones
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box {
                IconButton(onClick = onOpenAlerts, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notificaciones", modifier = Modifier.size(17.dp))
                }
                if (unreadAlertsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(7.dp)
                            .background(GoldPrimary, RoundedCornerShape(50))
                    )
                }
            }
        }

        // Ayuda
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            IconButton(onClick = onOpenHelp, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Ayuda", modifier = Modifier.size(17.dp))
            }
        }

        // Modo oscuro / claro
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = if (isDarkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                    tint = GoldDeep,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Perfil de usuario (LP monograma dorado + menú desplegable)
        val initials = remember(userName) {
            userName.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifEmpty { "LP" }
        }

        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .clickable { menuExpanded = true }
                    .testTag("services_dropdown_button")
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(GoldPrimary, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A1408)
                        )
                    }
                    if (showSearchPill) {
                        Column {
                            Text(
                                text = userName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userRole,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Panel y Estadísticas") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.PANEL, 0)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Chat Lexia IA") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.LEXIA, 0)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Los 12 Módulos LEX IA") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.MODULOS, 0)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Búsqueda Avanzada Fallos CSJ") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.MODULOS, 2)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Calculadora Honorarios / Laboral") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.MODULOS, 1)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Vigilancia y Alertas CSJ") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.VIGILANCIA, 0)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Planes y Protocolo LEX IA") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.CUENTA, 1)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Fuentes Oficiales (8 Portales)") },
                    onClick = {
                        menuExpanded = false
                        onNavigateQuick(MainTab.CUENTA, 0)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Perfil y Seguridad Biométrica") },
                    onClick = {
                        menuExpanded = false
                        onOpenProfile()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Política, Privacidad y Términos") },
                    onClick = {
                        menuExpanded = false
                        onOpenLegalFramework()
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("BACN Leyes Paraguayas ↗") },
                    onClick = {
                        menuExpanded = false
                        onOpenUrl("https://www.bacn.gov.py/leyes-paraguayas")
                    }
                )
                DropdownMenuItem(
                    text = { Text("CSJ Jurisprudencia ↗") },
                    onClick = {
                        menuExpanded = false
                        onOpenUrl("https://www.csj.gov.py/jurisprudencia/")
                    }
                )
            }
        }
    }
}

@Composable
private fun MainTabContent(
    activeTab: MainTab,
    panelSubView: Int,
    modulesSubTab: Int,
    calcSubMode: Int,
    vigilanciaSubTab: Int,
    accountSubTab: Int,
    navGeneration: Int,
    viewModel: LexIaViewModel,
    userProfileState: UiState<com.example.data.model.UserProfile?>,
    casesState: UiState<List<com.example.data.model.LegalCase>>,
    calculationsState: UiState<List<com.example.data.model.SavedCalculation>>,
    alertsState: UiState<List<com.example.data.model.LegalAlert>>,
    chatMessagesState: UiState<List<com.example.data.model.ChatMessageRecord>>,
    selectedAiMode: com.example.data.model.LexiaAiMode,
    streamState: com.example.ui.viewmodel.LexiaStreamState,
    moduleAiState: com.example.ui.viewmodel.ModuleAiUiState,
    csjSearchState: com.example.data.model.CsjSearchUiState,
    liveVoiceActive: Boolean,
    liveVoiceStatus: String?,
    isOnline: Boolean,
    localBiometric: Boolean,
    localReminder: Boolean,
    onNavigateTab: (MainTab) -> Unit,
    onOpenCalculators: () -> Unit,
    onOpenModules: () -> Unit,
    onOpenCsjSearch: () -> Unit,
    onOpenCases: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenSources: () -> Unit,
    onPanelSubTabChanged: (Int) -> Unit,
    onModulesSubTabChanged: (Int) -> Unit,
    onVigilanciaSubTabChanged: (Int) -> Unit,
    onAccountSubTabChanged: (Int) -> Unit,
    onOpenLegalFramework: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_transition"
    ) { tab ->
        when (tab) {
            MainTab.PANEL -> DashboardScreen(
                initialSubView = panelSubView,
                navGeneration = navGeneration,
                userProfileState = userProfileState,
                casesState = casesState,
                calculationsState = calculationsState,
                alertsState = alertsState,
                isOnline = isOnline,
                onSubTabChange = onPanelSubTabChanged,
                onNavigateToLexia = { onNavigateTab(MainTab.LEXIA) },
                onNavigateToCalc = onOpenCalculators,
                onNavigateToModules = onOpenModules,
                onNavigateToCsjSearch = onOpenCsjSearch,
                onNavigateToVigilancia = onOpenCases,
                onNavigateToAlerts = onOpenAlerts,
                onNavigateToSources = onOpenSources,
                onOpenLegalFramework = onOpenLegalFramework,
                onShowMessage = onShowMessage
            )

            MainTab.LEXIA -> LexiaChatScreen(
                messagesState = chatMessagesState,
                selectedMode = selectedAiMode,
                streamState = streamState,
                liveVoiceActive = liveVoiceActive,
                liveVoiceStatus = liveVoiceStatus,
                onSelectMode = viewModel::setAiMode,
                onSendPrompt = viewModel::sendLexiaPrompt,
                onClearHistory = viewModel::clearChatHistory,
                onStartLiveVoice = viewModel::startLiveVoice,
                onStopLiveVoice = viewModel::stopLiveVoice,
                onOpenLegalFramework = onOpenLegalFramework,
                onShowMessage = onShowMessage
            )

            MainTab.MODULOS -> ModulesAndCalcScreen(
                initialSubTab = modulesSubTab,
                initialCalcMode = calcSubMode,
                navGeneration = navGeneration,
                calculationsState = calculationsState,
                casesState = casesState,
                alertsState = alertsState,
                moduleAiState = moduleAiState,
                csjSearchState = csjSearchState,
                onSubTabChange = onModulesSubTabChanged,
                onCalculateHonorarios = viewModel::calculateHonorarios,
                onCalculateLaboral = viewModel::calculateLaboral,
                onSaveCalculation = viewModel::saveCalculationToCloud,
                onDeleteCalculation = viewModel::deleteCalculation,
                onRunModuleAi = viewModel::runModuleAiQuery,
                onClearModuleAi = viewModel::clearModuleAiResult,
                onSearchCsj = viewModel::searchCsjJurisprudence,
                onClearCsjSearch = viewModel::clearCsjSearch,
                onSaveCsjFalloAsAlert = viewModel::saveFalloAsAlert,
                onSendToLexia = { prompt ->
                    onNavigateTab(MainTab.LEXIA)
                    viewModel.sendLexiaPrompt(prompt)
                },
                onGoToVigilancia = onOpenCases,
                onShowMessage = onShowMessage
            )

            MainTab.VIGILANCIA -> VigilanciaScreen(
                initialSubTab = vigilanciaSubTab,
                navGeneration = navGeneration,
                casesState = casesState,
                alertsState = alertsState,
                onSubTabChange = onVigilanciaSubTabChanged,
                onAddCase = viewModel::addCase,
                onUpdateCase = viewModel::updateCaseProgress,
                onDeleteCase = viewModel::deleteCase,
                onAddAlert = viewModel::addAlert,
                onToggleAlertRead = viewModel::toggleAlertRead,
                onDeleteAlert = viewModel::deleteAlert,
                onShowMessage = onShowMessage
            )

            MainTab.CUENTA -> AccountAndSourcesScreen(
                initialSubTab = accountSubTab,
                navGeneration = navGeneration,
                userProfileState = userProfileState,
                casesState = casesState,
                calculationsState = calculationsState,
                alertsState = alertsState,
                localBiometricEnabled = localBiometric,
                localDailyReminder = localReminder,
                onSubTabChange = onAccountSubTabChanged,
                onToggleBiometric = onToggleBiometric,
                onToggleReminder = onToggleReminder,
                onSaveProfileSettings = viewModel::updateUserSettings,
                onSelectPlan = viewModel::selectPlan,
                onClearChatHistory = viewModel::clearChatHistory,
                onOpenLegalFramework = onOpenLegalFramework,
                onSignOut = onSignOut,
                onShowMessage = onShowMessage
            )
        }
    }
}
