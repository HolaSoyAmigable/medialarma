package com.medialarma.app.data.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.medialarma.app.R
import com.medialarma.app.common.toLabel
import com.medialarma.app.domain.model.DoctorReport
import com.medialarma.app.domain.model.IntakeStatus
import com.medialarma.app.domain.model.ReportExporter
import com.medialarma.app.domain.model.ReportMedication
import com.medialarma.app.domain.schedule.DaysOfWeekCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reporte para el médico en PDF (tamaño carta), hecho con PdfDocument de Android: no necesita librerías ni
 * conexión. Se guarda en la caché de la app y se comparte con FileProvider (WhatsApp, correo, Drive...).
 */
class PdfReportExporter(private val context: Context) : ReportExporter {

    override suspend fun export(report: DoctorReport): String = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, REPORTS_DIR).apply { mkdirs() }
        // Solo se conserva el último reporte: es un dato de salud y no debe acumularse.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "reporte_medialarma_${report.to.format(FILE_DATE)}.pdf")

        val document = PdfDocument()
        try {
            PdfWriter(document).apply { write(report) }.finish()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
    }

    /** Escribe de arriba hacia abajo y abre una página nueva cuando la actual se llena. */
    private inner class PdfWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var y = 0f

        private val title = textPaint(20f, bold = true, color = PRIMARY)
        private val heading = textPaint(14f, bold = true, color = PRIMARY)
        private val bold = textPaint(11f, bold = true)
        private val body = textPaint(11f)
        private val muted = textPaint(10f, color = MUTED)
        private val line = Paint().apply { color = LINE; strokeWidth = 1f }

        private val canvas: Canvas get() = page?.canvas ?: newPage().canvas

        fun write(report: DoctorReport) {
            text(context.getString(R.string.report_title), title, after = 4f)
            report.patientName?.let { text(context.getString(R.string.report_patient, it), bold) }
            text(
                context.getString(R.string.report_period, report.from.format(DATE), report.to.format(DATE)),
                body
            )
            text(
                context.getString(
                    R.string.report_generated,
                    report.generatedAt.atZone(report.zone).format(DATE_TIME)
                ),
                muted,
                after = 14f
            )

            writeAdherence(report)
            writeMedications(report)
            writeNotTaken(report)

            space(10f)
            text(context.getString(R.string.report_disclaimer), muted)
        }

        private fun writeAdherence(report: DoctorReport) {
            section(context.getString(R.string.report_section_adherence))
            val a = report.adherence
            val percent = a.percent?.let { context.getString(R.string.stats_percent_int, it.roundToInt()) }
                ?: context.getString(R.string.value_none)
            text(context.getString(R.string.report_adherence_total, percent), bold)
            text(context.getString(R.string.report_adherence_counts, a.taken, a.skipped, a.missed), body, after = 6f)
            a.byMedication.forEach { m ->
                val p = m.percent?.let { context.getString(R.string.stats_percent_int, it.roundToInt()) }
                    ?: context.getString(R.string.value_none)
                val name = m.name ?: context.getString(R.string.medication_deleted)
                text(context.getString(R.string.report_adherence_row, name, p, m.taken, m.total), body)
            }
            space(12f)
        }

        private fun writeMedications(report: DoctorReport) {
            section(context.getString(R.string.report_section_medications))
            if (report.medications.isEmpty()) {
                text(context.getString(R.string.medications_empty), body)
            }
            report.medications.forEach { writeMedication(it) }
            space(6f)
        }

        private fun writeMedication(item: ReportMedication) {
            val m = item.medication
            text("${m.name} — ${m.dosage}", bold, after = 2f)
            val schedule = if (m.asNeeded) {
                val max = m.maxDailyDoses?.let { context.getString(R.string.report_as_needed_max, it) }.orEmpty()
                context.getString(R.string.report_as_needed, item.asNeededCount, max)
            } else if (item.schedules.isEmpty()) {
                context.getString(R.string.schedules_empty)
            } else {
                item.schedules.joinToString("; ") { s ->
                    "${s.time.format(TIME)} (${daysText(s.days)})"
                }
            }
            text(context.getString(R.string.report_schedule, schedule), body)
            if (m.instructions.isNotEmpty()) {
                text(context.getString(R.string.report_instructions, m.instructions.toLabel(context)), body)
            }
            m.stock?.let { text(context.getString(R.string.report_stock, it), body) }
            val dates = m.endDate?.let {
                context.getString(R.string.report_dates_range, formatStored(m.startDate), formatStored(it))
            } ?: context.getString(R.string.report_dates_open, formatStored(m.startDate))
            text(dates, body)
            if (!m.active) text(context.getString(R.string.medication_inactive), muted)
            m.notes?.takeIf { it.isNotBlank() }?.let { text(context.getString(R.string.report_notes, it), muted) }
            space(8f)
        }

        private fun writeNotTaken(report: DoctorReport) {
            section(context.getString(R.string.report_section_not_taken))
            if (report.notTaken.isEmpty()) {
                text(context.getString(R.string.report_not_taken_none), body)
                return
            }
            report.notTaken.take(MAX_NOT_TAKEN_ROWS).forEach { record ->
                val status = context.getString(
                    if (record.intake.status == IntakeStatus.MISSED) R.string.status_missed else R.string.status_skipped
                )
                val name = record.medicationName ?: context.getString(R.string.medication_deleted)
                val at = record.intake.scheduledAt.atZone(report.zone).format(DATE_TIME)
                text("$at · $name · $status", body)
            }
            if (report.notTaken.size > MAX_NOT_TAKEN_ROWS) {
                text(context.getString(R.string.report_not_taken_more, report.notTaken.size - MAX_NOT_TAKEN_ROWS), muted)
            }
        }

        // ------------------------------------------------------------ dibujo

        private fun section(label: String) {
            ensureSpace(40f)
            text(label, heading, after = 2f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, line)
            space(8f)
        }

        /** Texto con ajuste de línea al ancho de la página. */
        private fun text(value: String, paint: TextPaint, after: Float = 3f) {
            val width = (PAGE_WIDTH - 2 * MARGIN).toInt()
            val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .build()
            ensureSpace(layout.height.toFloat())
            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + after
        }

        private fun space(height: Float) {
            y += height
        }

        private fun ensureSpace(height: Float) {
            if (page == null || y + height > PAGE_HEIGHT - MARGIN - FOOTER) newPage()
        }

        private fun newPage(): PdfDocument.Page {
            page?.let { finishPage(it) }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), pageNumber).create()
            return document.startPage(info).also {
                page = it
                y = MARGIN
            }
        }

        private fun finishPage(current: PdfDocument.Page) {
            val footer = context.getString(R.string.report_page, pageNumber)
            current.canvas.drawText(footer, MARGIN, PAGE_HEIGHT - MARGIN / 2, muted)
            document.finishPage(current)
        }

        fun finish() {
            page?.let { finishPage(it) }
            page = null
        }

        private fun textPaint(size: Float, bold: Boolean = false, color: Int = TEXT) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun daysText(days: Set<DayOfWeek>): String {
        val names = context.resources.getStringArray(R.array.days_short)
        return when (days) {
            DaysOfWeekCodec.ALL_DAYS -> context.getString(R.string.days_every_day)
            DaysOfWeekCodec.WEEKDAYS -> context.getString(R.string.days_weekdays)
            else -> days.sortedBy { it.value }.joinToString(", ") { names[it.value - 1] }
        }
    }

    private fun formatStored(date: String): String =
        runCatching { LocalDate.parse(date.trim()).format(DATE) }.getOrDefault(date)

    private companion object {
        const val REPORTS_DIR = "reports"
        const val AUTHORITY_SUFFIX = ".files"

        // Carta (8.5 × 11 in) en puntos PostScript.
        const val PAGE_WIDTH = 612f
        const val PAGE_HEIGHT = 792f
        const val MARGIN = 48f
        const val FOOTER = 16f
        const val MAX_NOT_TAKEN_ROWS = 60

        // Colores de la guía de estilo.
        val PRIMARY = Color.rgb(0x00, 0x69, 0x6D)
        val TEXT = Color.rgb(0x16, 0x1D, 0x1D)
        val MUTED = Color.rgb(0x3B, 0x48, 0x48)
        val LINE = Color.rgb(0xE3, 0xEA, 0xEA)

        val LOCALE: Locale = Locale.forLanguageTag("es-MX")
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE)
        val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", LOCALE)
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", LOCALE)
        val FILE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", LOCALE)
    }
}
