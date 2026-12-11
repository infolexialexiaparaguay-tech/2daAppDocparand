package com.example.ui.screens.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LexModuleInfo
import com.example.data.model.ParaguayanLegalTools
import com.example.data.model.ParaguayanModuleId
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LineNavyGold
import com.example.ui.theme.Navy900
import com.example.util.ExportHelper

@Composable
fun ModuleSpecializedTool(
    module: LexModuleInfo,
    onConsultAiWithSummary: (query: String, context: String) -> Unit,
    onOpenCalculatorMode: (Int) -> Unit,
    onGoToVigilancia: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = module.toolTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = module.toolDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (module.id) {
                ParaguayanModuleId.CIVIL -> CivilInterestTool(onConsultAiWithSummary, onOpenCalculatorMode)
                ParaguayanModuleId.PENAL -> PenalDeadlinesTool(onConsultAiWithSummary)
                ParaguayanModuleId.LABORAL -> LaboralMtessTool(onConsultAiWithSummary, onOpenCalculatorMode)
                ParaguayanModuleId.CONSTITUCIONAL -> ConstitucionalTool(onConsultAiWithSummary)
                ParaguayanModuleId.ADMINISTRATIVO -> AdministrativoTool(onConsultAiWithSummary)
                ParaguayanModuleId.COMERCIAL -> ComercialEjecutivoTool(onConsultAiWithSummary)
                ParaguayanModuleId.NINEZ -> NinezAlimentariaTool(onConsultAiWithSummary)
                ParaguayanModuleId.TRIBUTARIO -> TributarioDnitTool(onConsultAiWithSummary)
                ParaguayanModuleId.PROCESAL_CIVIL -> ProcesalCpcTool(onConsultAiWithSummary, onGoToVigilancia)
                ParaguayanModuleId.FAMILIA -> FamiliaSucesionesTool(onConsultAiWithSummary)
                ParaguayanModuleId.AMBIENTAL_AGRARIO -> AmbientalAgrarioTool(onConsultAiWithSummary)
                ParaguayanModuleId.PRIVACIDAD_IA -> PrivacidadPiiTool(onConsultAiWithSummary)
            }
        }
    }
}

@Composable
private fun CivilInterestTool(
    onConsultAi: (String, String) -> Unit,
    onOpenCalculatorMode: (Int) -> Unit
) {
    var capitalText by rememberSaveable { mutableStateOf("50000000") }
    var tasaText by rememberSaveable { mutableStateOf("18") }
    var mesesText by rememberSaveable { mutableStateOf("6") }
    var penalText by rememberSaveable { mutableStateOf("5") }

    val result = remember(capitalText, tasaText, mesesText, penalText) {
        ParaguayanLegalTools.calculateCivilInterest(
            capitalGs = capitalText.toLongOrNull() ?: 0L,
            tasaAnualPct = tasaText.toDoubleOrNull() ?: 0.0,
            mesesMora = mesesText.toIntOrNull() ?: 0,
            clausulaPenalPct = penalText.toDoubleOrNull() ?: 0.0
        )
    }

    OutlinedTextField(
        value = capitalText,
        onValueChange = { capitalText = it.filter { c -> c.isDigit() } },
        label = { Text("Capital reclamado (Gs.)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = tasaText,
            onValueChange = { tasaText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Tasa anual %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = mesesText,
            onValueChange = { mesesText = it.filter { c -> c.isDigit() } },
            label = { Text("Meses mora") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = penalText,
            onValueChange = { penalText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Penal %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    ResultHighlightBox(
        title = "Total liquidado: ${ExportHelper.formatGs(result.totalReclamableGs)}",
        lines = listOf(
            "Interés moratorio: ${ExportHelper.formatGs(result.interesMoratorioGs)}",
            "Cláusula penal: ${ExportHelper.formatGs(result.clausulaPenalGs)}",
            result.fundamento
        )
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GoldPrimaryButton(
            text = "Consultar con IA",
            icon = Icons.Default.AutoAwesome,
            compact = true,
            onClick = {
                onConsultAi(
                    "Analiza la procedencia y eventual morigeración judicial de intereses moratorios y cláusula penal en un reclamo civil.",
                    "Capital: ${ExportHelper.formatGs(result.capitalGs)}, Tasa anual: $tasaText%, Mora: $mesesText meses, Cláusula penal: $penalText%, Total: ${ExportHelper.formatGs(result.totalReclamableGs)}."
                )
            },
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = { onOpenCalculatorMode(0) },
            shape = RoundedCornerShape(11.dp)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Honorarios")
        }
    }
}

@Composable
private fun PenalDeadlinesTool(onConsultAi: (String, String) -> Unit) {
    val tipos = listOf("Ordinario (6 meses)", "Abreviado / Flagrancia")
    var tipo by rememberSaveable { mutableStateOf(tipos.first()) }
    var mesesText by rememberSaveable { mutableStateOf("5") }
    var penaMaxText by rememberSaveable { mutableStateOf("5") }
    var conPrision by rememberSaveable { mutableStateOf(false) }

    val eval = remember(tipo, mesesText, penaMaxText, conPrision) {
        ParaguayanLegalTools.evaluatePenalDeadlines(
            tipoProcedimiento = tipo,
            mesesTranscurridos = mesesText.toIntOrNull() ?: 0,
            conPrisionPreventiva = conPrision,
            penaMaximaAnios = penaMaxText.toIntOrNull() ?: 5
        )
    }

    ChipSelectorRow(options = tipos, selected = tipo, onSelect = { tipo = it })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = mesesText,
            onValueChange = { mesesText = it.filter { c -> c.isDigit() } },
            label = { Text("Meses desde imputación") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = penaMaxText,
            onValueChange = { penaMaxText = it.filter { c -> c.isDigit() } },
            label = { Text("Pena máx. (años)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Con prisión preventiva vigente", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = conPrision, onCheckedChange = { conPrision = it })
    }

    ResultHighlightBox(
        title = eval.etapaResumen,
        lines = listOf(eval.riesgoVencimiento) + eval.accionesRecomendadas + listOf(eval.fundamento)
    )

    GoldPrimaryButton(
        text = "Estrategia Penal con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Evalúa estrategia procesal penal y eventual pedido de revisión cautelar o extinción conforme al CPP Paraguay.",
                "${eval.etapaResumen}. Prisión preventiva: ${if (conPrision) "Sí" else "No"}. Diagnóstico: ${eval.riesgoVencimiento}"
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LaboralMtessTool(
    onConsultAi: (String, String) -> Unit,
    onOpenCalculatorMode: (Int) -> Unit
) {
    val checklistItems = remember {
        listOf(
            "Inscripción Patronal MTESS vigente",
            "Comunicación de entrada/salida IPS en plazo",
            "Planilla anual y libros laborales rubricados",
            "Contratos escritos y recibos firmados (Art. 48/232 CT)",
            "Control de horas extras (+50% diurnas / +100% nocturnas)"
        )
    }
    var checked by rememberSaveable { mutableStateOf(setOf(checklistItems[0], checklistItems[1])) }
    val cumplimiento = (checked.size * 100) / checklistItems.size

    Text(
        text = "Cumplimiento MTESS actual: $cumplimiento% (${checked.size}/${checklistItems.size} controles)",
        style = MaterialTheme.typography.labelLarge,
        color = GoldDeep
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        checklistItems.forEach { item ->
            val isDone = item in checked
            Surface(
                onClick = { checked = if (isDone) checked - item else checked + item },
                shape = RoundedCornerShape(10.dp),
                color = if (isDone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isDone) GoldDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(item, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GoldPrimaryButton(
            text = "Calc. Ley 213/93",
            icon = Icons.Default.Calculate,
            compact = true,
            onClick = { onOpenCalculatorMode(1) },
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = {
                val faltantes = checklistItems.filterNot { it in checked }
                onConsultAi(
                    "Evalúa contingencias y multas administrativas ante una inspección del MTESS (Decreto N° 1989/24).",
                    "Puntos pendientes en auditoría ($cumplimiento% cumplido): ${faltantes.joinToString("; ").ifEmpty { "Ninguno" }}."
                )
            },
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Auditar con IA")
        }
    }
}

@Composable
private fun ConstitucionalTool(onConsultAi: (String, String) -> Unit) {
    val garantias = listOf("Amparo Constitucional", "Acción de Inconstitucionalidad", "Hábeas Data", "Hábeas Corpus")
    var garantia by rememberSaveable { mutableStateOf(garantias.first()) }
    var diasText by rememberSaveable { mutableStateOf("4") }

    val check = remember(garantia, diasText) {
        ParaguayanLegalTools.evaluateConstitutionalRemedy(
            garantia = garantia,
            diasHabilesDesdeActo = diasText.toIntOrNull() ?: 0
        )
    }

    ChipSelectorRow(options = garantias, selected = garantia, onSelect = { garantia = it })
    OutlinedTextField(
        value = diasText,
        onValueChange = { diasText = it.filter { c -> c.isDigit() } },
        label = { Text("Días hábiles desde acto / notificación") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    ResultHighlightBox(
        title = check.esOportuno,
        lines = listOf("Plazo: ${check.plazoLegal}", "Órgano: ${check.viaCompetente}") +
            check.requisitosClave + listOf(check.fundamento)
    )

    GoldPrimaryButton(
        text = "Analizar Admisibilidad con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Evalúa admisibilidad formal y procedencia de $garantia en Paraguay.",
                "Días hábiles transcurridos: $diasText. Resultado preliminar: ${check.esOportuno}."
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AdministrativoTool(onConsultAi: (String, String) -> Unit) {
    val recursos = listOf(
        "Recurso de Reconsideración",
        "Recurso Jerárquico",
        "Demanda Contencioso-Administrativa",
        "Protesta DNCP Ley 7021/22"
    )
    var recurso by rememberSaveable { mutableStateOf(recursos.first()) }
    var diasText by rememberSaveable { mutableStateOf("4") }

    val result = remember(recurso, diasText) {
        ParaguayanLegalTools.calculateAdminDeadline(recurso, diasText.toIntOrNull() ?: 0)
    }

    ChipSelectorRow(options = recursos, selected = recurso, onSelect = { recurso = it })
    OutlinedTextField(
        value = diasText,
        onValueChange = { diasText = it.filter { c -> c.isDigit() } },
        label = { Text("Días hábiles desde notificación") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    ResultHighlightBox(
        title = result.estadoPlazo,
        lines = listOf(
            "Instancia / vía siguiente: ${result.viaSiguiente}",
            result.fundamento
        )
    )

    GoldPrimaryButton(
        text = "Redactar Recurso con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Elabora esquema fundado de $recurso conforme al derecho administrativo paraguayo.",
                "Situación de plazo: ${result.estadoPlazo}. Vía: ${result.viaSiguiente}."
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ComercialEjecutivoTool(onConsultAi: (String, String) -> Unit) {
    val vistas = listOf("Juicio Ejecutivo (CPC)", "Comparador EAS vs SRL vs SA")
    var vista by rememberSaveable { mutableStateOf(vistas.first()) }
    var titulo by rememberSaveable { mutableStateOf("Pagaré a la orden") }
    var sociedad by rememberSaveable { mutableStateOf("EAS (Ley 6480/20)") }

    ChipSelectorRow(options = vistas, selected = vista, onSelect = { vista = it })

    if (vista == vistas.first()) {
        val titulos = listOf("Pagaré a la orden", "Cheque rechazado", "Documento privado sin firma cert.", "Saldo en cta. cte. bancaria")
        ChipSelectorRow(options = titulos, selected = titulo, onSelect = { titulo = it })
        val guia = when (titulo) {
            "Pagaré a la orden" -> "Trae aparejada ejecución directa (Art. 448 inc. 4 CPC) si contiene lugar, fecha, vencimiento y firma legible."
            "Cheque rechazado" -> "Título ejecutivo hábil (Art. 448 CPC y Ley 805/96) con constancia bancaria de rechazo; verificar prescripción de 1 año."
            "Documento privado sin firma cert." -> "Requiere preparación previa de acción ejecutiva (Art. 443 CPC) para reconocimiento de firma."
            else -> "Exige certificación por contador/autorización conforme Art. 448 inc. 5 CPC."
        }
        ResultHighlightBox(
            title = "Análisis del título: $titulo",
            lines = listOf(
                guia,
                "Excepciones admisibles (Art. 462 CPC): incompetencia, falta de personería, litispendencia, falsedad/inhabilidad, prescripción, pago, quita/espera y cosa juzgada."
            )
        )
        GoldPrimaryButton(
            text = "Consultar Estrategia Ejecutiva",
            icon = Icons.Default.AutoAwesome,
            onClick = {
                onConsultAi(
                    "Analiza viabilidad ejecutiva, preparación o excepciones oponibles respecto a un $titulo en Paraguay.",
                    guia
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        val sociedades = listOf("EAS (Ley 6480/20)", "SRL (Código Civil)", "SA (Código Civil)")
        ChipSelectorRow(options = sociedades, selected = sociedad, onSelect = { sociedad = it })
        val detalle = when (sociedad) {
            "EAS (Ley 6480/20)" -> listOf(
                "Puede ser unipersonal (1 o más accionistas) con responsabilidad limitada al capital.",
                "Constitución digital 100% vía SUACE sin escritura pública obligatoria ni publicación en diarios.",
                "Capital flexible en acciones; ideal para pymes, startups y holdings ágiles."
            )
            "SRL (Código Civil)" -> listOf(
                "Requiere entre 2 y 25 socios con cuotas sociales indivisibles.",
                "Constitución por escritura pública e inscripción en Registros Públicos y Abogacía del Tesoro.",
                "Capital integrado en dinero al menos 50% al constituirse."
            )
            else -> listOf(
                "Requiere mínimo 2 accionistas; acciones nominativas (Ley 5895/17 y Ley 6446/19).",
                "Estructura orgánica formal: Directorio, Asamblea y Síndico obligatorio.",
                "Mayor aptitud para inversiones de gran escala o emisión de títulos."
            )
        }
        ResultHighlightBox(title = sociedad, lines = detalle)
        GoldPrimaryButton(
            text = "Comparar Régimen Societario con IA",
            icon = Icons.Default.AutoAwesome,
            onClick = {
                onConsultAi(
                    "Analiza requisitos constitutivos, tributación (IRE/IDU) y gobierno corporativo de una $sociedad en Paraguay.",
                    detalle.joinToString(" ")
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NinezAlimentariaTool(onConsultAi: (String, String) -> Unit) {
    var ingresosText by rememberSaveable { mutableStateOf("5500000") }
    var hijosText by rememberSaveable { mutableStateOf("2") }
    var incluyeEscolares by rememberSaveable { mutableStateOf(true) }

    val est = remember(ingresosText, hijosText, incluyeEscolares) {
        ParaguayanLegalTools.calculateAlimentariaJornales(
            ingresosMensualesGs = ingresosText.toLongOrNull() ?: 0L,
            cantidadHijos = hijosText.toIntOrNull() ?: 1,
            incluyeGastosEscolaresSalud = incluyeEscolares
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = ingresosText,
            onValueChange = { ingresosText = it.filter { c -> c.isDigit() } },
            label = { Text("Ingreso mensual (Gs.)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1.4f)
        )
        OutlinedTextField(
            value = hijosText,
            onValueChange = { hijosText = it.filter { c -> c.isDigit() } },
            label = { Text("Hijos") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.6f)
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Incluir escolaridad / salud adicional", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = incluyeEscolares, onCheckedChange = { incluyeEscolares = it })
    }

    ResultHighlightBox(
        title = "Referencia orientativa: ${est.jornalesSugeridos} jornales (${ExportHelper.formatGs(est.montoEstimadoGs)})",
        lines = listOf(
            "Rango habitual judicial: ${ExportHelper.formatGs(est.rangoMinGs)} a ${ExportHelper.formatGs(est.rangoMaxGs)}",
            est.fundamento
        )
    )

    GoldPrimaryButton(
        text = "Consultar Demanda Alimentaria con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Estructura petición de asistencia alimentaria y alimentos provisorios ante el Juzgado de la Niñez en Paraguay.",
                "Ingresos referenciales: ${ExportHelper.formatGs(ingresosText.toLongOrNull() ?: 0L)}, Hijos: $hijosText, Estimación: ${est.jornalesSugeridos} jornales (${ExportHelper.formatGs(est.montoEstimadoGs)})."
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TributarioDnitTool(onConsultAi: (String, String) -> Unit) {
    val regimenes = listOf(
        "IVA 10% (Incluido)",
        "IVA 5% (Incluido)",
        "IRE Simple (30% Renta Neta Presunta · 10%)",
        "IRP Servicios Personales"
    )
    var regimen by rememberSaveable { mutableStateOf(regimenes.first()) }
    var montoText by rememberSaveable { mutableStateOf("33000000") }

    val res = remember(montoText, regimen) {
        ParaguayanLegalTools.calculateTributarioParaguay(montoText.toLongOrNull() ?: 0L, regimen)
    }

    ChipSelectorRow(options = regimenes, selected = regimen, onSelect = { regimen = it })
    OutlinedTextField(
        value = montoText,
        onValueChange = { montoText = it.filter { c -> c.isDigit() } },
        label = { Text("Monto de operación o renta bruta (Gs.)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    ResultHighlightBox(
        title = "Impuesto estimado: ${ExportHelper.formatGs(res.impuestoCalculadoGs)}",
        lines = listOf(
            "Base imponible / neta: ${ExportHelper.formatGs(res.baseImponibleGs)}",
            res.plazoSumarioDnit,
            res.fundamento
        )
    )

    GoldPrimaryButton(
        text = "Consultar Defensa DNIT con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Analiza tratamiento impositivo y defensa administrativa ante la DNIT respecto a $regimen.",
                "Monto analizado: ${ExportHelper.formatGs(montoText.toLongOrNull() ?: 0L)}. Impuesto: ${ExportHelper.formatGs(res.impuestoCalculadoGs)}. ${res.fundamento}"
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ProcesalCpcTool(
    onConsultAi: (String, String) -> Unit,
    onGoToVigilancia: () -> Unit
) {
    val actos = listOf(
        "Contestación Demanda Ordinaria",
        "Oposición Excepciones Juicio Ejecutivo",
        "Apelación de Sentencia Definitiva",
        "Apelación de Auto Interlocutorio",
        "Traslado Excepciones / Agravios"
    )
    var acto by rememberSaveable { mutableStateOf(actos.first()) }
    var diasText by rememberSaveable { mutableStateOf("4") }

    val res = remember(acto, diasText) {
        ParaguayanLegalTools.calculateCpcDeadline(acto, diasText.toIntOrNull() ?: 0)
    }

    ChipSelectorRow(options = actos, selected = acto, onSelect = { acto = it })
    OutlinedTextField(
        value = diasText,
        onValueChange = { diasText = it.filter { c -> c.isDigit() } },
        label = { Text("Días hábiles desde cédula / notificación") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    ResultHighlightBox(
        title = res.estadoPlazo,
        lines = listOf("Efecto procesal: ${res.efectoProcesal}", res.fundamento)
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GoldPrimaryButton(
            text = "Consultar Escrito IA",
            icon = Icons.Default.AutoAwesome,
            compact = true,
            onClick = {
                onConsultAi(
                    "Elabora estrategia y recaudos para $acto bajo el Código Procesal Civil de Paraguay.",
                    "Estado del plazo: ${res.estadoPlazo}. Efecto: ${res.efectoProcesal}"
                )
            },
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = onGoToVigilancia, shape = RoundedCornerShape(11.dp)) {
            Icon(Icons.Default.FolderShared, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Vigilancia")
        }
    }
}

@Composable
private fun FamiliaSucesionesTool(onConsultAi: (String, String) -> Unit) {
    var caudalText by rememberSaveable { mutableStateOf("600000000") }
    var hijosText by rememberSaveable { mutableStateOf("2") }
    var conConyuge by rememberSaveable { mutableStateOf(true) }
    var conAscendientes by rememberSaveable { mutableStateOf(false) }

    val res = remember(caudalText, hijosText, conConyuge, conAscendientes) {
        ParaguayanLegalTools.calculateSuccessionShares(
            caudalNetoGs = caudalText.toLongOrNull() ?: 0L,
            cantidadHijos = hijosText.toIntOrNull() ?: 0,
            conConyugeSupestite = conConyuge,
            conAscendientes = conAscendientes
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = caudalText,
            onValueChange = { caudalText = it.filter { c -> c.isDigit() } },
            label = { Text("Caudal neto bienes propios (Gs.)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1.4f)
        )
        OutlinedTextField(
            value = hijosText,
            onValueChange = { hijosText = it.filter { c -> c.isDigit() } },
            label = { Text("Hijos") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.6f)
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Con cónyuge supérstite", style = MaterialTheme.typography.bodySmall)
        Switch(checked = conConyuge, onCheckedChange = { conConyuge = it })
        Text("Ascendientes", style = MaterialTheme.typography.bodySmall)
        Switch(checked = conAscendientes, onCheckedChange = { conAscendientes = it })
    }

    ResultHighlightBox(
        title = "Legítima forzosa: ${ExportHelper.formatGs(res.legitimaGlobalGs)}",
        lines = buildList {
            add("Porción disponible testamentaria: ${ExportHelper.formatGs(res.porcionDisponibleGs)}")
            if (res.cuotaPorHijoGs > 0) add("Cuota por hijo: ${ExportHelper.formatGs(res.cuotaPorHijoGs)}")
            if (res.cuotaConyugeGs > 0) add("Cuota cónyuge (bienes propios): ${ExportHelper.formatGs(res.cuotaConyugeGs)}")
            if (res.cuotaAscendientesGs > 0) add("Cuota ascendientes: ${ExportHelper.formatGs(res.cuotaAscendientesGs)}")
            add(res.detalleDistribucion)
            add(res.fundamento)
        }
    )

    GoldPrimaryButton(
        text = "Consultar Sucesión con IA",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Detalla el trámite sucesorio y la partición hereditaria según el Código Civil Paraguayo.",
                "Caudal: ${ExportHelper.formatGs(caudalText.toLongOrNull() ?: 0L)}, Hijos: $hijosText, Cónyuge: $conConyuge. ${res.detalleDistribucion}"
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AmbientalAgrarioTool(onConsultAi: (String, String) -> Unit) {
    val tramites = listOf("Usucapión Inmueble (10/20 años)", "Evaluación Impacto Ambiental (MADES)", "Inmueble INDERT / Agrario")
    var tramite by rememberSaveable { mutableStateOf(tramites.first()) }
    var aniosText by rememberSaveable { mutableStateOf("21") }
    var hectareasText by rememberSaveable { mutableStateOf("45") }

    ChipSelectorRow(options = tramites, selected = tramite, onSelect = { tramite = it })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = aniosText,
            onValueChange = { aniosText = it.filter { c -> c.isDigit() } },
            label = { Text("Años de posesión") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = hectareasText,
            onValueChange = { hectareasText = it.filter { c -> c.isDigit() } },
            label = { Text("Superficie (Has.)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    val anios = aniosText.toIntOrNull() ?: 0
    val has = hectareasText.toIntOrNull() ?: 0
    val analisis = when (tramite) {
        tramites[0] -> listOf(
            if (anios >= 20) "Cumple plazo de 20 años de posesión pública, pacífica e ininterrumpida (Art. 1989 CC)."
            else if (anios >= 10) "Alcanza 10 años: solo viable con justo título y buena fe (Art. 1990 CC); caso contrario esperar 20 años."
            else "Posesión inferior a 10 años: no habilita usucapión aún; evaluar acciones posesorias.",
            "En inmuebles rurales verificar mensura judicial, no pertenencia a patrimonio fiscal/INDERT y reserva forestal."
        )
        tramites[1] -> listOf(
            if (has >= 20) "Superficie de $has Has.: verificar exigibilidad de Declaración de Impacto Ambiental (Ley 294/93 y Decreto 453/13) y reserva legal de bosque (Ley 422/73)."
            else "Evaluar si la actividad agrícola/industrial/loteamiento encuadra en el Art. 7 de la Ley N° 294/93.",
            "La falta de DIA vigente expone a sumario MADES y eventual tipificación bajo Ley N° 716/96."
        )
        else -> listOf(
            "Inmuebles adjudicados por el INDERT están sujetos al Estatuto Agrario (Ley N° 1863/02): restricciones de venta por 10 años y prohibición de fraccionamiento en minifundio.",
            "Verificar cancelación de título definitivo e inscripción en Dirección General de los Registros Públicos."
        )
    }

    ResultHighlightBox(title = tramite, lines = analisis)
    GoldPrimaryButton(
        text = "Consultar Fuero Agrario/Ambiental",
        icon = Icons.Default.AutoAwesome,
        onClick = {
            onConsultAi(
                "Analiza viabilidad y requisitos administrativos/judiciales respecto a $tramite en Paraguay.",
                "Años de posesión: $anios, Superficie: $has Has. ${analisis.joinToString(" ")}"
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PrivacidadPiiTool(onConsultAi: (String, String) -> Unit) {
    var rawInput by rememberSaveable { mutableStateOf("") }
    var anonymized by rememberSaveable { mutableStateOf("") }

    OutlinedTextField(
        value = rawInput,
        onValueChange = { rawInput = it },
        label = { Text("Pega texto con C.I., RUC, teléfono o correo") },
        minLines = 3,
        maxLines = 4,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("privacy_raw_input")
    )
    GoldPrimaryButton(
        text = "Anonimizar localmente (Ley 7593/2025)",
        icon = Icons.Default.Shield,
        enabled = rawInput.isNotBlank(),
        onClick = { anonymized = ParaguayanLegalTools.anonymizeParaguayanPii(rawInput) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("privacy_anonymize_button")
    )
    if (anonymized.isNotEmpty()) {
        ResultHighlightBox(
            title = "Texto anonimizado listo para consulta segura",
            lines = listOf(anonymized)
        )
        OutlinedButton(
            onClick = {
                onConsultAi(
                    "Analiza jurídicamente el siguiente texto previamente anonimizado conforme a la Ley N° 7593/2025:",
                    anonymized
                )
            },
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Consultar texto anonimizado con IA")
        }
    }
}

@Composable
private fun ChipSelectorRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(item) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldPrimary,
                    selectedLabelColor = Color(0xFF1A1408)
                )
            )
        }
    }
}

@Composable
private fun ResultHighlightBox(
    title: String,
    lines: List<String>
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Navy900,
        border = BorderStroke(1.dp, LineNavyGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Gavel, contentDescription = null, tint = GoldLight, modifier = Modifier.size(15.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
            }
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFF3EBDA)
                )
            }
        }
    }
}
