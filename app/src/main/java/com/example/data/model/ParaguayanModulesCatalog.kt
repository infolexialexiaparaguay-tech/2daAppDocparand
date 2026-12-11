package com.example.data.model

enum class ParaguayanModuleId {
    CIVIL,
    PENAL,
    LABORAL,
    CONSTITUCIONAL,
    ADMINISTRATIVO,
    COMERCIAL,
    NINEZ,
    TRIBUTARIO,
    PROCESAL_CIVIL,
    FAMILIA,
    AMBIENTAL_AGRARIO,
    PRIVACIDAD_IA
}

enum class ModuleBranchCategory(val label: String) {
    TODOS("Todos (12)"),
    PRIVADO("Derecho Privado"),
    PUBLICO("Público y Garantías"),
    SOCIAL("Social y Especial")
}

data class ModuleQueryPreset(
    val label: String,
    val focusType: String,
    val prompt: String
)

data class LexModuleInfo(
    val id: ParaguayanModuleId,
    val number: String,
    val title: String,
    val shortName: String,
    val fueroBadge: String,
    val category: ModuleBranchCategory,
    val summary: String,
    val legalBasis: String,
    val keyLaws: List<String>,
    val officialUrl: String,
    val secondaryUrls: List<OfficialSource>,
    val actionHint: String,
    val toolTitle: String,
    val toolDescription: String,
    val aiPromptTemplate: String,
    val draftingPlaceholder: String,
    val systemFocusDirective: String,
    val specializedPresets: List<ModuleQueryPreset>
)

data class CivilInterestResult(
    val capitalGs: Long,
    val interesMoratorioGs: Long,
    val clausulaPenalGs: Long,
    val totalReclamableGs: Long,
    val fundamento: String
)

data class PenalDeadlineEvaluation(
    val etapaResumen: String,
    val riesgoVencimiento: String,
    val accionesRecomendadas: List<String>,
    val fundamento: String
)

data class ConstitutionalCheckResult(
    val esOportuno: String,
    val plazoLegal: String,
    val viaCompetente: String,
    val requisitosClave: List<String>,
    val fundamento: String
)

data class AdminDeadlineResult(
    val estadoPlazo: String,
    val diasRestantes: Int,
    val viaSiguiente: String,
    val fundamento: String
)

data class AlimentariaEstimateResult(
    val jornalesSugeridos: Int,
    val montoEstimadoGs: Long,
    val rangoMinGs: Long,
    val rangoMaxGs: Long,
    val fundamento: String
)

data class TributarioEstimateResult(
    val baseImponibleGs: Long,
    val impuestoCalculadoGs: Long,
    val netoOFinalGs: Long,
    val plazoSumarioDnit: String,
    val fundamento: String
)

data class CpcDeadlineResult(
    val estadoPlazo: String,
    val diasRestantes: Int,
    val efectoProcesal: String,
    val fundamento: String
)

data class SuccessionSharesResult(
    val legitimaGlobalGs: Long,
    val porcionDisponibleGs: Long,
    val cuotaPorHijoGs: Long,
    val cuotaConyugeGs: Long,
    val cuotaAscendientesGs: Long,
    val detalleDistribucion: String,
    val fundamento: String
)

object ParaguayanLegalTools {
    const val JORNAL_MINIMO_MTESS_GS = 117_077L

    fun calculateCivilInterest(
        capitalGs: Long,
        tasaAnualPct: Double,
        mesesMora: Int,
        clausulaPenalPct: Double
    ): CivilInterestResult {
        val safeCapital = capitalGs.coerceAtLeast(0L)
        val safeTasa = tasaAnualPct.coerceIn(0.0, 60.0)
        val safeMeses = mesesMora.coerceAtLeast(0)
        val safePenal = clausulaPenalPct.coerceIn(0.0, 50.0)

        val interes = (safeCapital * (safeTasa / 100.0) * (safeMeses / 12.0)).toLong()
        val clausulaPenal = (safeCapital * (safePenal / 100.0)).toLong()
        val total = safeCapital + interes + clausulaPenal

        return CivilInterestResult(
            capitalGs = safeCapital,
            interesMoratorioGs = interes,
            clausulaPenalGs = clausulaPenal,
            totalReclamableGs = total,
            fundamento = "Arts. 423, 454 y 475 Código Civil Paraguayo (Ley N° 1183/85) — Mora e intereses"
        )
    }

    fun evaluatePenalDeadlines(
        tipoProcedimiento: String,
        mesesTranscurridos: Int,
        conPrisionPreventiva: Boolean,
        penaMaximaAnios: Int
    ): PenalDeadlineEvaluation {
        val meses = mesesTranscurridos.coerceAtLeast(0)
        val penaMaxMeses = penaMaximaAnios.coerceIn(1, 30) * 12

        val limiteOrdinarioMeses = if (tipoProcedimiento == "Abreviado / Flagrancia") 3 else 6
        val riesgo = when {
            conPrisionPreventiva && meses >= minOf(24, penaMaxMeses) ->
                "ALERTA CRÍTICA: Prisión preventiva alcanzó tope máximo o pena mínima (Art. 236 CN / Art. 252 CPP). Solicitar revisión inmediata."
            meses >= limiteOrdinarioMeses ->
                "VENCIDO O EN PRÓRROGA: Etapa preparatoria superó $limiteOrdinarioMeses meses. Verificar acusación fiscal o prórroga extraordinaria (Art. 324/326 CPP)."
            limiteOrdinarioMeses - meses <= 1 ->
                "PRÓXIMO A VENCER: Queda ≤ 1 mes de etapa preparatoria ordinaria. Controlar diligencias pendientes."
            else ->
                "EN TÉRMINO: Restan ${limiteOrdinarioMeses - meses} meses del plazo ordinario de etapa preparatoria."
        }

        val acciones = buildList {
            add("Verificar fecha del acta de imputación y cómputo exacto en CSJ Gestión.")
            if (conPrisionPreventiva) {
                add("Controlar revisión trimestral de medidas cautelares (Art. 250 CPP) y proporcionalidad (Art. 252 CPP).")
            }
            if (meses >= limiteOrdinarioMeses) {
                add("Analizar planteamiento de extinción de la acción o intimación al Ministerio Público (Art. 136 y 139 CPP).")
            } else {
                add("Ofrecer diligencias de descargo o salida alternativa (criterio de oportunidad, suspensión condicional).")
            }
        }

        return PenalDeadlineEvaluation(
            etapaResumen = "Etapa Preparatoria ($tipoProcedimiento): $meses meses transcurridos",
            riesgoVencimiento = riesgo,
            accionesRecomendadas = acciones,
            fundamento = "Ley N° 1286/98 CPP (Arts. 136, 250, 252, 324, 326) · Ley N° 1160/97 CP (Art. 102) · Art. 236 CN"
        )
    }

    fun evaluateConstitutionalRemedy(
        garantia: String,
        diasHabilesDesdeActo: Int
    ): ConstitutionalCheckResult {
        val dias = diasHabilesDesdeActo.coerceAtLeast(0)
        return when (garantia) {
            "Amparo Constitucional" -> {
                val enPlazo = dias <= 60
                ConstitutionalCheckResult(
                    esOportuno = if (enPlazo) "EN PLAZO (Dentro de los 60 días hábiles desde el acto)" else "EXTEMPORÁNEO (> 60 días hábiles, salvo lesión continuada)",
                    plazoLegal = "60 días hábiles (Art. 567 CPC) · Traslado urgente 3 días (Art. 572 CPC)",
                    viaCompetente = "Juzgado de Primera Instancia de turno de la jurisdicción del acto",
                    requisitosClave = listOf(
                        "Acto u omisión manifiestamente ilegítimo de autoridad o particular (Art. 134 CN).",
                        "Inexistencia de vía judicial ordinaria eficaz por la urgencia del daño.",
                        "No procede contra resoluciones judiciales ni en tramitación de elecciones."
                    ),
                    fundamento = "Art. 134 Constitución Nacional · Arts. 565–588 Código Procesal Civil"
                )
            }
            "Acción de Inconstitucionalidad" -> {
                val enPlazo = dias <= 9
                ConstitutionalCheckResult(
                    esOportuno = if (enPlazo) "EN PLAZO (Dentro de 9 días hábiles contra resolución judicial)" else "VERIFICAR CADUCIDAD (> 9 días hábiles para resoluciones judiciales; imprescriptible para actos normativos generales)",
                    plazoLegal = "9 días hábiles desde notificación de sentencia/auto (Art. 551 CPC)",
                    viaCompetente = "Sala Constitucional de la Corte Suprema de Justicia (Art. 132 CN)",
                    requisitosClave = listOf(
                        "Individualizar concretamente la norma o resolución impugnada.",
                        "Citar con precisión los artículos constitucionales vulnerados y demostrar agravio concreto.",
                        "Acreditar agotamiento o gravamen irreparable si ataca sentencia definitiva."
                    ),
                    fundamento = "Arts. 132 y 260 Constitución Nacional · Ley N° 609/95 · Arts. 550–564 CPC"
                )
            }
            "Hábeas Data" -> ConstitutionalCheckResult(
                esOportuno = "DISPONIBLE EN CUALQUIER MOMENTO mientras subsista el registro cuestionado",
                plazoLegal = "Procedimiento sumario constitucional (sin caducidad mientras conste el dato)",
                viaCompetente = "Juzgado de Primera Instancia en lo Civil/Comercial o Garantías",
                requisitosClave = listOf(
                    "Identificar el banco de datos público o privado y los datos personales inexactos o ilegítimos.",
                    "Acreditar pedido previo o urgencia de actualización, rectificación o destrucción (Art. 135 CN).",
                    "Concordar con derechos ARCO de la Ley N° 7593/2025 de Protección de Datos Personales."
                ),
                fundamento = "Art. 135 Constitución Nacional · Ley N° 7593/2025"
            )
            else -> ConstitutionalCheckResult(
                esOportuno = "URGENTE — Sin plazo de caducidad (habilitación de días y horas)",
                plazoLegal = "Inmediato · Informe requerido en el día / hasta 24 horas",
                viaCompetente = "Cualquier Juzgado de Primera Instancia o Sala Penal de la CSJ",
                requisitosClave = listOf(
                    "Modalidad Preventiva, Reparadora o Genérica (Art. 133 CN).",
                    "Describir detención ilegítima, amenaza cierta a la libertad física o agravamiento de condiciones.",
                    "No requiere patrocinio estricto para su presentación urgente."
                ),
                fundamento = "Art. 133 Constitución Nacional · Ley N° 1500/99 Reglamentaria del Hábeas Corpus"
            )
        }
    }

    fun calculateAdminDeadline(
        recursoOProcedimiento: String,
        diasHabilesTranscurridos: Int
    ): AdminDeadlineResult {
        val transcurridos = diasHabilesTranscurridos.coerceAtLeast(0)
        val (plazoTotal, siguiente, base) = when (recursoOProcedimiento) {
            "Recurso de Reconsideración" -> Triple(10, "Recurso Jerárquico ante la máxima autoridad institucional", "Ley N° 6715/21 de Procedimientos Administrativos")
            "Recurso Jerárquico" -> Triple(10, "Demanda Contencioso-Administrativa ante el Tribunal de Cuentas", "Ley N° 6715/21 de Procedimientos Administrativos")
            "Demanda Contencioso-Administrativa" -> Triple(18, "Tribunal de Cuentas (Primera o Segunda Sala)", "Ley N° 1462/35 Art. 4 — 18 días hábiles")
            else -> Triple(5, "Protesta o Impugnación ante la DNCP (Portal SICP)", "Ley N° 7021/22 de Suministros y Contrataciones Públicas")
        }
        val restantes = plazoTotal - transcurridos
        val estado = when {
            restantes < 0 -> "PLAZO VENCIDO (Excedido por ${-restantes} días hábiles)"
            restantes == 0 -> "ÚLTIMO DÍA HÁBIL (Vence hoy al cierre administrativo)"
            restantes <= 2 -> "URGENTE: Quedan $restantes días hábiles de $plazoTotal"
            else -> "EN TÉRMINO: Quedan $restantes días hábiles de $plazoTotal"
        }
        return AdminDeadlineResult(
            estadoPlazo = estado,
            diasRestantes = restantes,
            viaSiguiente = siguiente,
            fundamento = base
        )
    }

    fun calculateAlimentariaJornales(
        ingresosMensualesGs: Long,
        cantidadHijos: Int,
        incluyeGastosEscolaresSalud: Boolean
    ): AlimentariaEstimateResult {
        val ingresos = ingresosMensualesGs.coerceAtLeast(0L)
        val hijos = cantidadHijos.coerceIn(1, 8)
        val basePorHijoPct = when (hijos) {
            1 -> 0.22
            2 -> 0.32
            3 -> 0.40
            else -> 0.48
        }
        val bonusFactor = if (incluyeGastosEscolaresSalud) 1.15 else 1.0
        val estimadoRaw = (ingresos * basePorHijoPct * bonusFactor).toLong()
        val pisoJornales = (4 * hijos).coerceAtLeast(4)
        val estimadoFinal = maxOf(estimadoRaw, pisoJornales * JORNAL_MINIMO_MTESS_GS)
        val jornales = (estimadoFinal / JORNAL_MINIMO_MTESS_GS).toInt().coerceAtLeast(pisoJornales)

        return AlimentariaEstimateResult(
            jornalesSugeridos = jornales,
            montoEstimadoGs = jornales * JORNAL_MINIMO_MTESS_GS,
            rangoMinGs = (jornales * 0.85).toLong().coerceAtLeast(3) * JORNAL_MINIMO_MTESS_GS,
            rangoMaxGs = (jornales * 1.20).toLong() * JORNAL_MINIMO_MTESS_GS,
            fundamento = "Ley N° 1680/01 CNA (Arts. 185–191) y Ley N° 6486/20 · Referencia en Jornales MTESS (Gs. 117.077)"
        )
    }

    fun calculateTributarioParaguay(
        montoBrutoGs: Long,
        regimen: String
    ): TributarioEstimateResult {
        val monto = montoBrutoGs.coerceAtLeast(0L)
        return when (regimen) {
            "IVA 10% (Incluido)" -> {
                val impuesto = monto / 11L
                val base = monto - impuesto
                TributarioEstimateResult(
                    baseImponibleGs = base,
                    impuestoCalculadoGs = impuesto,
                    netoOFinalGs = monto,
                    plazoSumarioDnit = "Descargo en sumario DNIT: 10 días hábiles (Art. 225 Ley 125/91)",
                    fundamento = "Ley N° 6380/19 Art. 90 — Tasa general IVA 10% (divisor 11)"
                )
            }
            "IVA 5% (Incluido)" -> {
                val impuesto = monto / 21L
                val base = monto - impuesto
                TributarioEstimateResult(
                    baseImponibleGs = base,
                    impuestoCalculadoGs = impuesto,
                    netoOFinalGs = monto,
                    plazoSumarioDnit = "Descargo en sumario DNIT: 10 días hábiles (Art. 225 Ley 125/91)",
                    fundamento = "Ley N° 6380/19 Art. 90 — Tasa reducida IVA 5% (canasta/inmuebles/salud, divisor 21)"
                )
            }
            "IRE Simple (30% Renta Neta Presunta · 10%)" -> {
                val rentaPresunta = (monto * 0.30).toLong()
                val ire = (rentaPresunta * 0.10).toLong()
                TributarioEstimateResult(
                    baseImponibleGs = rentaPresunta,
                    impuestoCalculadoGs = ire,
                    netoOFinalGs = monto - ire,
                    plazoSumarioDnit = "Reconsideración tributaria: 10 días hábiles ante DNIT (Art. 234 Ley 125/91)",
                    fundamento = "Ley N° 6380/19 Art. 26 — IRE Simple (10% sobre el menor entre renta real o 30% presunto)"
                )
            }
            else -> { // IRP Servicios Personales escalonado orientativo (8% primer tramo hasta 50M, 9% 50-150M, 10% exceso)
                val ireTramo = when {
                    monto <= 50_000_000L -> (monto * 0.08).toLong()
                    monto <= 150_000_000L -> (50_000_000L * 0.08 + (monto - 50_000_000L) * 0.09).toLong()
                    else -> (50_000_000L * 0.08 + 100_000_000L * 0.09 + (monto - 150_000_000L) * 0.10).toLong()
                }
                TributarioEstimateResult(
                    baseImponibleGs = monto,
                    impuestoCalculadoGs = ireTramo,
                    netoOFinalGs = monto - ireTramo,
                    plazoSumarioDnit = "Sumario Art. 225 Ley 125/91: 10 días hábiles · Acción Contenciosa: 18 días hábiles",
                    fundamento = "Ley N° 6380/19 Art. 69 — IRP Rentas por Servicios Personales (8% / 9% / 10%)"
                )
            }
        }
    }

    fun calculateCpcDeadline(
        actoProcesal: String,
        diasHabilesTranscurridos: Int
    ): CpcDeadlineResult {
        val transcurridos = diasHabilesTranscurridos.coerceAtLeast(0)
        val (plazo, efecto, base) = when (actoProcesal) {
            "Contestación Demanda Ordinaria" -> Triple(18, "Preclusión y declaración de rebeldía a pedido de parte (Art. 68/235 CPC)", "Art. 234 CPC — 18 días hábiles")
            "Oposición Excepciones Juicio Ejecutivo" -> Triple(5, "Habilita sentencia de remate directa si no se oponen excepciones (Art. 460 CPC)", "Art. 460 CPC — 5 días hábiles")
            "Apelación de Sentencia Definitiva" -> Triple(5, "Consentimiento y ejecutoria de la Sentencia Definitiva", "Art. 396 CPC — 5 días hábiles")
            "Apelación de Auto Interlocutorio" -> Triple(3, "Firmeza del Auto Interlocutorio (reposición también 3 días)", "Art. 396 CPC — 3 días hábiles")
            else -> Triple(9, "Traslado de excepciones previas o expresión de agravios según trámite", "Arts. 225 / 421 CPC — 6 a 9 días hábiles")
        }
        val restantes = plazo - transcurridos
        val estado = when {
            restantes < 0 -> "VENCIDO (${-restantes} días hábiles excedidos)"
            restantes == 0 -> "VENCE HOY (Último día hábil · Presentar antes del cierre o 9:00 hs cargo)"
            restantes <= 2 -> "URGENTE: Quedan $restantes días hábiles de $plazo"
            else -> "VIGENTE: Quedan $restantes días hábiles de $plazo"
        }
        return CpcDeadlineResult(
            estadoPlazo = estado,
            diasRestantes = restantes,
            efectoProcesal = efecto,
            fundamento = "Ley N° 1337/88 Código Procesal Civil · $base"
        )
    }

    fun calculateSuccessionShares(
        caudalNetoGs: Long,
        cantidadHijos: Int,
        conConyugeSupestite: Boolean,
        conAscendientes: Boolean
    ): SuccessionSharesResult {
        val caudal = caudalNetoGs.coerceAtLeast(0L)
        val hijos = cantidadHijos.coerceAtLeast(0)
        return when {
            hijos > 0 -> {
                val legitima = (caudal * 0.80).toLong() // 4/5 descendientes (Art. 2598 CC)
                val disponible = caudal - legitima
                val divisores = hijos + if (conConyugeSupestite) 1 else 0
                val cuotaIndividual = if (divisores > 0) caudal / divisores else 0L
                SuccessionSharesResult(
                    legitimaGlobalGs = legitima,
                    porcionDisponibleGs = disponible,
                    cuotaPorHijoGs = cuotaIndividual,
                    cuotaConyugeGs = if (conConyugeSupestite) cuotaIndividual else 0L,
                    cuotaAscendientesGs = 0L,
                    detalleDistribucion = if (conConyugeSupestite) {
                        "Concurrencia de $hijos hijo(s) y cónyuge supérstite en bienes propios por partes iguales ($divisores partes). En gananciales el cónyuge retira su 50% societario."
                    } else {
                        "Herencia intestada dividida en $hijos parte(s) igual(es) entre descendientes; 20% (1/5) de porción disponible testamentaria."
                    },
                    fundamento = "Código Civil Paraguayo Libro V (Arts. 2583, 2586, 2598) · Ley N° 1/92"
                )
            }
            conAscendientes -> {
                val legitima = (caudal * 2) / 3
                val disponible = caudal - legitima
                val conyugeParte = if (conConyugeSupestite) caudal / 2 else 0L
                val ascendParte = caudal - conyugeParte
                SuccessionSharesResult(
                    legitimaGlobalGs = legitima,
                    porcionDisponibleGs = disponible,
                    cuotaPorHijoGs = 0L,
                    cuotaConyugeGs = conyugeParte,
                    cuotaAscendientesGs = ascendParte,
                    detalleDistribucion = if (conConyugeSupestite) {
                        "Sin descendientes: concurren cónyuge supérstite (50%) y ascendientes (50%) sobre bienes propios del causante."
                    } else {
                        "Sin descendientes ni cónyuge: heredan íntegramente los ascendientes (legítima 2/3, porción disponible 1/3)."
                    },
                    fundamento = "Código Civil Paraguayo Libro V (Arts. 2584, 2587, 2598)"
                )
            }
            conConyugeSupestite -> {
                val legitima = (caudal * 2) / 3
                SuccessionSharesResult(
                    legitimaGlobalGs = legitima,
                    porcionDisponibleGs = caudal - legitima,
                    cuotaPorHijoGs = 0L,
                    cuotaConyugeGs = caudal,
                    cuotaAscendientesGs = 0L,
                    detalleDistribucion = "Sin descendientes ni ascendientes: el cónyuge supérstite hereda la totalidad ab intestato (legítima 2/3).",
                    fundamento = "Código Civil Paraguayo Libro V (Arts. 2588, 2598)"
                )
            }
            else -> SuccessionSharesResult(
                legitimaGlobalGs = 0L,
                porcionDisponibleGs = caudal,
                cuotaPorHijoGs = 0L,
                cuotaConyugeGs = 0L,
                cuotaAscendientesGs = 0L,
                detalleDistribucion = "Sin herederos forzosos: libre disposición testamentaria del 100%, o llamamiento de colaterales hasta el 4° grado.",
                fundamento = "Código Civil Paraguayo Libro V (Arts. 2592, 2598)"
            )
        }
    }

    fun anonymizeParaguayanPii(input: String): String {
        var out = input
        out = out.replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[EMAIL_ANONIMIZADO]")
        out = out.replace(Regex("\\b\\d{1,2}\\.?\\d{3}\\.?\\d{3}(?:-\\d)?\\b"), "[CI_RUC_ANONIMIZADO]")
        out = out.replace(Regex("(?:\\+?595|0)?\\s?9\\d{2}[\\s-]?\\d{3}[\\s-]?\\d{3}"), "[TELEFONO_ANONIMIZADO]")
        return out
    }
}

object ParaguayanModulesCatalog {
    val modules: List<LexModuleInfo> = listOf(
        LexModuleInfo(
            id = ParaguayanModuleId.CIVIL,
            number = "MÓDULO 01",
            title = "Civil y Obligaciones",
            shortName = "Civil",
            fueroBadge = "Fuero Civil",
            category = ModuleBranchCategory.PRIVADO,
            summary = "Contratos civiles, responsabilidad civil, daños y perjuicios, derechos reales y regulación de honorarios bajo la Ley N° 1183/85 y Ley N° 1376/88.",
            legalBasis = "Código Civil Ley N° 1183/85 · Ley N° 1376/88",
            keyLaws = listOf(
                "Ley N° 1183/85 — Código Civil Paraguayo (Contratos, Obligaciones y Reales)",
                "Ley N° 1376/88 y mod. Ley N° 4590/12 — Arancel de Honorarios",
                "Ley N° 1334/98 — Defensa del Consumidor y del Usuario"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Texto del Código Civil y reformas", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Jurisprudencia", "Fallos de Salas Civiles CSJ", "https://www.csj.gov.py/jurisprudencia/")
            ),
            actionHint = "Abrir Fuero Civil",
            toolTitle = "Calculadora de Interés Moratorio y Cláusula Penal",
            toolDescription = "Liquida intereses moratorios y cláusula penal conforme a los Arts. 423, 454 y 475 del Código Civil, más acceso directo a Honorarios.",
            aiPromptTemplate = "Analiza los elementos de la responsabilidad civil contractual y el cómputo de intereses moratorios conforme al Código Civil Paraguayo (Ley N° 1183/85).",
            draftingPlaceholder = "Ej.: Incumplimiento de contrato de locación/obra por Gs. 85.000.000 con mora de 6 meses...",
            systemFocusDirective = "Especialista en Derecho Civil y de las Obligaciones de Paraguay (Ley N° 1183/85). Cita libros, artículos pertinentes y distingue daño emergente, lucro cesante y daño moral.",
            specializedPresets = listOf(
                ModuleQueryPreset("Resolución contractual", "Análisis Jurídico", "Explica requisitos para resolver un contrato bilateral por incumplimiento y reclamar daños según el Código Civil Paraguayo."),
                ModuleQueryPreset("Cláusula penal e intereses", "Borrador de Escrito", "Redacta una intimación extrajudicial por mora en obligación dineraria con reserva de intereses y cláusula penal (CC Paraguay)."),
                ModuleQueryPreset("Usucapión / Posesión", "Checklist Procesal", "Lista los recaudos probatorios y procesales para promover demanda de usucapión veinteañal en Paraguay.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.PENAL,
            number = "MÓDULO 02",
            title = "Penal y Procesal Penal",
            shortName = "Penal",
            fueroBadge = "Fuero Penal",
            category = ModuleBranchCategory.PUBLICO,
            summary = "Control de etapa preparatoria, revisión de medidas cautelares, extinción de la acción penal, salidas alternativas y recursos en el CPP.",
            legalBasis = "Código Penal Ley N° 1160/97 · CPP Ley N° 1286/98",
            keyLaws = listOf(
                "Ley N° 1160/97 — Código Penal (y mod. Ley N° 3440/08)",
                "Ley N° 1286/98 — Código Procesal Penal del Paraguay",
                "Constitución Nacional Arts. 16, 17, 19 y 236 (Garantías y Prisión Preventiva)"
            ),
            officialUrl = "https://www.csj.gov.py/jurisprudencia/",
            secondaryUrls = listOf(
                OfficialSource("CSJ Jurisprudencia", "Sala Penal de la Corte Suprema", "https://www.csj.gov.py/jurisprudencia/"),
                OfficialSource("Poder Judicial", "Portal Judicial y Acordadas Penales", "https://www.pj.gov.py/")
            ),
            actionHint = "Abrir Fuero Penal",
            toolTitle = "Control de Plazos Penales y Prisión Preventiva",
            toolDescription = "Evalúa el vencimiento de la etapa preparatoria (Art. 324 CPP), prórroga extraordinaria y límites de prisión preventiva (Art. 236 CN / Art. 252 CPP).",
            aiPromptTemplate = "Analiza la procedencia de la revisión de medidas cautelares y los plazos de duración máxima del proceso penal (Art. 136 y 252 CPP Paraguay).",
            draftingPlaceholder = "Ej.: Imputación por estafa hace 7 meses con arresto domiciliario; evaluar extinción o sobreseimiento...",
            systemFocusDirective = "Especialista en Derecho Penal y Procesal Penal paraguayo (Ley 1160/97 y Ley 1286/98). Prioriza garantías constitucionales (Arts. 16-20 CN), plazos perentorios y salidas procesales.",
            specializedPresets = listOf(
                ModuleQueryPreset("Revisión cautelar", "Borrador de Escrito", "Estructura un pedido de revisión de prisión preventiva y sustitución por medidas menos gravosas conforme al Art. 245 y 250 CPP Paraguay."),
                ModuleQueryPreset("Extinción Art. 136 CPP", "Análisis Jurídico", "Detalla cuándo opera la extinción de la acción penal por duración máxima del procedimiento en Paraguay."),
                ModuleQueryPreset("Nulidad de imputación", "Checklist Procesal", "Verifica los requisitos de validez del acta de imputación fiscal según el Art. 302 del CPP y acordadas vigentes.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.LABORAL,
            number = "MÓDULO 03",
            title = "Laboral y Seguridad Social",
            shortName = "Laboral",
            fueroBadge = "Fuero Laboral",
            category = ModuleBranchCategory.SOCIAL,
            summary = "Despidos, estabilidad laboral (10 años), indemnizaciones, horas extras, inspecciones MTESS (Decreto N° 1989/24) y seguridad social IPS.",
            legalBasis = "Código del Trabajo Ley N° 213/93 · Decreto N° 1989/24 MTESS",
            keyLaws = listOf(
                "Ley N° 213/93 — Código del Trabajo (y mod. Ley N° 496/95)",
                "Ley N° 742/61 — Código Procesal del Trabajo",
                "Decreto N° 1989/24 y Resoluciones MTESS sobre jornal mínimo y sumarios"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Código del Trabajo y Ley 742/61", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Jurisprudencia", "Criterios en materia laboral", "https://www.csj.gov.py/jurisprudencia/")
            ),
            actionHint = "Abrir Fuero Laboral",
            toolTitle = "Checklist de Cumplimiento MTESS y Liquidación",
            toolDescription = "Audita obligaciones laborales críticas ante fiscalización del MTESS e IPS y abre directamente la calculadora de liquidación Ley N° 213/93.",
            aiPromptTemplate = "¿Qué rubros integran la liquidación por despido injustificado y estabilidad especial tras 10 años según la Ley N° 213/93?",
            draftingPlaceholder = "Ej.: Trabajador con 4 años de antigüedad despedido verbalmente sin preaviso ni comprobante de IPS...",
            systemFocusDirective = "Especialista en Derecho Laboral y Procesal Laboral de Paraguay (Ley N° 213/93 y Ley N° 742/61). Aplica el principio protectorio, carga de la prueba del despido y protocolos MTESS.",
            specializedPresets = listOf(
                ModuleQueryPreset("Estabilidad 10 años", "Análisis Jurídico", "Explica la protección de estabilidad especial al superar 10 años de servicio (Art. 94 y 96 Código del Trabajo Paraguay)."),
                ModuleQueryPreset("Demanda laboral", "Borrador de Escrito", "Elabora esquema de demanda laboral por despido injustificado y cobro de haberes adeudados ante el Juzgado Laboral."),
                ModuleQueryPreset("Inspección MTESS", "Checklist Procesal", "Enumera documentos obligatorios ante inspección laboral del MTESS según Decreto N° 1989/24.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.CONSTITUCIONAL,
            number = "MÓDULO 04",
            title = "Constitucional y Garantías",
            shortName = "Constitucional",
            fueroBadge = "Sala Constitucional",
            category = ModuleBranchCategory.PUBLICO,
            summary = "Acción y excepción de inconstitucionalidad, amparo constitucional, hábeas data y hábeas corpus ante juzgados y Sala Constitucional CSJ.",
            legalBasis = "Constitución Nacional Arts. 131–136 · Ley N° 609/95 · CPC Arts. 550–588",
            keyLaws = listOf(
                "Constitución Nacional de la República del Paraguay (1992) Arts. 131–136 y 260",
                "Ley N° 609/95 — Que organiza la Corte Suprema de Justicia",
                "Código Procesal Civil Arts. 550–588 (Inconstitucionalidad y Amparo)"
            ),
            officialUrl = "https://www.csj.gov.py/jurisprudencia/",
            secondaryUrls = listOf(
                OfficialSource("CSJ Jurisprudencia", "Resoluciones de la Sala Constitucional", "https://www.csj.gov.py/jurisprudencia/"),
                OfficialSource("CSJ Legislación", "Acordadas de la CSJ", "https://www.csj.gov.py/legislacion/")
            ),
            actionHint = "Abrir Garantías",
            toolTitle = "Verificador de Admisibilidad y Plazos Constitucionales",
            toolDescription = "Comprueba oportunidad procesal, órgano competente y requisitos formales de Amparo, Inconstitucionalidad, Hábeas Data y Hábeas Corpus.",
            aiPromptTemplate = "Detalla los requisitos de admisibilidad formal de la Acción de Inconstitucionalidad contra sentencias definitivas ante la Sala Constitucional CSJ.",
            draftingPlaceholder = "Ej.: Auto Interlocutorio firme violatorio del debido proceso notificado hace 5 días hábiles...",
            systemFocusDirective = "Especialista en Derecho Procesal Constitucional de Paraguay (CN 1992, Ley 609/95, Arts. 550-588 CPC). Evalúa estrictamente requisitos formales de admisibilidad y arbitrariedad.",
            specializedPresets = listOf(
                ModuleQueryPreset("Sentencia arbitraria", "Análisis Jurídico", "¿Cuándo admite la Sala Constitucional de la CSJ la acción de inconstitucionalidad por sentencia arbitraria?"),
                ModuleQueryPreset("Amparo urgente", "Borrador de Escrito", "Redacta esquema de demanda de Amparo Constitucional por omisión administrativa grave con medida cautelar de urgencia."),
                ModuleQueryPreset("Hábeas Data y Ley 7593", "Checklist Procesal", "Compara el Hábeas Data del Art. 135 CN con los mecanismos de tutela de la Ley N° 7593/2025.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.ADMINISTRATIVO,
            number = "MÓDULO 05",
            title = "Administrativo y Contrataciones",
            shortName = "Administrativo",
            fueroBadge = "Contencioso / DNCP",
            category = ModuleBranchCategory.PUBLICO,
            summary = "Procedimiento administrativo, recursos de reconsideración y jerárquico, licitaciones públicas (Ley 7021/22), función pública y Tribunal de Cuentas.",
            legalBasis = "Ley N° 6715/21 · Ley N° 7021/22 DNCP · Ley N° 1462/35",
            keyLaws = listOf(
                "Ley N° 6715/21 — De Procedimientos Administrativos",
                "Ley N° 7021/22 — Suministro y Contrataciones Públicas (DNCP)",
                "Ley N° 1462/35 — Procedimiento Contencioso-Administrativo (18 días)"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Leyes 6715/21, 7021/22 y 7445/25", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Jurisprudencia", "Fallos Tribunal de Cuentas y Sala Penal CSJ", "https://www.csj.gov.py/jurisprudencia/")
            ),
            actionHint = "Abrir Administrativo",
            toolTitle = "Control de Plazos Administrativos, DNCP y Tribunal de Cuentas",
            toolDescription = "Calcula días hábiles restantes para Reconsideración, Jerárquico, Protesta DNCP y Demanda Contencioso-Administrativa.",
            aiPromptTemplate = "Explica la vía recursiva previa obligatoria bajo la Ley N° 6715/21 antes de accionar ante el Tribunal de Cuentas en Paraguay.",
            draftingPlaceholder = "Ej.: Resolución de descalificación en licitación DNCP notificada hace 3 días hábiles...",
            systemFocusDirective = "Especialista en Derecho Administrativo y Contrataciones Públicas del Paraguay (Ley 6715/21, Ley 7021/22, Ley 1462/35). Cuida agotamiento de vía administrativa y plazos.",
            specializedPresets = listOf(
                ModuleQueryPreset("Protesta DNCP", "Checklist Procesal", "Describe plazos, causales y garantías exigidas para interponer una protesta en licitación bajo la Ley N° 7021/22."),
                ModuleQueryPreset("Silencio administrativo", "Análisis Jurídico", "¿Cómo opera el silencio administrativo negativo en la Ley N° 6715/21 para habilitar el Tribunal de Cuentas?"),
                ModuleQueryPreset("Recurso de reconsideración", "Borrador de Escrito", "Estructura un recurso de reconsideración contra resolución administrativa sancionatoria en Paraguay.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.COMERCIAL,
            number = "MÓDULO 06",
            title = "Comercial, Societario y Ejecutivo",
            shortName = "Comercial",
            fueroBadge = "Mercantil / EAS",
            category = ModuleBranchCategory.PRIVADO,
            summary = "Títulos de crédito (pagarés, cheques), juicio ejecutivo (Arts. 439–466 CPC), constitución de EAS, SRL y SA, y convocatoria/quiebras.",
            legalBasis = "Ley N° 1034/83 · EAS Ley N° 6480/20 · CPC Arts. 439–466",
            keyLaws = listOf(
                "Ley N° 1034/83 — Del Comerciante",
                "Ley N° 6480/20 — Empresas por Acciones Simplificadas (EAS)",
                "Código Procesal Civil Arts. 439–466 (Juicio Ejecutivo) y Ley N° 154/69 Quiebras"
            ),
            officialUrl = "https://www.csj.gov.py/legislacion/",
            secondaryUrls = listOf(
                OfficialSource("CSJ Legislación", "Código Procesal Civil y normas mercantiles", "https://www.csj.gov.py/legislacion/"),
                OfficialSource("BACN Leyes Paraguayas", "Ley 6480/20 EAS y Ley 1034/83", "https://www.bacn.gov.py/leyes-paraguayas")
            ),
            actionHint = "Abrir Comercial",
            toolTitle = "Verificador de Títulos Ejecutivos y Tipos Societarios (EAS/SRL/SA)",
            toolDescription = "Consulta fuerza ejecutiva y excepciones del Art. 462 CPC o compara requisitos societarios entre EAS, SRL y SA en Paraguay.",
            aiPromptTemplate = "Compara ventajas fiscales, de responsabilidad y gobernanza entre constituir una EAS (Ley 6480/20) y una SRL o SA en Paraguay.",
            draftingPlaceholder = "Ej.: Pagaré vencido con firma certificada sin protesto por Gs. 120.000.000...",
            systemFocusDirective = "Especialista en Derecho Comercial, Societario y Juicio Ejecutivo de Paraguay (Ley 1034/83, Ley 6480/20, Arts. 439-466 CPC). Precisa requisitos cartulares y excepciones taxativas.",
            specializedPresets = listOf(
                ModuleQueryPreset("Excepciones Art. 462 CPC", "Análisis Jurídico", "Explica las excepciones taxativas admisibles en el juicio ejecutivo paraguayo (Art. 462 CPC) y carga probatoria."),
                ModuleQueryPreset("Preparar acción ejecutiva", "Borrador de Escrito", "Redacta modelo orientativo de escrito de preparación de acción ejecutiva para reconocimiento de firma de documento privado."),
                ModuleQueryPreset("EAS vs SRL", "Checklist Procesal", "Resume requisitos de constitución digital de una EAS ante el SUACE bajo la Ley N° 6480/20.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.NINEZ,
            number = "MÓDULO 07",
            title = "Niñez y Adolescencia",
            shortName = "Niñez",
            fueroBadge = "Fuero Niñez",
            category = ModuleBranchCategory.SOCIAL,
            summary = "Asistencia alimentaria en jornales mínimos, régimen de relacionamiento, convivencia, venias para viajar y medidas de protección CNA.",
            legalBasis = "Código de la Niñez Ley N° 1680/01 · Ley N° 6486/20",
            keyLaws = listOf(
                "Ley N° 1680/01 — Código de la Niñez y la Adolescencia (Arts. 185+ Asistencia Alimentaria)",
                "Ley N° 6486/20 — Promoción y Protección del Derecho a Vivir en Familia",
                "Constitución Nacional Art. 54 — Interés Superior del Niño"
            ),
            officialUrl = "https://www.pj.gov.py/",
            secondaryUrls = listOf(
                OfficialSource("Poder Judicial", "Fuero de la Niñez y Adolescencia PJ", "https://www.pj.gov.py/"),
                OfficialSource("BACN Leyes Paraguayas", "Ley 1680/01 CNA y Ley 6486/20", "https://www.bacn.gov.py/leyes-paraguayas")
            ),
            actionHint = "Abrir Fuero Niñez",
            toolTitle = "Estimador de Asistencia Alimentaria en Jornales (CNA)",
            toolDescription = "Estima el rango orientativo de prestación alimentaria expresado en Jornales Mínimos MTESS (Gs. 117.077) según ingresos e hijos.",
            aiPromptTemplate = "¿Cómo se fija, reajusta y ejecuta la asistencia alimentaria en jornales mínimos conforme al Código de la Niñez y Adolescencia (Ley N° 1680/01)?",
            draftingPlaceholder = "Ej.: Pedido de aumento de asistencia alimentaria para 2 niños escolares y fijación de régimen de convivencia...",
            systemFocusDirective = "Especialista en Derecho de la Niñez y Adolescencia de Paraguay (Ley 1680/01 y Art. 54 CN). Aplica siempre el principio del Interés Superior del Niño y la fijación en jornales mínimos.",
            specializedPresets = listOf(
                ModuleQueryPreset("Asistencia provisoria", "Borrador de Escrito", "Redacta borrador de demanda de asistencia alimentaria con pedido de fijación de alimentos provisorios ante el Juzgado de la Niñez."),
                ModuleQueryPreset("Incumplimiento alimentario", "Análisis Jurídico", "Detalla sanciones civiles y penales (Art. 225 CP) ante el incumplimiento reiterado de asistencia alimentaria."),
                ModuleQueryPreset("Venia para viajar", "Checklist Procesal", "Indica documentos necesarios para tramitar autorización judicial de viaje de menor al exterior en Paraguay.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.TRIBUTARIO,
            number = "MÓDULO 08",
            title = "Tributario y Fiscal (DNIT)",
            shortName = "Tributario",
            fueroBadge = "DNIT / Fiscal",
            category = ModuleBranchCategory.PUBLICO,
            summary = "Simulación impositiva IVA, IRE e IRP, defensa en sumarios administrativos ante la DNIT (Art. 225 Ley 125/91) y prescripción tributaria.",
            legalBasis = "Ley N° 6380/19 Modernización Tributaria · Ley N° 125/91",
            keyLaws = listOf(
                "Ley N° 6380/19 — De Modernización y Simplificación del Sistema Tributario",
                "Ley N° 125/91 — Libro V Procedimiento Tributario ante la DNIT",
                "Ley N° 7143/23 — Creación de la Dirección Nacional de Ingresos Tributarios (DNIT)"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Ley 6380/19 y Ley 125/91", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Jurisprudencia", "Jurisprudencia fiscal y aduanera", "https://www.csj.gov.py/jurisprudencia/")
            ),
            actionHint = "Abrir Tributario",
            toolTitle = "Simulador Tributario Paraguay (IVA / IRE Simple / IRP)",
            toolDescription = "Calcula IVA incluido (10%/5%), IRE Simple presunto e IRP escalonado bajo la Ley N° 6380/19 con plazos de sumario DNIT.",
            aiPromptTemplate = "Explica las etapas del sumario administrativo tributario ante la DNIT (Art. 225 Ley 125/91) y los recursos aplicables en Paraguay.",
            draftingPlaceholder = "Ej.: Acta final de fiscalización DNIT que objeta créditos fiscales de IVA por Gs. 45.000.000...",
            systemFocusDirective = "Especialista en Derecho Tributario de Paraguay (Ley 6380/19, Ley 125/91 Libro V, DNIT). Diferencia claramente obligaciones formales de defraudación y explica plazos de impugnación.",
            specializedPresets = listOf(
                ModuleQueryPreset("Descargo sumario DNIT", "Borrador de Escrito", "Estructura un escrito de descargo administrativo en sumario de determinación tributaria ante la DNIT (Art. 225 Ley 125/91)."),
                ModuleQueryPreset("Prescripción 5 años", "Análisis Jurídico", "¿Cómo se computa e interrumpe la prescripción de obligaciones tributarias de 5 años en el Art. 164 de la Ley 125/91?"),
                ModuleQueryPreset("IVA 5% vs 10%", "Checklist Procesal", "Detalla qué operaciones de servicios legales, inmuebles y alquileres tributan IVA 5% o 10% bajo la Ley 6380/19.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.PROCESAL_CIVIL,
            number = "MÓDULO 09",
            title = "Procesal Civil y Expedientes",
            shortName = "Procesal Civil",
            fueroBadge = "CPC y CSJ",
            category = ModuleBranchCategory.PRIVADO,
            summary = "Cómputo de plazos del CPC, caducidad de instancia, medidas cautelares, recursos procesales y seguimiento en Portal e Ingresos Judiciales CSJ.",
            legalBasis = "Código Procesal Civil Ley N° 1337/88 · Acordadas CSJ",
            keyLaws = listOf(
                "Ley N° 1337/88 — Código Procesal Civil de la República del Paraguay",
                "Acordadas CSJ sobre Tramitación Electrónica e Ingresos Judiciales",
                "Ley N° 879/81 — Código de Organización Judicial"
            ),
            officialUrl = "https://www.csj.gov.py/portal",
            secondaryUrls = listOf(
                OfficialSource("CSJ Portal", "Portal de Servicios Judiciales", "https://www.csj.gov.py/portal"),
                OfficialSource("Ingresos Judiciales CSJ", "Presentación electrónica de escritos", "https://apps.csj.gov.py/ingresos-judiciales")
            ),
            actionHint = "Abrir Procesal CPC",
            toolTitle = "Control de Plazos Procesales CPC y Enlace a Vigilancia",
            toolDescription = "Verifica días hábiles restantes para contestar demanda, oponer excepciones o apelar autos/sentencias bajo el CPC paraguayo.",
            aiPromptTemplate = "Explica las causales y el cómputo de la caducidad de instancia (Art. 172 CPC) y las notificaciones electrónicas vigentes en la CSJ Paraguay.",
            draftingPlaceholder = "Ej.: Cédula electrónica de Sentencia Definitiva recibida hace 3 días hábiles; evaluar apelación y nulidad...",
            systemFocusDirective = "Especialista en Derecho Procesal Civil del Paraguay (Ley 1337/88 y Acordadas CSJ). Precisa plazos en días hábiles, efectos suspensivos/devolutivos y carga de impulso.",
            specializedPresets = listOf(
                ModuleQueryPreset("Caducidad de instancia", "Borrador de Escrito", "Redacta un acuse de caducidad de instancia por inactividad mayor a 6 meses conforme al Art. 172 del CPC Paraguay."),
                ModuleQueryPreset("Medidas cautelares", "Checklist Procesal", "Verifica los tres presupuestos (verosimilitud, peligro en la demora, contracautela) para embargo preventivo en el CPC."),
                ModuleQueryPreset("Reposición c/ apelación", "Análisis Jurídico", "¿Cuándo corresponde interponer recurso de reposición con apelación en subsidio (Art. 390–395 CPC)?")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.FAMILIA,
            number = "MÓDULO 10",
            title = "Familia y Sucesiones",
            shortName = "Familia",
            fueroBadge = "Sucesiones / Fam.",
            category = ModuleBranchCategory.SOCIAL,
            summary = "Divorcio vincular, disolución de sociedad conyugal, apertura de juicios sucesorios, declaratoria de herederos y legítimas hereditarias.",
            legalBasis = "Ley N° 1/92 · Ley N° 45/91 · Código Civil Libro V",
            keyLaws = listOf(
                "Código Civil Paraguayo Libro V — De la Sucesión por Causa de Muerte",
                "Ley N° 1/92 — Reforma Parcial del Código Civil (Régimen Patrimonial del Matrimonio)",
                "Ley N° 45/91 — Del Divorcio Vincular y mod. Ley N° 5422/15"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Ley 1/92, Ley 45/91 y Libro V CC", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Gestión", "Seguimiento de juicios sucesorios", "https://www.csj.gov.py/gestion/")
            ),
            actionHint = "Abrir Sucesiones",
            toolTitle = "Simulador de Cuotas Hereditarias y Porción Legítima",
            toolDescription = "Calcula legítima, porción disponible (1/5 o 1/3) y concurrencia de descendientes, cónyuge supérstite y ascendientes según el Libro V CC.",
            aiPromptTemplate = "¿Cuáles son las etapas procesales del juicio sucesorio ab intestato y el orden de concurrencia entre hijos y cónyuge en el Código Civil Paraguayo?",
            draftingPlaceholder = "Ej.: Causante fallecido en Asunción dejando cónyuge, 3 hijos y dos inmuebles gananciales...",
            systemFocusDirective = "Especialista en Derecho de Familia y Sucesiones de Paraguay (Ley 1/92, Ley 45/91, Libro V CC). Distingue claramente bienes propios de gananciales en la liquidación sucesoria.",
            specializedPresets = listOf(
                ModuleQueryPreset("Apertura sucesión", "Borrador de Escrito", "Redacta modelo orientativo de escrito inicial de apertura de juicio sucesorio ab intestato en Paraguay."),
                ModuleQueryPreset("Gananciales vs Propios", "Análisis Jurídico", "Explica la diferencia entre bienes propios y gananciales al concurrir el cónyuge supérstite con hijos del causante."),
                ModuleQueryPreset("Divorcio mutuo consent.", "Checklist Procesal", "Lista documentos y requisitos para tramitar divorcio por mutuo consentimiento bajo la Ley N° 45/91 y Ley N° 5422/15.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.AMBIENTAL_AGRARIO,
            number = "MÓDULO 11",
            title = "Ambiental y Agrario",
            shortName = "Agrario / Amb.",
            fueroBadge = "Rural / MADES",
            category = ModuleBranchCategory.SOCIAL,
            summary = "Estatuto Agrario, inmuebles rurales y títulos INDERT, evaluación de impacto ambiental (MADES), servidumbres y responsabilidad ambiental.",
            legalBasis = "Ley N° 1863/02 Estatuto Agrario · Ley N° 294/93 EIA · Ley N° 716/96",
            keyLaws = listOf(
                "Ley N° 1863/02 — Que establece el Estatuto Agrario",
                "Ley N° 294/93 — De Evaluación de Impacto Ambiental (MADES)",
                "Ley N° 716/96 — Que sanciona delitos contra el medio ambiente · Ley N° 3001/06"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Estatuto Agrario y Leyes Ambientales", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("CSJ Jurisprudencia", "Criterios en materia agraria y ambiental", "https://www.csj.gov.py/jurisprudencia/")
            ),
            actionHint = "Abrir Ambiental/Agrario",
            toolTitle = "Verificador de Usucapión Agraria y Licencia Ambiental MADES",
            toolDescription = "Evalúa plazos posesorios de inmuebles rurales/urbanos (Art. 1989+ CC / Estatuto Agrario) y exigibilidad de Estudio de Impacto Ambiental (Ley 294/93).",
            aiPromptTemplate = "¿Qué requisitos exige el Estatuto Agrario (Ley N° 1863/02) y el Código Civil para la regularización de tierras rurales o defensa frente a ocupaciones?",
            draftingPlaceholder = "Ej.: Inmueble rural de 180 hectáreas en Caaguazú con explotación agrícola y licencia MADES vencida...",
            systemFocusDirective = "Especialista en Derecho Agrario y Ambiental de Paraguay (Ley 1863/02, Ley 294/93, Ley 716/96, Ley 3001/06). Cuida distinción entre tierras del INDERT, propiedad privada y competencia MADES/INFONA.",
            specializedPresets = listOf(
                ModuleQueryPreset("Licencia ambiental EIA", "Checklist Procesal", "Enumera cuándo es obligatoria la Declaración de Impacto Ambiental (DIA) del MADES según la Ley N° 294/93 y su decreto reglamentario."),
                ModuleQueryPreset("Interdicto de recobrar", "Borrador de Escrito", "Redacta esquema de demanda de interdicto de recobrar o retener la posesión sobre inmueble rural en Paraguay."),
                ModuleQueryPreset("Restricción tierras INDERT", "Análisis Jurídico", "Explica las limitaciones de transferencia y embargo de lotes adjudicados por el INDERT bajo el Estatuto Agrario.")
            )
        ),
        LexModuleInfo(
            id = ParaguayanModuleId.PRIVACIDAD_IA,
            number = "MÓDULO 12",
            title = "Privacidad, Datos e IA Legal",
            shortName = "Datos e IA",
            fueroBadge = "Ley 7593/2025",
            category = ModuleBranchCategory.SOCIAL,
            summary = "Anonimización local de textos procesales (C.I., RUC, emails, teléfonos), firma electrónica/digital y cumplimiento de la Ley N° 7593/2025.",
            legalBasis = "Ley N° 7593/2025 Protección de Datos · Ley N° 4017/10 Firma Digital",
            keyLaws = listOf(
                "Ley N° 7593/2025 — Protección de Datos Personales en la República del Paraguay",
                "Ley N° 4017/10 (mod. Ley N° 4610/12) — Validez Jurídica de la Firma Electrónica y Digital",
                "Ley N° 6822/21 — Servicios de Confianza y Documentos Electrónicos"
            ),
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            secondaryUrls = listOf(
                OfficialSource("BACN Leyes Paraguayas", "Ley 7593/2025, 4017/10 y 6822/21", "https://www.bacn.gov.py/leyes-paraguayas"),
                OfficialSource("Apps CSJ Login", "Acceso con firma/identidad profesional", "https://apps.csj.gov.py/login")
            ),
            actionHint = "Abrir Privacidad e IA",
            toolTitle = "Anonimizador Local PII Paraguay y Auditoría Ley 7593/2025",
            toolDescription = "Enmascara C.I., RUC, teléfonos y correos electrónicos localmente antes de consultar con IA y verifica obligaciones legales de estudios jurídicos.",
            aiPromptTemplate = "Resume las obligaciones principales de la Ley N° 7593/2025 de Protección de Datos Personales para estudios jurídicos que procesan expedientes con IA.",
            draftingPlaceholder = "Ej.: Cláusula de consentimiento informado para clientes de estudio jurídico sobre tratamiento de datos personales...",
            systemFocusDirective = "Especialista en Protección de Datos Personales, Firma Digital y LegalTech de Paraguay (Ley 7593/2025, Ley 4017/10, Ley 6822/21). Prioriza minimización de datos y secreto profesional.",
            specializedPresets = listOf(
                ModuleQueryPreset("Cláusula estudio jurídico", "Borrador de Escrito", "Redacta una cláusula de consentimiento y deber de información conforme a la Ley N° 7593/2025 para clientes de un estudio jurídico."),
                ModuleQueryPreset("Firma digital vs electrónica", "Análisis Jurídico", "Distingue el valor probatorio entre firma electrónica simple y firma digital cualificada bajo la Ley N° 4017/10 y Ley 6822/21."),
                ModuleQueryPreset("Checklist Ley 7593/2025", "Checklist Procesal", "Elabora lista de controles técnicos y jurídicos obligatorios para bases de datos de clientes y expedientes.")
            )
        )
    )
}
