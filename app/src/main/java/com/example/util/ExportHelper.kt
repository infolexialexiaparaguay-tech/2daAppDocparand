package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.LegalAlert
import com.example.data.model.LegalCase
import com.example.data.model.SavedCalculation
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportHelper {

    private val gsFormat: NumberFormat = NumberFormat.getIntegerInstance(Locale("es", "PY"))
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PY"))

    fun formatGs(amount: Long): String = "Gs. ${gsFormat.format(amount)}"

    fun exportReportPdf(
        context: Context,
        userName: String,
        cases: List<LegalCase>,
        calculations: List<SavedCalculation>,
        alerts: List<LegalAlert>
    ): Result<Intent> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "lex_ia_paraguay_reporte_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 61, 92)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(15, 118, 110)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(90, 106, 122)
            textSize = 9.5f
        }

        var y = 48f
        fun ensureSpace(needed: Float) {
            if (y + needed > 790f) {
                pdf.finishPage(page)
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        canvas.drawText("LEX IA PARAGUAY — Informe Jurídico Integral", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(
            "Profesional: $userName · Generado: ${dateFormat.format(Date())} · www.lexiapy.com",
            40f,
            y,
            mutedPaint
        )
        y += 24f

        canvas.drawText("1. Expedientes Judiciales (${cases.size})", 40f, y, sectionPaint)
        y += 18f
        if (cases.isEmpty()) {
            canvas.drawText("Sin expedientes registrados.", 48f, y, bodyPaint)
            y += 16f
        } else {
            cases.forEach { item ->
                ensureSpace(34f)
                canvas.drawText(
                    "• [${item.numeroExpediente}] ${item.caratula.take(58)}",
                    48f,
                    y,
                    bodyPaint
                )
                y += 14f
                canvas.drawText(
                    "  ${item.categoryEnum().label} | ${item.statusEnum().label} | ${formatGs(item.montoGs)} | ${item.juzgado.take(36)}",
                    48f,
                    y,
                    mutedPaint
                )
                y += 18f
            }
        }

        y += 10f
        ensureSpace(36f)
        canvas.drawText("2. Cálculos Jurídicos Guardados (${calculations.size})", 40f, y, sectionPaint)
        y += 18f
        if (calculations.isEmpty()) {
            canvas.drawText("Sin cálculos guardados.", 48f, y, bodyPaint)
            y += 16f
        } else {
            calculations.forEach { calc ->
                ensureSpace(34f)
                canvas.drawText(
                    "• ${calc.titulo.take(60)} (${calc.typeEnum().label})",
                    48f,
                    y,
                    bodyPaint
                )
                y += 14f
                canvas.drawText(
                    "  Base: ${formatGs(calc.montoBase)} | Est.: ${formatGs(calc.resultadoMin)} - ${formatGs(calc.resultadoMax)} | ${calc.fundamentoLegal.take(45)}",
                    48f,
                    y,
                    mutedPaint
                )
                y += 18f
            }
        }

        y += 10f
        ensureSpace(36f)
        canvas.drawText("3. Alertas y Plazos (${alerts.size})", 40f, y, sectionPaint)
        y += 18f
        alerts.take(20).forEach { alert ->
            ensureSpace(30f)
            canvas.drawText("• ${alert.titulo.take(65)}", 48f, y, bodyPaint)
            y += 14f
            canvas.drawText("  Fuente: ${alert.fuenteNombre.take(24)} (${alert.fuenteUrl.take(52)})", 48f, y, mutedPaint)
            y += 16f
        }

        ensureSpace(34f)
        y += 12f
        canvas.drawText(
            "Titular: Abg. Cristhian Paranderi (RUC 4556546-5) · Documento orientativo sujeto a verificación",
            40f,
            y,
            mutedPaint
        )
        y += 12f
        canvas.drawText(
            "obligatoria por abogado matriculado en fuentes oficiales (BACN/CSJ). · www.lexiapy.com",
            40f,
            y,
            mutedPaint
        )

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Informe LEX IA PARAGUAY")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun exportReportCsv(
        context: Context,
        cases: List<LegalCase>,
        calculations: List<SavedCalculation>,
        alerts: List<LegalAlert>
    ): Result<Intent> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "lex_ia_paraguay_datos_${System.currentTimeMillis()}.csv")

        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""

        val sb = StringBuilder()
        sb.appendLine("SECCION,IDENTIFICADOR,TITULO_O_CARATULA,CATEGORIA_O_TIPO,ESTADO_O_FUENTE,MONTO_MIN_GS,MONTO_MAX_GS,DETALLE")
        cases.forEach { c ->
            sb.appendLine(
                listOf(
                    "EXPEDIENTE",
                    esc(c.numeroExpediente),
                    esc(c.caratula),
                    esc(c.categoryEnum().label),
                    esc(c.statusEnum().label),
                    c.montoGs.toString(),
                    c.montoGs.toString(),
                    esc("${c.juzgado} | Venc: ${c.proximoVencimiento ?: "N/D"}")
                ).joinToString(",")
            )
        }
        calculations.forEach { calc ->
            sb.appendLine(
                listOf(
                    "CALCULO",
                    esc(calc.id),
                    esc(calc.titulo),
                    esc(calc.typeEnum().label),
                    esc(calc.fundamentoLegal),
                    calc.resultadoMin.toString(),
                    calc.resultadoMax.toString(),
                    esc(calc.detalle)
                ).joinToString(",")
            )
        }
        alerts.forEach { a ->
            sb.appendLine(
                listOf(
                    "ALERTA",
                    esc(a.id),
                    esc(a.titulo),
                    esc(a.categoryEnum().label),
                    esc(a.fuenteNombre),
                    "0",
                    "0",
                    esc("${a.resumen} (${a.fuenteUrl})")
                ).joinToString(",")
            )
        }

        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Datos CSV LEX IA PARAGUAY")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
