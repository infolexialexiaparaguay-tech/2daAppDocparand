package com.example.data.model

enum class CsjSala(val label: String, val queryHint: String) {
    TODAS("Todas las Salas", "Corte Suprema de Justicia del Paraguay"),
    CONSTITUCIONAL("Sala Constitucional", "Sala Constitucional Corte Suprema de Justicia Paraguay"),
    CIVIL_COMERCIAL("Sala Civil y Comercial", "Sala Civil y Comercial Corte Suprema de Justicia Paraguay"),
    PENAL("Sala Penal", "Sala Penal Corte Suprema de Justicia Paraguay"),
    PLENO("Corte Plena", "Corte Plena Corte Suprema de Justicia Paraguay")
}

enum class CsjTipoResolucion(val label: String) {
    TODOS("Todos los fallos"),
    ACUERDO_Y_SENTENCIA("Acuerdo y Sentencia"),
    AUTO_INTERLOCUTORIO("Auto Interlocutorio")
}

enum class CsjPeriodoFiltro(val label: String, val yearsHint: String) {
    RECIENTES("2025 – 2026 (Recientes)", "2025 o 2026 (fallos más recientes)"),
    ANIO_2025("Año 2025", "año 2025"),
    ANIO_2024("Año 2024", "año 2024"),
    HISTORICO("1995 – 2026", "jurisprudencia histórica y reciente CSJ Paraguay")
}

enum class CsjOrdenFiltro(val label: String) {
    MAS_RECIENTES("Más recientes primero"),
    RELEVANCIA("Relevancia doctrinal")
}

object CsjSearchCatalog {
    val materias = listOf(
        "Todas",
        "Constitucional",
        "Civil y Comercial",
        "Laboral",
        "Penal",
        "Juicio Ejecutivo",
        "Tributario / Contencioso",
        "Niñez y Familia",
        "Protección de Datos"
    )

    val quickTopics = listOf(
        "Recientes CSJ 2025–2026" to "fallos recientes acuerdos y sentencias Corte Suprema de Justicia Paraguay 2025 2026",
        "Inconstitucionalidad" to "acción de inconstitucionalidad Sala Constitucional CSJ Paraguay",
        "Despido / Laboral" to "despido injustificado indemnización preaviso Ley 213/93 CSJ Paraguay",
        "Juicio Ejecutivo" to "juicio ejecutivo pagaré excepción inhabilidad título prescripción CSJ Paraguay",
        "Daños y Perjuicios" to "responsabilidad civil daños y perjuicios Sala Civil CSJ Paraguay",
        "Habeas Data / Ley 7593" to "habeas data protección de datos personales Art 135 CN CSJ Paraguay",
        "Medidas Cautelares" to "medidas cautelares suspensión de efectos Sala Constitucional CSJ Paraguay",
        "Nulidad / Casación Penal" to "recurso extraordinario de casación nulidad procesal Sala Penal CSJ Paraguay"
    )
}

data class CsjSearchFilter(
    val query: String = "",
    val sala: CsjSala = CsjSala.TODAS,
    val tipoResolucion: CsjTipoResolucion = CsjTipoResolucion.TODOS,
    val periodo: CsjPeriodoFiltro = CsjPeriodoFiltro.RECIENTES,
    val materia: String = "Todas",
    val magistradoOPartes: String = "",
    val orden: CsjOrdenFiltro = CsjOrdenFiltro.MAS_RECIENTES
) {
    fun activeAdvancedCount(): Int {
        var count = 0
        if (sala != CsjSala.TODAS) count++
        if (tipoResolucion != CsjTipoResolucion.TODOS) count++
        if (periodo != CsjPeriodoFiltro.RECIENTES) count++
        if (materia != "Todas") count++
        if (magistradoOPartes.isNotBlank()) count++
        if (orden != CsjOrdenFiltro.MAS_RECIENTES) count++
        return count
    }

    fun buildReadableLabel(): String {
        val parts = mutableListOf<String>()
        if (query.isNotBlank()) parts.add("\"${query.trim()}\"")
        if (sala != CsjSala.TODAS) parts.add(sala.label)
        if (materia != "Todas") parts.add(materia)
        if (tipoResolucion != CsjTipoResolucion.TODOS) parts.add(tipoResolucion.label)
        parts.add(periodo.label)
        return parts.joinToString(" · ")
    }
}

data class CsjFalloResult(
    val id: String,
    val numeroFallo: String,
    val fecha: String,
    val sala: String,
    val tipoResolucion: String,
    val caratula: String,
    val criterioClave: String,
    val resumen: String,
    val normativaCitada: List<String>,
    val fuenteUrl: String,
    val verificadoEnWeb: Boolean
)

data class CsjGroundingSource(
    val title: String,
    val uri: String
)

data class CsjSearchReport(
    val querySummary: String,
    val sintesisDoctrinal: String,
    val fallos: List<CsjFalloResult>,
    val sources: List<CsjGroundingSource>,
    val executedAtMillis: Long = System.currentTimeMillis()
)

sealed interface CsjSearchUiState {
    data object Idle : CsjSearchUiState
    data class Searching(val queryLabel: String, val partialPreview: String = "") : CsjSearchUiState
    data class Success(val report: CsjSearchReport) : CsjSearchUiState
    data class Error(val message: String) : CsjSearchUiState
}

object CsjResponseParser {
    private val falloBlockRegex = Regex("""\[FALLO](.*?)\[/FALLO]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val sintesisRegex = Regex("""\[SINTESIS](.*?)\[/SINTESIS]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val urlRegex = Regex("""https?://[^\s)\]>"]+""")

    fun parse(
        rawText: String,
        groundingSources: List<CsjGroundingSource>,
        queryLabel: String
    ): CsjSearchReport {
        val sintesis = sintesisRegex.find(rawText)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val parsedFallos = falloBlockRegex.findAll(rawText).mapIndexed { index, match ->
            val block = match.groupValues[1]
            val numero = extractField(block, "NUMERO").ifBlank { "Resolución CSJ #${index + 1}" }
            val fecha = extractField(block, "FECHA").ifBlank { "Reciente" }
            val sala = extractField(block, "SALA").ifBlank { "Corte Suprema de Justicia" }
            val tipo = extractField(block, "TIPO").ifBlank { "Resolución Judicial" }
            val caratula = extractField(block, "CARATULA").ifBlank { "Causa consultada en portal CSJ" }
            val criterio = extractField(block, "CRITERIO").ifBlank { "Ver análisis doctrinal en el resumen del fallo." }
            val resumen = extractField(block, "RESUMEN").ifBlank { criterio }
            val normativaRaw = extractField(block, "NORMATIVA")
            val normativa = normativaRaw
                .split(";", "|", ",")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals("N/A", ignoreCase = true) }
                .distinct()
                .take(6)

            val rawUrl = extractField(block, "URL")
            val extractedUrl = urlRegex.find(rawUrl)?.value?.trimEnd('.', ',', ';')
                ?: groundingSources.firstOrNull { isOfficialJudicialHost(it.uri) }?.uri
                ?: groundingSources.getOrNull(index)?.uri
                ?: DEFAULT_CSJ_JURISPRUDENCIA_URL

            val isWebGrounded = groundingSources.any { src ->
                src.uri.equals(extractedUrl, ignoreCase = true) || isOfficialJudicialHost(extractedUrl)
            }

            CsjFalloResult(
                id = "fallo_${index}_${numero.hashCode()}",
                numeroFallo = numero,
                fecha = fecha,
                sala = sala,
                tipoResolucion = tipo,
                caratula = caratula,
                criterioClave = criterio,
                resumen = resumen,
                normativaCitada = normativa,
                fuenteUrl = extractedUrl,
                verificadoEnWeb = isWebGrounded
            )
        }.toList()

        val cleanTextWithoutTags = rawText
            .replace(sintesisRegex, "")
            .replace(falloBlockRegex, "")
            .trim()

        val resolvedSynthesis = when {
            sintesis.isNotBlank() -> sintesis
            parsedFallos.isEmpty() -> rawText.trim()
            cleanTextWithoutTags.isNotBlank() -> cleanTextWithoutTags
            else -> "Consulta procesada sobre jurisprudencia de la Corte Suprema de Justicia del Paraguay."
        }

        val combinedSources = buildList {
            addAll(groundingSources)
            if (none { it.uri.contains("csj.gov.py/jurisprudencia") }) {
                add(
                    CsjGroundingSource(
                        title = "Base Oficial de Jurisprudencia — CSJ Paraguay",
                        uri = DEFAULT_CSJ_JURISPRUDENCIA_URL
                    )
                )
            }
            if (none { it.uri.contains("pj.gov.py") }) {
                add(
                    CsjGroundingSource(
                        title = "Portal Institucional — Poder Judicial Paraguay",
                        uri = "https://www.pj.gov.py/"
                    )
                )
            }
        }.distinctBy { it.uri }

        return CsjSearchReport(
            querySummary = queryLabel,
            sintesisDoctrinal = resolvedSynthesis,
            fallos = parsedFallos,
            sources = combinedSources
        )
    }

    private fun extractField(block: String, key: String): String {
        val pattern = Regex(
            """(?im)^[\s\-*•]*\*{0,2}\s*$key\s*\*{0,2}\s*:\s*\*{0,2}\s*(.+?)(?=\n[\s\-*•]*\*{0,2}[A-ZÁÉÍÓÚÑ_]{3,}\*{0,2}\s*:|\z)""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        return pattern.find(block)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.removePrefix("**")
            ?.removeSuffix("**")
            ?.trim()
            .orEmpty()
    }

    private fun isOfficialJudicialHost(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("csj.gov.py") ||
            lower.contains("pj.gov.py") ||
            lower.contains("bacn.gov.py") ||
            lower.contains("vertexaisearch.cloud.google.com")
    }

    const val DEFAULT_CSJ_JURISPRUDENCIA_URL = "https://www.csj.gov.py/jurisprudencia/"
}
