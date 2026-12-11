package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val permissionsSummary: String) {
    ABOGADO("Abogado Litigante", "Gestión de expedientes, cálculos, escritos y Lexia IA"),
    LITIGANTE("Litigante / Parte", "Seguimiento de causas, alertas normativas y consulta Lexia"),
    ESTUDIO("Director de Estudio", "Control integral de cartera, auditorías Compliance y reportes")
}

enum class PlanTier(
    val title: String,
    val priceGs: String,
    val cadence: String,
    val highlight: Boolean,
    val features: List<String>
) {
    FREE(
        title = "Acceso Base",
        priceGs = "Gs. 0",
        cadence = "Cuenta gratuita",
        highlight = false,
        features = listOf(
            "Chat Lexia con fuentes oficiales",
            "Calculadora orientativa Ley 1376/88",
            "Acceso directo a portales BACN y CSJ"
        )
    ),
    HONORARIOS_PRO(
        title = "LEX IA Honorarios Pro",
        priceGs = "Gs. 99.000",
        cadence = "/ mes · IVA incluido",
        highlight = false,
        features = listOf(
            "Calculadora judicial completa",
            "PDF con citas legales y CSV",
            "Liquidación y horas extras Ley 213/93",
            "Historial sincronizado en la nube"
        )
    ),
    JURISPRUDENCIA(
        title = "LEX IA Jurisprudencia",
        priceGs = "Gs. 99.000",
        cadence = "/ mes · Sin contrato anual",
        highlight = true,
        features = listOf(
            "Búsqueda semántica e híbrida +3.000 fallos",
            "Chat Lexia con fuente trazable y Google Search",
            "Razonamiento profundo y voz en vivo",
            "Filtros por sala, año y magistrado"
        )
    ),
    MIEMBRO_FUNDADOR(
        title = "Miembro Fundador",
        priceGs = "Gs. 1.290.000",
        cadence = "Pago único · Acceso vitalicio",
        highlight = false,
        features = listOf(
            "Acceso completo a los 12 módulos LEX IA",
            "Vigilancia 3× diaria (7:01, 9:30, 13:01)",
            "Actualizaciones legislativas BACN/CSJ",
            "Soporte prioritario y exportación integral"
        )
    )
}

enum class CaseCategory(val label: String) {
    CIVIL("Civil y Comercial"),
    LABORAL("Laboral"),
    EJECUTIVO("Juicio Ejecutivo"),
    CONSTITUCIONAL("Constitucional"),
    PENAL("Penal")
}

enum class CaseStatus(val label: String) {
    ACTIVO("Activo"),
    EN_TRAMITE("En trámite"),
    SENTENCIA("Con sentencia"),
    ARCHIVADO("Archivado (cierre)")
}

enum class CalculationType(val label: String) {
    HONORARIOS("Honorarios Ley 1376/88"),
    LABORAL("Liquidación Ley 213/93")
}

enum class AlertCategory(val label: String) {
    LEGISLACION("Legislación BACN"),
    JURISPRUDENCIA("Jurisprudencia CSJ"),
    EXPEDIENTE("Movimiento CSJ"),
    PLAZO("Vencimiento procesal")
}

enum class LexiaAiMode(val label: String, val subtitle: String, val modelName: String) {
    ESTANDAR("Lexia Estándar", "Respuestas jurídicas equilibradas (Gemini 4 Hydrogen)", "gemini-4-hydrogen"),
    BUSQUEDA("Fuentes Oficiales", "Búsqueda en tiempo real BACN / CSJ / PJ", "gemini-3.8-flash"),
    PROFUNDO("Análisis Profundo", "Razonamiento jurídico complejo (Thinking HIGH)", "gemini-4-hydrogen"),
    RAPIDO("Modo Rápido", "Baja latencia para definiciones y plazos", "gemini-3.5-flash-lite")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = UserRole.ABOGADO.name,
    val planTier: String = PlanTier.FREE.name,
    val biometricEnabled: Boolean = false,
    val alertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.ABOGADO

    fun planEnum(): PlanTier =
        enumValues<PlanTier>().firstOrNull { it.name == planTier } ?: PlanTier.FREE
}

@Keep
@IgnoreExtraProperties
data class LegalCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caratula: String = "",
    val numeroExpediente: String = "",
    val juzgado: String = "",
    val categoria: String = CaseCategory.CIVIL.name,
    val estado: String = CaseStatus.ACTIVO.name,
    val montoGs: Long = 0L,
    val ultimaActuacion: String? = null,
    val proximoVencimiento: String? = null,
    val vigilanciaActiva: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): CaseCategory =
        enumValues<CaseCategory>().firstOrNull { it.name == categoria } ?: CaseCategory.CIVIL

    fun statusEnum(): CaseStatus =
        enumValues<CaseStatus>().firstOrNull { it.name == estado } ?: CaseStatus.ACTIVO
}

@Keep
@IgnoreExtraProperties
data class SavedCalculation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tipo: String = CalculationType.HONORARIOS.name,
    val titulo: String = "",
    val montoBase: Long = 0L,
    val resultadoMin: Long = 0L,
    val resultadoMax: Long = 0L,
    val detalle: String = "",
    val fundamentoLegal: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): CalculationType =
        enumValues<CalculationType>().firstOrNull { it.name == tipo } ?: CalculationType.HONORARIOS
}

@Keep
@IgnoreExtraProperties
data class LegalAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titulo: String = "",
    val resumen: String = "",
    val fuenteNombre: String = "",
    val fuenteUrl: String = "",
    val categoria: String = AlertCategory.LEGISLACION.name,
    val leida: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): AlertCategory =
        enumValues<AlertCategory>().firstOrNull { it.name == categoria } ?: AlertCategory.LEGISLACION
}

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val texto: String = "",
    val modo: String = LexiaAiMode.ESTANDAR.name,
    val fuentes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun modeEnum(): LexiaAiMode =
        enumValues<LexiaAiMode>().firstOrNull { it.name == modo } ?: LexiaAiMode.ESTANDAR
}

data class OfficialSource(
    val name: String,
    val subtitle: String,
    val url: String
)

object LexParaguayCatalog {
    val officialSources = listOf(
        OfficialSource(
            name = "BACN — Leyes Paraguayas",
            subtitle = "Base oficial de leyes vigentes de la República del Paraguay",
            url = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        OfficialSource(
            name = "Poder Judicial (PJ)",
            subtitle = "Portal institucional del Poder Judicial del Paraguay",
            url = "https://www.pj.gov.py/"
        ),
        OfficialSource(
            name = "CSJ — Gestión",
            subtitle = "Seguimiento y gestión de despachos judiciales",
            url = "https://www.csj.gov.py/gestion/"
        ),
        OfficialSource(
            name = "CSJ — Portal",
            subtitle = "Acceso principal a servicios y trámites de la Corte Suprema",
            url = "https://www.csj.gov.py/portal"
        ),
        OfficialSource(
            name = "Apps CSJ — Login",
            subtitle = "Autenticación de profesionales en aplicaciones de la CSJ",
            url = "https://apps.csj.gov.py/login"
        ),
        OfficialSource(
            name = "Ingresos Judiciales CSJ",
            subtitle = "Sistema de ingresos de expedientes y actuaciones electrónicas",
            url = "https://apps.csj.gov.py/ingresos-judiciales"
        ),
        OfficialSource(
            name = "CSJ — Jurisprudencia",
            subtitle = "Acuerdos y Sentencias de la Corte Suprema desde 1995",
            url = "https://www.csj.gov.py/jurisprudencia/"
        ),
        OfficialSource(
            name = "CSJ — Legislación",
            subtitle = "Normativa, acordadas y resoluciones de la CSJ",
            url = "https://www.csj.gov.py/legislacion/"
        )
    )

    val modules: List<LexModuleInfo>
        get() = ParaguayanModulesCatalog.modules

    val protocolRules = listOf(
        "Supervisión humana primero: ninguna salida sustituye el criterio ni la firma del abogado.",
        "Fuentes verificables: cada respuesta muestra base legal y enlace oficial a BACN, CSJ o PJ.",
        "Privacidad estricta: datos del cliente nunca se usan para entrenar modelos.",
        "Aislamiento por usuario en Firebase Firestore con reglas Zero-Trust.",
        "Cumplimiento de la Ley N° 7593/2025 de Protección de Datos Personales."
    )

    val referenceNorms = listOf(
        "Constitución Nacional de la República del Paraguay",
        "Ley N° 1376/88 y mod. Ley N° 4590/12 (Arancel de Honorarios)",
        "Ley N° 213/93 — Código del Trabajo",
        "Ley N° 1337/88 — Código Procesal Civil (Arts. 439–466)",
        "Ley N° 1183/85 y Ley N° 6380/19 — Marco Civil y Tributario",
        "Ley N° 7593/2025 — Protección de Datos Personales",
        "Decreto N° 1989/24 y Res. MTESS (Jornal mínimo vigente)"
    )
}
