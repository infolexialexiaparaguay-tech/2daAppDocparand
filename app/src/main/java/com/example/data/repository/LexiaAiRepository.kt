package com.example.data.repository

import android.util.Log
import com.example.data.model.ChatMessageRecord
import com.example.data.model.CsjGroundingSource
import com.example.data.model.CsjOrdenFiltro
import com.example.data.model.CsjPeriodoFiltro
import com.example.data.model.CsjResponseParser
import com.example.data.model.CsjSala
import com.example.data.model.CsjSearchFilter
import com.example.data.model.CsjSearchReport
import com.example.data.model.CsjTipoResolucion
import com.example.data.model.LexModuleInfo
import com.example.data.model.LexiaAiMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class LexiaStreamChunk(
    val accumulatedText: String,
    val discoveredUrls: List<String>,
    val isComplete: Boolean
)

sealed interface CsjSearchStreamEvent {
    data class Streaming(val previewText: String) : CsjSearchStreamEvent
    data class Completed(val report: CsjSearchReport) : CsjSearchStreamEvent
}

@OptIn(PublicPreviewAPI::class)
class LexiaAiRepository {

    private val systemPrompt = content {
        text(
            """
            Eres Lexia, el asistente jurídico de LEX IA PARAGUAY (www.lexiapy.com).
            Responde siempre en castellano jurídico paraguayo claro, estructurado y profesional.
            Reglas obligatorias del Protocolo LEX IA:
            1. Fundamenta cada orientación en normativa paraguaya vigente cuando aplique:
               - Constitución Nacional de la República del Paraguay
               - Ley N° 1376/88 (y mod. Ley N° 4590/12) — Arancel de Honorarios Profesionales
               - Ley N° 213/93 — Código del Trabajo
               - Ley N° 1337/88 — Código Procesal Civil (Arts. 439-466 juicio ejecutivo)
               - Ley N° 1183/85 y Ley N° 6380/19 — Marco Civil y Tributario
               - Ley N° 7593/2025 — Protección de Datos Personales
               - Decreto N° 1989/24 y resoluciones del MTESS
            2. Jamás inventes un número de Acuerdo y Sentencia ni un fallo inexistente. Si no tienes certeza de un fallo específico, indícalo expresamente y remite a CSJ Jurisprudencia.
            3. Incluye al final una sección breve de "Verificación en fuentes oficiales:" citando únicamente URLs oficiales pertinentes entre:
               - https://www.bacn.gov.py/leyes-paraguayas
               - https://www.pj.gov.py/
               - https://www.csj.gov.py/gestion/
               - https://www.csj.gov.py/portal
               - https://apps.csj.gov.py/login
               - https://apps.csj.gov.py/ingresos-judiciales
               - https://www.csj.gov.py/jurisprudencia/
               - https://www.csj.gov.py/legislacion/
            4. Recuerda brevemente que la salida requiere supervisión y criterio del profesional abogado.
            """.trimIndent()
        )
    }

    private val standardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LexiaAiMode.ESTANDAR.modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val searchGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LexiaAiMode.BUSQUEDA.modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = systemPrompt
        )
    }

    private val deepThinkingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LexiaAiMode.PROFUNDO.modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LexiaAiMode.RAPIDO.modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private fun createModulePrimaryModel(module: LexModuleInfo): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = buildModuleSystemInstruction(module)
        )

    private fun createModuleFallbackModel(module: LexModuleInfo): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = buildModuleSystemInstruction(module)
        )

    private fun buildModuleSystemInstruction(module: LexModuleInfo): Content = content {
        text(
            """
            Eres Lexia Especializada — ${module.number}: ${module.title} (${module.fueroBadge}) de LEX IA PARAGUAY.
            Directiva de especialidad: ${module.systemFocusDirective}
            Leyes base prioritarias de este módulo:
            ${module.keyLaws.joinToString("\n") { "- $it" }}

            Reglas obligatorias:
            1. Responde siempre en castellano jurídico de la República del Paraguay, de forma clara, técnica y accionable.
            2. Jamás inventes números de Acuerdos y Sentencias ni fallos inexistentes; si se requiere jurisprudencia concreta, remite a ${module.officialUrl}.
            3. Estructura la respuesta con encabezados breves: Marco Normativo Aplicable, Análisis / Estrategia o Estructura, Plazos y Riesgos Clave, y Verificación Oficial.
            4. Incluye siempre la nota de supervisión profesional del abogado matriculado.
            """.trimIndent()
        )
    }

    private val csjSearchSystemPrompt = content {
        text(
            """
            Eres el motor de búsqueda jurisprudencial de LEX IA PARAGUAY especializado en fallos de la Corte Suprema de Justicia de la República del Paraguay (https://www.csj.gov.py/jurisprudencia/ y https://www.pj.gov.py/).
            Utiliza obligatoriamente la herramienta de búsqueda web (Google Search) priorizando información oficial de csj.gov.py, pj.gov.py y boletines oficiales del Poder Judicial paraguayo.

            REGLAS ESTRICTAS DE INTEGRIDAD JURÍDICA:
            1. Responde siempre en castellano jurídico paraguayo.
            2. Jamás inventes números de Acuerdos y Sentencias, fechas, ministros ni carátulas. Si la búsqueda web devuelve un número exacto de Acuerdo y Sentencia o Auto Interlocutorio, cítalo con precisión; si se trata de una nota o criterio jurisprudencial sin número visible en los resultados recuperados, indícalo transparentemente (ej.: "Criterio jurisprudencial CSJ — verificar número en portal IIJ").
            3. Incluye entre 3 y 6 fallos o criterios jurisprudenciales relevantes encontrados para la consulta y filtros del usuario.
            4. Devuelve la respuesta respetando EXACTAMENTE esta estructura de etiquetas (sin markdown alrededor de las etiquetas):

            [SINTESIS]
            Resumen claro y técnico de la tendencia jurisprudencial reciente de la CSJ Paraguay sobre el tema consultado (2 a 4 oraciones).
            [/SINTESIS]

            [FALLO]
            NUMERO: Acuerdo y Sentencia N° ... / Año (o denominación exacta hallada)
            FECHA: DD/MM/AAAA o Año
            SALA: Sala Constitucional / Sala Civil y Comercial / Sala Penal / Corte Plena
            TIPO: Acuerdo y Sentencia / Auto Interlocutorio
            CARATULA: Partes o asunto principal del fallo
            CRITERIO: Regla jurídica o ratio decidendi central en 1-2 oraciones
            RESUMEN: Explicación breve de hechos relevantes, fundamentos y decisión de la Corte
            NORMATIVA: Art. ... CN; Ley N° ...; Art. ... CPC (separado por punto y coma)
            URL: https://... (enlace real obtenido en la búsqueda o https://www.csj.gov.py/jurisprudencia/)
            [/FALLO]
            """.trimIndent()
        )
    }

    private val csjSearchPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = csjSearchSystemPrompt
        )
    }

    private val csjSearchFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = csjSearchSystemPrompt
        )
    }

    private val liveAudioModel: LiveGenerativeModel by lazy {
        Firebase.ai.liveModel(
            modelName = "gemini-3.1-flash-live-preview",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
            },
            systemInstruction = content {
                text(
                    "Eres Lexia, asistente jurídica de LEX IA PARAGUAY. Responde por voz en castellano conciso, claro y orientado al derecho paraguayo, recordando verificar en BACN y CSJ."
                )
            }
        )
    }

    fun streamLegalReply(
        prompt: String,
        history: List<ChatMessageRecord>,
        mode: LexiaAiMode
    ): Flow<LexiaStreamChunk> = flow {
        val primary = when (mode) {
            LexiaAiMode.ESTANDAR -> standardModel
            LexiaAiMode.BUSQUEDA -> searchGroundedModel
            LexiaAiMode.PROFUNDO -> deepThinkingModel
            LexiaAiMode.RAPIDO -> fastModel
        }

        val chatHistory: List<Content> = history
            .takeLast(10)
            .filter { it.texto.isNotBlank() }
            .map { rec ->
                content(role = if (rec.role == "MODEL") "model" else "user") {
                    text(rec.texto)
                }
            }

        suspend fun collectChatFrom(model: GenerativeModel): Pair<String, List<String>> {
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            val foundUrls = linkedSetOf<String>()
            chat.sendMessageStream(prompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                }
                chunk.candidates.firstOrNull()
                    ?.groundingMetadata
                    ?.groundingChunks
                    ?.forEach { gChunk ->
                        gChunk.web?.uri?.takeIf { it.startsWith("http") }?.let {
                            foundUrls.add(it)
                        }
                    }
                if (accumulated.isNotEmpty()) {
                    emit(
                        LexiaStreamChunk(
                            accumulatedText = accumulated.toString(),
                            discoveredUrls = foundUrls.toList(),
                            isComplete = false
                        )
                    )
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("El modelo devolvió una respuesta vacía.")
            }
            return accumulated.toString() to foundUrls.toList()
        }

        try {
            val (finalText, groundedUrls) = if (mode == LexiaAiMode.RAPIDO) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    collectChatFrom(fastModel)
                }
            } else {
                try {
                    withTimeout(PRIMARY_TIMEOUT_MS) {
                        collectChatFrom(primary)
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Timeout en modelo primario Chat Lexia ($mode); conmutando a fallback rápido", e)
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        collectChatFrom(fastModel)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) {
                        throw e
                    }
                    Log.w(TAG, "Falla transitoria en Chat Lexia ($mode); conmutando a fallback rápido", e)
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        collectChatFrom(fastModel)
                    }
                }
            }

            val finalUrls = (groundedUrls + inferParaguayanSources(prompt, finalText)).distinct().take(6)
            emit(
                LexiaStreamChunk(
                    accumulatedText = finalText,
                    discoveredUrls = finalUrls,
                    isComplete = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout al consultar Lexia AI ($mode)", e)
            throw IllegalStateException("La consulta superó el límite de espera. Intenta nuevamente.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error en Firebase AI Logic ($mode)", e)
            throw e
        }
    }

    fun streamSpecializedModuleQuery(
        module: LexModuleInfo,
        userQuery: String,
        factContext: String,
        focusType: String
    ): Flow<LexiaStreamChunk> = flow {
        val structuredPrompt = buildString {
            appendLine("Módulo especializado: ${module.number} — ${module.title} (${module.fueroBadge})")
            appendLine("Enfoque solicitado: $focusType")
            appendLine("Consulta principal: $userQuery")
            if (factContext.isNotBlank()) {
                appendLine("Antecedentes / contexto fáctico aportado: $factContext")
            }
            appendLine("Fundamento normativo de referencia: ${module.legalBasis}")
        }

        val moduleUrls = (listOf(module.officialUrl) + module.secondaryUrls.map { it.url }).distinct()
        val primary = createModulePrimaryModel(module)
        val fallback = createModuleFallbackModel(module)

        suspend fun collectFromModel(model: GenerativeModel): String {
            val accumulated = StringBuilder()
            model.generateContentStream(structuredPrompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    emit(
                        LexiaStreamChunk(
                            accumulatedText = accumulated.toString(),
                            discoveredUrls = moduleUrls,
                            isComplete = false
                        )
                    )
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("El modelo especializado devolvió una respuesta vacía.")
            }
            return accumulated.toString()
        }

        val finalText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                collectFromModel(primary)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Timeout en modelo primario (${module.id}); conmutando a fallback rápido", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectFromModel(fallback)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Error no transitorio en módulo ${module.id}", e)
                throw e
            }
            Log.w(TAG, "Falla transitoria en modelo primario (${module.id}); conmutando a fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectFromModel(fallback)
            }
        }

        val finalUrls = (moduleUrls + inferParaguayanSources(structuredPrompt, finalText)).distinct().take(6)
        emit(
            LexiaStreamChunk(
                accumulatedText = finalText,
                discoveredUrls = finalUrls,
                isComplete = true
            )
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    fun streamCsjJurisprudenceSearch(filter: CsjSearchFilter): Flow<CsjSearchStreamEvent> = flow {
        val searchQueryText = filter.query.trim().ifEmpty {
            "fallos recientes acuerdos y sentencias Corte Suprema de Justicia Paraguay"
        }
        val structuredPrompt = buildString {
            appendLine("Realiza una búsqueda web enfocada en jurisprudencia de la Corte Suprema de Justicia del Paraguay (csj.gov.py/jurisprudencia, csj.gov.py, pj.gov.py).")
            appendLine("Consulta principal: $searchQueryText")
            appendLine("Sala / Órgano: ${filter.sala.queryHint}")
            if (filter.tipoResolucion != CsjTipoResolucion.TODOS) {
                appendLine("Tipo de resolución preferida: ${filter.tipoResolucion.label}")
            }
            appendLine("Período temporal: ${filter.periodo.yearsHint}")
            if (filter.materia != "Todas") {
                appendLine("Materia / Fuero jurídico: ${filter.materia}")
            }
            if (filter.magistradoOPartes.isNotBlank()) {
                appendLine("Ministro preopinante o carátula / partes: ${filter.magistradoOPartes.trim()}")
            }
            val orderText = when (filter.orden) {
                CsjOrdenFiltro.MAS_RECIENTES -> "Priorizar los fallos más recientes primero."
                CsjOrdenFiltro.RELEVANCIA -> "Priorizar los fallos con mayor relevancia doctrinal para la consulta."
            }
            appendLine("Criterio de orden: $orderText")
            appendLine("Genera el bloque [SINTESIS] y entre 3 y 6 bloques [FALLO] basados en los resultados encontrados.")
        }

        suspend fun runSearchWith(model: GenerativeModel): Pair<String, List<CsjGroundingSource>> {
            val accumulated = StringBuilder()
            val discoveredSources = linkedMapOf<String, CsjGroundingSource>()

            model.generateContentStream(structuredPrompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                }
                chunk.candidates.firstOrNull()
                    ?.groundingMetadata
                    ?.groundingChunks
                    ?.forEach { gChunk ->
                        val uri = gChunk.web?.uri?.takeIf { it.startsWith("http") }
                        if (uri != null) {
                            val title = gChunk.web?.title?.takeIf { it.isNotBlank() }
                                ?: "Fuente CSJ / Poder Judicial"
                            discoveredSources[uri] = CsjGroundingSource(title = title, uri = uri)
                        }
                    }
                if (accumulated.isNotEmpty()) {
                    emit(CsjSearchStreamEvent.Streaming(accumulated.toString()))
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("No se recibieron resultados de jurisprudencia CSJ.")
            }
            return accumulated.toString() to discoveredSources.values.toList()
        }

        try {
            val (rawResponse, sources) = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    runSearchWith(csjSearchPrimaryModel)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Timeout en búsqueda CSJ primaria; conmutando a fallback", e)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    runSearchWith(csjSearchFallbackModel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                Log.w(TAG, "Error transitorio en búsqueda CSJ primaria; conmutando a fallback", e)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    runSearchWith(csjSearchFallbackModel)
                }
            }

            val report = CsjResponseParser.parse(
                rawText = rawResponse,
                groundingSources = sources,
                queryLabel = filter.buildReadableLabel()
            )
            emit(CsjSearchStreamEvent.Completed(report))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout total en búsqueda CSJ", e)
            throw IllegalStateException("La búsqueda en CSJ superó el tiempo de espera. Intenta acotar los filtros.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar jurisprudencia CSJ", e)
            throw e
        }
    }

    suspend fun connectLiveVoiceSession(): LiveSession {
        return try {
            withTimeout(30_000L) {
                liveAudioModel.connect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al conectar sesión de voz Gemini Live", e)
            throw e
        }
    }

    private fun inferParaguayanSources(prompt: String, answer: String): List<String> {
        val text = (prompt + " " + answer).lowercase()
        val urls = mutableListOf<String>()
        if (text.contains("ley") || text.contains("1376") || text.contains("213") || text.contains("7593") || text.contains("contrato") || text.contains("mtess") || text.contains("6380") || text.contains("1680")) {
            urls.add("https://www.bacn.gov.py/leyes-paraguayas")
        }
        if (text.contains("jurisprudencia") || text.contains("fallo") || text.contains("acuerdo") || text.contains("sentencia") || text.contains("csj") || text.contains("constitucional")) {
            urls.add("https://www.csj.gov.py/jurisprudencia/")
        }
        if (text.contains("ejecutivo") || text.contains("cpc") || text.contains("acordada") || text.contains("legislacion")) {
            urls.add("https://www.csj.gov.py/legislacion/")
        }
        if (text.contains("expediente") || text.contains("vigilancia") || text.contains("ingreso") || text.contains("portal")) {
            urls.add("https://www.csj.gov.py/portal")
            urls.add("https://apps.csj.gov.py/ingresos-judiciales")
        }
        if (urls.isEmpty()) {
            urls.add("https://www.bacn.gov.py/leyes-paraguayas")
            urls.add("https://www.csj.gov.py/jurisprudencia/")
            urls.add("https://www.pj.gov.py/")
        }
        return urls
    }

    private companion object {
        const val TAG = "LexiaAiRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
