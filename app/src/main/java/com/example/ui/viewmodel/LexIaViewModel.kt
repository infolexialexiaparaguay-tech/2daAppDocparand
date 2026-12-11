package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlertCategory
import com.example.data.model.CalculationType
import com.example.data.model.CaseCategory
import com.example.data.model.CaseStatus
import com.example.data.model.ChatMessageRecord
import com.example.data.model.CsjFalloResult
import com.example.data.model.CsjResponseParser
import com.example.data.model.CsjSearchFilter
import com.example.data.model.CsjSearchUiState
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.LexModuleInfo
import com.example.data.model.LexiaAiMode
import com.example.data.model.ParaguayanModuleId
import com.example.data.model.PlanTier
import com.example.data.model.SavedCalculation
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.CsjSearchStreamEvent
import com.example.data.repository.LegalRepository
import com.example.data.repository.LexiaAiRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface LexiaStreamState {
    data object Idle : LexiaStreamState
    data object Thinking : LexiaStreamState
    data class Streaming(val text: String, val sources: List<String>) : LexiaStreamState
    data class Error(val message: String) : LexiaStreamState
}

sealed interface ModuleAiUiState {
    data object Idle : ModuleAiUiState
    data class Thinking(val moduleId: ParaguayanModuleId) : ModuleAiUiState
    data class Streaming(
        val moduleId: ParaguayanModuleId,
        val focusType: String,
        val text: String,
        val sources: List<String>
    ) : ModuleAiUiState
    data class Completed(
        val moduleId: ParaguayanModuleId,
        val queryUsed: String,
        val focusType: String,
        val text: String,
        val sources: List<String>
    ) : ModuleAiUiState
    data class Error(val moduleId: ParaguayanModuleId, val message: String) : ModuleAiUiState
}

enum class DateRangeFilter(val label: String, val days: Int?) {
    DAYS_7("7 días", 7),
    DAYS_30("30 días", 30),
    ALL("Todo", null)
}

enum class HonorariosInstancia(val code: String, val label: String) {
    PRIMERA("1a", "1ª instancia (Art. 32)"),
    SEGUNDA("2a", "2ª / 3ª instancia (Art. 33)"),
    EJECUTIVO("ejecutivo", "Ejecutivo c/ oposición (Art. 34)"),
    EJECUCION("ejecucion", "Ejecución de sentencia (Art. 34)")
}

enum class HonorariosModalidad(val code: String, val label: String) {
    PORCENTAJE("porcentaje", "Porcentaje sobre monto"),
    JORNALES("jornales", "Jornales fijos (sin cuantía)"),
    MIXTA("mixta", "Mixta (piso jornales + %)")
}

data class HonorariosResult(
    val minGs: Long,
    val maxGs: Long,
    val fundamento: String
)

data class LaboralResult(
    val preavisoGs: Long,
    val indemnizacionGs: Long,
    val vacacionesGs: Long,
    val aguinaldoGs: Long,
    val horasExtrasGs: Long,
    val totalGs: Long,
    val fundamento: String
)

@OptIn(PublicPreviewAPI::class)
class LexIaViewModel(
    private val legalRepository: LegalRepository,
    private val aiRepository: LexiaAiRepository,
    private val currentUserId: String
) : ViewModel() {

    init {
        Firebase.auth.currentUser?.let { user ->
            if (user.uid == currentUserId) {
                viewModelScope.launch {
                    legalRepository.ensureUserProfile(user)
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        legalRepository.observeUserProfile(currentUserId)
            .toUiStateFlow("No se pudo cargar el perfil")

    val casesState: StateFlow<UiState<List<LegalCase>>> =
        legalRepository.observeCases(currentUserId)
            .toUiStateFlow("No se pudieron cargar los expedientes")

    val calculationsState: StateFlow<UiState<List<SavedCalculation>>> =
        legalRepository.observeCalculations(currentUserId)
            .toUiStateFlow("No se pudieron cargar los cálculos")

    val alertsState: StateFlow<UiState<List<LegalAlert>>> =
        legalRepository.observeAlerts(currentUserId)
            .toUiStateFlow("No se pudieron cargar las alertas")

    val chatMessagesState: StateFlow<UiState<List<ChatMessageRecord>>> =
        legalRepository.observeChatMessages(currentUserId)
            .toUiStateFlow("No se pudo cargar el historial de Lexia")

    private val _selectedAiMode = MutableStateFlow(LexiaAiMode.ESTANDAR)
    val selectedAiMode: StateFlow<LexiaAiMode> = _selectedAiMode.asStateFlow()

    private val _streamState = MutableStateFlow<LexiaStreamState>(LexiaStreamState.Idle)
    val streamState: StateFlow<LexiaStreamState> = _streamState.asStateFlow()

    private val _moduleAiState = MutableStateFlow<ModuleAiUiState>(ModuleAiUiState.Idle)
    val moduleAiState: StateFlow<ModuleAiUiState> = _moduleAiState.asStateFlow()

    private val _liveVoiceActive = MutableStateFlow(false)
    val liveVoiceActive: StateFlow<Boolean> = _liveVoiceActive.asStateFlow()

    private val _liveVoiceStatus = MutableStateFlow<String?>(null)
    val liveVoiceStatus: StateFlow<String?> = _liveVoiceStatus.asStateFlow()

    private val _csjSearchState = MutableStateFlow<CsjSearchUiState>(CsjSearchUiState.Idle)
    val csjSearchState: StateFlow<CsjSearchUiState> = _csjSearchState.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var activeChatJob: Job? = null
    private var activeModuleAiJob: Job? = null
    private var activeCsjSearchJob: Job? = null
    private var liveSession: LiveSession? = null
    private var liveJob: Job? = null

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearModuleAiResult() {
        activeModuleAiJob?.cancel()
        _moduleAiState.value = ModuleAiUiState.Idle
    }

    fun searchCsjJurisprudence(filter: CsjSearchFilter) {
        val label = filter.buildReadableLabel()
        activeCsjSearchJob?.cancel()
        activeCsjSearchJob = viewModelScope.launch {
            _csjSearchState.value = CsjSearchUiState.Searching(queryLabel = label)
            try {
                aiRepository.streamCsjJurisprudenceSearch(filter).collect { event ->
                    when (event) {
                        is CsjSearchStreamEvent.Streaming -> {
                            _csjSearchState.value = CsjSearchUiState.Searching(
                                queryLabel = label,
                                partialPreview = event.previewText
                            )
                        }
                        is CsjSearchStreamEvent.Completed -> {
                            _csjSearchState.value = CsjSearchUiState.Success(event.report)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error en búsqueda avanzada CSJ", e)
                _csjSearchState.value = CsjSearchUiState.Error(
                    e.localizedMessage ?: "No se pudo consultar la jurisprudencia de la CSJ."
                )
            }
        }
    }

    fun clearCsjSearch() {
        activeCsjSearchJob?.cancel()
        _csjSearchState.value = CsjSearchUiState.Idle
    }

    fun saveFalloAsAlert(fallo: CsjFalloResult) {
        val titulo = "${fallo.numeroFallo} · ${fallo.sala}".take(130)
        val resumen = "${fallo.caratula}: ${fallo.criterioClave}".take(420)
        val safeUrl = fallo.fuenteUrl
            .trim()
            .takeIf { it.startsWith("http") && it.length in 10..250 }
            ?: CsjResponseParser.DEFAULT_CSJ_JURISPRUDENCIA_URL
        addAlert(
            titulo = titulo,
            resumen = resumen,
            fuenteNombre = "CSJ Jurisprudencia",
            fuenteUrl = safeUrl,
            categoria = AlertCategory.JURISPRUDENCIA
        )
    }

    fun runModuleAiQuery(
        module: LexModuleInfo,
        userQuery: String,
        factContext: String,
        focusType: String
    ) {
        val cleanQuery = userQuery.trim().ifEmpty { module.aiPromptTemplate }
        val cleanFacts = factContext.trim()

        activeModuleAiJob?.cancel()
        activeModuleAiJob = viewModelScope.launch {
            _moduleAiState.value = ModuleAiUiState.Thinking(module.id)
            var finalAnswer = ""
            var finalUrls = listOf(module.officialUrl)
            try {
                aiRepository.streamSpecializedModuleQuery(
                    module = module,
                    userQuery = cleanQuery,
                    factContext = cleanFacts,
                    focusType = focusType
                ).collect { chunk ->
                    finalAnswer = chunk.accumulatedText
                    finalUrls = chunk.discoveredUrls
                    if (!chunk.isComplete) {
                        _moduleAiState.value = ModuleAiUiState.Streaming(
                            moduleId = module.id,
                            focusType = focusType,
                            text = finalAnswer,
                            sources = finalUrls
                        )
                    }
                }
                _moduleAiState.value = ModuleAiUiState.Completed(
                    moduleId = module.id,
                    queryUsed = cleanQuery,
                    focusType = focusType,
                    text = finalAnswer,
                    sources = finalUrls
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error en consulta especializada (${module.id})", e)
                _moduleAiState.value = ModuleAiUiState.Error(
                    moduleId = module.id,
                    message = e.localizedMessage ?: "No se pudo completar la consulta especializada en ${module.title}."
                )
            }
        }
    }

    fun setAiMode(mode: LexiaAiMode) {
        _selectedAiMode.value = mode
    }

    fun sendLexiaPrompt(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty()) return
        val mode = _selectedAiMode.value
        val existingHistory = (chatMessagesState.value as? UiState.Success)?.data ?: emptyList()

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            _streamState.value = LexiaStreamState.Thinking
            val userPersist = legalRepository.appendChatMessage(
                userId = currentUserId,
                role = "USER",
                texto = clean,
                modo = mode,
                fuentes = emptyList()
            )
            if (userPersist.isFailure) {
                _feedbackMessage.value = userPersist.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo sincronizar tu mensaje en la nube."
            }

            var finalAnswer = ""
            var finalUrls = emptyList<String>()
            try {
                aiRepository.streamLegalReply(clean, existingHistory, mode).collect { chunk ->
                    finalAnswer = chunk.accumulatedText
                    finalUrls = chunk.discoveredUrls
                    if (!chunk.isComplete) {
                        _streamState.value = LexiaStreamState.Streaming(finalAnswer, finalUrls)
                    }
                }
                if (finalAnswer.isNotBlank()) {
                    legalRepository.appendChatMessage(
                        userId = currentUserId,
                        role = "MODEL",
                        texto = finalAnswer,
                        modo = mode,
                        fuentes = finalUrls
                    )
                }
                _streamState.value = LexiaStreamState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error en Chat Lexia", e)
                _streamState.value = LexiaStreamState.Error(
                    e.localizedMessage ?: "No se pudo obtener respuesta de Lexia."
                )
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            val res = legalRepository.clearChatHistory(currentUserId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Historial de consultas limpiado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo limpiar el historial."
            }
        }
    }

    // La pantalla de Chat solicita y verifica RECORD_AUDIO antes de invocar esta función.
    @SuppressLint("MissingPermission")
    fun startLiveVoice() {
        if (_liveVoiceActive.value || liveJob?.isActive == true) return
        liveJob = viewModelScope.launch {
            _liveVoiceStatus.value = "Conectando voz en vivo con Lexia..."
            var openedSession: LiveSession? = null
            try {
                val session = aiRepository.connectLiveVoiceSession()
                openedSession = session
                liveSession = session
                _liveVoiceActive.value = true
                _liveVoiceStatus.value = "Escuchando en vivo · Habla en castellano"
                session.startAudioConversation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fallo en conversación de voz en vivo", e)
                _liveVoiceStatus.value = e.localizedMessage ?: "No se pudo iniciar la sesión de voz."
            } finally {
                _liveVoiceActive.value = false
                try {
                    openedSession?.stopAudioConversation()
                    openedSession?.close()
                } catch (_: Exception) {
                }
                if (liveSession === openedSession) {
                    liveSession = null
                }
            }
        }
    }

    fun stopLiveVoice() {
        viewModelScope.launch {
            try {
                liveSession?.stopAudioConversation()
                liveSession?.close()
            } catch (e: Exception) {
                Log.w(TAG, "Error al cerrar LiveSession", e)
            } finally {
                liveSession = null
                liveJob?.cancel()
                _liveVoiceActive.value = false
                _liveVoiceStatus.value = null
            }
        }
    }

    fun calculateHonorarios(
        montoGs: Long,
        instancia: HonorariosInstancia,
        modalidad: HonorariosModalidad
    ): HonorariosResult {
        var minPct = 0.05
        var maxPct = 0.20
        var fund = "Art. 32 Ley 1376/88 — 1ª instancia"

        when (instancia) {
            HonorariosInstancia.PRIMERA -> {
                minPct = 0.05
                maxPct = 0.20
                fund = "Art. 32 Ley 1376/88 — 1ª instancia"
            }
            HonorariosInstancia.SEGUNDA -> {
                minPct = 0.05 * 0.25
                maxPct = 0.20 * 0.35
                fund = "Art. 33 Ley 1376/88 — 2ª/3ª instancia"
            }
            HonorariosInstancia.EJECUTIVO -> {
                minPct = 0.05 * 0.33
                maxPct = 0.20 * 0.33
                fund = "Art. 34 Ley 1376/88 — Ejecutivo con oposición (1/3)"
            }
            HonorariosInstancia.EJECUCION -> {
                minPct = 0.05 * 0.33
                maxPct = 0.20 * 0.33
                fund = "Art. 34 Ley 1376/88 — Ejecución de sentencia (1/3)"
            }
        }

        val jornal = 117_077L
        var min = (montoGs * minPct).toLong()
        var max = (montoGs * maxPct).toLong()

        if (modalidad == HonorariosModalidad.JORNALES) {
            min = jornal * 5
            max = jornal * 30
            fund = "Arts. 44 y ss. Ley 1376/88 — Jornales (sin cuantía)"
        } else if (modalidad == HonorariosModalidad.MIXTA) {
            val piso = jornal * 8
            min = maxOf(min, piso)
            max = maxOf(max, (piso * 1.5).toLong())
            fund = "Modalidad mixta orientativa — Ley 1376/88"
        }

        return HonorariosResult(minGs = min, maxGs = max, fundamento = fund)
    }

    fun calculateLaboral(
        salarioMensualGs: Long,
        aniosAntiguedad: Int,
        mesesAnioActual: Int,
        esDespidoInjustificado: Boolean,
        horasExtrasDiurnas: Int
    ): LaboralResult {
        val salarioDia = salarioMensualGs / 30.0
        val salarioHora = salarioDia / 8.0

        val diasPreaviso = when {
            aniosAntiguedad < 1 -> 30
            aniosAntiguedad <= 5 -> 45
            aniosAntiguedad <= 10 -> 60
            else -> 90
        }
        val preaviso = if (esDespidoInjustificado) (salarioDia * diasPreaviso).toLong() else 0L
        val indemnizacion = if (esDespidoInjustificado) {
            (salarioDia * 15.0 * maxOf(1, aniosAntiguedad)).toLong()
        } else 0L

        val diasVacaciones = when {
            aniosAntiguedad <= 5 -> 12
            aniosAntiguedad <= 10 -> 18
            else -> 30
        }
        val vacaciones = ((salarioDia * diasVacaciones) * (mesesAnioActual.coerceIn(1, 12) / 12.0)).toLong()
        val aguinaldo = ((salarioMensualGs * mesesAnioActual.coerceIn(1, 12)) / 12.0).toLong()
        val horasExtras = (salarioHora * 1.5 * horasExtrasDiurnas.coerceAtLeast(0)).toLong()

        val total = preaviso + indemnizacion + vacaciones + aguinaldo + horasExtras
        val fund = if (esDespidoInjustificado) {
            "Ley N° 213/93 Arts. 87, 91, 218, 234 y 243"
        } else {
            "Ley N° 213/93 Arts. 218, 234 y 243 (Renuncia)"
        }
        return LaboralResult(
            preavisoGs = preaviso,
            indemnizacionGs = indemnizacion,
            vacacionesGs = vacaciones,
            aguinaldoGs = aguinaldo,
            horasExtrasGs = horasExtras,
            totalGs = total,
            fundamento = fund
        )
    }

    fun saveCalculationToCloud(
        tipo: CalculationType,
        titulo: String,
        montoBase: Long,
        minGs: Long,
        maxGs: Long,
        detalle: String,
        fundamentoLegal: String
    ) {
        viewModelScope.launch {
            val res = legalRepository.saveCalculation(
                userId = currentUserId,
                tipo = tipo,
                titulo = titulo,
                montoBase = montoBase,
                resultadoMin = minGs,
                resultadoMax = maxGs,
                detalle = detalle,
                fundamentoLegal = fundamentoLegal
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Cálculo guardado y sincronizado en la nube."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar el cálculo."
            }
        }
    }

    fun deleteCalculation(calcId: String) {
        viewModelScope.launch {
            val res = legalRepository.deleteCalculation(currentUserId, calcId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Cálculo eliminado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el cálculo."
            }
        }
    }

    fun addCase(
        caratula: String,
        numeroExpediente: String,
        juzgado: String,
        categoria: CaseCategory,
        montoGs: Long,
        ultimaActuacion: String?,
        proximoVencimiento: String?,
        vigilanciaActiva: Boolean
    ) {
        viewModelScope.launch {
            val res = legalRepository.addCase(
                userId = currentUserId,
                caratula = caratula,
                numeroExpediente = numeroExpediente,
                juzgado = juzgado,
                categoria = categoria,
                montoGs = montoGs,
                ultimaActuacion = ultimaActuacion,
                proximoVencimiento = proximoVencimiento,
                vigilanciaActiva = vigilanciaActiva
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Expediente registrado en Vigilancia CSJ."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo registrar el expediente."
            }
        }
    }

    fun updateCaseProgress(
        caseId: String,
        estado: CaseStatus,
        ultimaActuacion: String?,
        proximoVencimiento: String?,
        vigilanciaActiva: Boolean
    ) {
        viewModelScope.launch {
            val res = legalRepository.updateCaseProgress(
                userId = currentUserId,
                caseId = caseId,
                estado = estado,
                ultimaActuacion = ultimaActuacion,
                proximoVencimiento = proximoVencimiento,
                vigilanciaActiva = vigilanciaActiva
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Expediente actualizado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el expediente."
            }
        }
    }

    fun deleteCase(caseId: String) {
        viewModelScope.launch {
            val res = legalRepository.deleteCase(currentUserId, caseId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Expediente eliminado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el expediente."
            }
        }
    }

    fun addAlert(
        titulo: String,
        resumen: String,
        fuenteNombre: String,
        fuenteUrl: String,
        categoria: AlertCategory
    ) {
        viewModelScope.launch {
            val res = legalRepository.addAlert(
                userId = currentUserId,
                titulo = titulo,
                resumen = resumen,
                fuenteNombre = fuenteNombre,
                fuenteUrl = fuenteUrl,
                categoria = categoria
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Recordatorio legal registrado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar el recordatorio."
            }
        }
    }

    fun toggleAlertRead(alertId: String, leida: Boolean) {
        viewModelScope.launch {
            val res = legalRepository.markAlertRead(currentUserId, alertId, leida)
            if (res.isFailure) {
                _feedbackMessage.value =
                    res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar la alerta."
            }
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            val res = legalRepository.deleteAlert(currentUserId, alertId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Alerta eliminada."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar la alerta."
            }
        }
    }

    fun updateUserSettings(
        displayName: String,
        role: UserRole,
        biometricEnabled: Boolean,
        alertsEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = legalRepository.updateUserSettings(
                userId = currentUserId,
                displayName = displayName,
                role = role,
                biometricEnabled = biometricEnabled,
                alertsEnabled = alertsEnabled
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Preferencias sincronizadas."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al actualizar preferencias."
            }
        }
    }

    fun selectPlan(plan: PlanTier) {
        viewModelScope.launch {
            val res = legalRepository.updateSelectedPlan(currentUserId, plan)
            _feedbackMessage.value = if (res.isSuccess) {
                "Plan ${plan.title} seleccionado en tu perfil."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el plan."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeChatJob?.cancel()
        activeModuleAiJob?.cancel()
        activeCsjSearchJob?.cancel()
        liveJob?.cancel()
        try {
            liveSession?.stopAudioConversation()
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val TAG = "LexIaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
