package com.amozeshyar.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.amozeshyar.app.util.toFa
import java.io.File
import java.io.FileOutputStream

data class ClassReportRow(
    val name: String,
    val average: Double?,
    val rank: Int
)

data class ExamReportRow(
    val examTitle: String,
    val score: Double?,
    val classAverage: Double?,
    val rank: Int,
    val passed: Boolean,
    val rawScore: Double? = null,
    val max: Double = 20.0
)

data class ClassReportData(
    val className: String,
    val classCode: String,
    val schoolName: String,
    val teacherName: String,
    val scopeTitle: String,
    val classAverage: Double?,
    val rows: List<ClassReportRow>,
    val singleStudentName: String = "",
    val singleStudentAverage: Double? = null,
    val singleStudentRank: Int = 0,
    val examRows: List<ExamReportRow> = emptyList()
)

object ClassReportImage {
    private const val W = 1600

    fun classFileName(className: String, scope: String): String {
        val safe = (className + "-" + scope).replace(Regex("[\\\\/:*?\"<>|\\s]+"), "-").trim('-')
        return "amoozeshyar-class-${safe.ifBlank { "report" }}.png"
    }

    fun studentFileName(className: String, studentName: String): String {
        val safe = (className + "-" + studentName).replace(Regex("[\\\\/:*?\"<>|\\s]+"), "-").trim('-')
        return "amoozeshyar-student-${safe.ifBlank { "report" }}.png"
    }

    fun renderClass(data: ClassReportData): Bitmap {
        val rowCount = data.rows.size.coerceAtLeast(1)
        val chartBlock = 280 + 210
        val tableBlock = 70 + rowCount * 56
        val bodyH = maxOf(chartBlock, tableBlock) + 40
        val height = 210 + 70 + bodyH + 110
        val bitmap = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(246, 248, 252))

        drawHeader(
            canvas,
            height = 200f,
            title = data.className.ifBlank { "گزارش کلاس" },
            subtitle = listOf(
                data.schoolName.ifBlank { "آموزشگاه" },
                "استاد: ${data.teacherName.ifBlank { "—" }}",
                "محدوده: ${data.scopeTitle}",
                "میانگین کلاس: ${data.classAverage?.let { toFa(format1(it)) } ?: "—"}"
            ).joinToString("  •  ")
        )

        val top = 240f
        val left = 60f
        val chartW = 730f
        val tableX = 830f
        val tableW = W - tableX - 60f
        val titlePaint = paint(30f, Color.rgb(30, 41, 59), true)
        drawText(canvas, "نمودار نمرات", left, top, chartW, titlePaint, Layout.Alignment.ALIGN_CENTER)
        drawText(canvas, "جدول رتبه‌بندی", tableX, top, tableW, titlePaint, Layout.Alignment.ALIGN_CENTER)

        drawBarChart(
            canvas,
            left = left,
            top = top + 54f,
            width = chartW,
            height = 250f,
            names = data.rows.map { it.name },
            values = data.rows.map { it.average ?: 0.0 },
            classAverage = data.classAverage
        )

        drawClassTable(
            canvas,
            x = tableX,
            y = top + 54f,
            width = tableW,
            rows = data.rows,
            classAverage = data.classAverage
        )

        drawFooter(canvas, height.toFloat() - 72f, "آموزشیار • گزارش تصویری کلاس")
        return bitmap
    }

    fun renderStudent(data: ClassReportData): Bitmap {
        val rowCount = data.examRows.size.coerceAtLeast(1)
        val chartBlock = 280 + 230
        val tableBlock = 70 + rowCount * 60
        val bodyH = maxOf(chartBlock, tableBlock) + 40
        val height = 230 + 80 + bodyH + 110
        val bitmap = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(246, 248, 252))

        drawHeader(
            canvas,
            height = 220f,
            title = data.singleStudentName.ifBlank { "کارنامه فراگیر" },
            subtitle = listOf(
                "معدل: ${data.singleStudentAverage?.let { toFa(format1(it)) } ?: "—"}",
                "رتبه در کلاس: ${if (data.singleStudentRank > 0) toFa(data.singleStudentRank) else "—"}",
                data.className.ifBlank { "کلاس" },
                data.schoolName.ifBlank { "آموزشگاه" },
                "استاد: ${data.teacherName.ifBlank { "—" }}"
            ).joinToString("  •  ")
        )

        val top = 260f
        val left = 60f
        val chartW = 730f
        val tableX = 830f
        val tableW = W - tableX - 60f
        val titlePaint = paint(30f, Color.rgb(30, 41, 59), true)
        drawText(canvas, "نمودار آزمون‌ها", left, top, chartW, titlePaint, Layout.Alignment.ALIGN_CENTER)
        drawText(canvas, "جدول کارنامه", tableX, top, tableW, titlePaint, Layout.Alignment.ALIGN_CENTER)

        drawBarChart(
            canvas,
            left = left,
            top = top + 54f,
            width = chartW,
            height = 250f,
            names = data.examRows.map { it.examTitle },
            values = data.examRows.map { it.score ?: 0.0 },
            classAverage = null,
            averages = data.examRows.map { it.classAverage },
            orangePoints = true
        )

        drawStudentTable(
            canvas,
            x = tableX,
            y = top + 54f,
            width = tableW,
            rows = data.examRows
        )

        drawFooter(canvas, height.toFloat() - 72f, "آموزشیار • کارنامه تصویری فراگیر")
        return bitmap
    }

    private fun drawHeader(canvas: Canvas, height: Float, title: String, subtitle: String) {
        val rect = RectF(0f, 0f, W.toFloat(), height)
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, W.toFloat(), height,
                intArrayOf(Color.rgb(79, 70, 229), Color.rgb(109, 40, 217), Color.rgb(8, 145, 178)),
                null,
                Shader.TileMode.CLAMP
            )
        })
        drawText(canvas, title, 70f, 36f, W - 140f, paint(48f, Color.WHITE, true), Layout.Alignment.ALIGN_CENTER)
        drawText(canvas, subtitle, 70f, 108f, W - 140f, paint(23f, Color.argb(235, 255, 255, 255), false), Layout.Alignment.ALIGN_CENTER)
    }

    private fun drawBarChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        names: List<String>,
        values: List<Double>,
        classAverage: Double?,
        averages: List<Double?> = emptyList(),
        orangePoints: Boolean = false
    ) {
        val n = values.size
        val bg = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(bg, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        if (n == 0) {
            drawText(canvas, "داده‌ای برای نمودار وجود ندارد", left, top + 90f, width, paint(24f, Color.rgb(100, 116, 139), false), Layout.Alignment.ALIGN_CENTER)
            return
        }
        val padX = 30f
        val baseY = top + height - 18f
        val maxBarH = height - 70f
        val gap = (width - padX * 2f) / n
        val barW = (gap * 0.58f).coerceAtMost(72f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(37, 99, 235) }
        val avg = classAverage ?: averages.filterNotNull().takeIf { it.isNotEmpty() }?.average()
        val namePaint = paint(17f, Color.rgb(51, 65, 85), false).apply {
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = paint(17f, Color.rgb(30, 41, 59), true).apply {
            textAlign = Paint.Align.CENTER
        }
        val labelY = top + height + 12f
        values.forEachIndexed { index, value ->
            val cx = left + padX + gap * index + gap / 2f
            val ratio = (value / 20.0).coerceIn(0.0, 1.0).toFloat()
            val barH = (maxBarH * ratio).coerceAtLeast(4f)
            val rect = RectF(cx - barW / 2f, baseY - barH, cx + barW / 2f, baseY)
            canvas.drawRoundRect(rect, 10f, 10f, barPaint)
            canvas.drawText(toFa(format1(value)), cx, (baseY - barH - 8f).coerceAtLeast(top + 22f), valuePaint)
            val name = names.getOrElse(index) { "" }
            canvas.save()
            canvas.rotate(-42f, cx, labelY)
            canvas.drawText(name, cx, labelY, namePaint)
            canvas.restore()
        }
        if (avg != null) {
            val y = baseY - (maxBarH * (avg / 20.0).coerceIn(0.0, 1.0).toFloat())
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(249, 115, 22)
                strokeWidth = 4f
                style = Paint.Style.STROKE
            }
            canvas.drawLine(left + padX, y, left + width - padX, y, line)
            canvas.drawText("میانگین ${toFa(format1(avg))}", left + width - padX, (y - 10f).coerceAtLeast(top + 22f), valuePaint.apply {
                textAlign = Paint.Align.LEFT
                color = Color.rgb(194, 65, 12)
            })
        }
        if (orangePoints) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(249, 115, 22)
                strokeWidth = 4f
                style = Paint.Style.STROKE
            }
            val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) }
            averages.forEachIndexed { index, avgValue ->
                if (avgValue == null) return@forEachIndexed
                val cx = left + padX + gap * index + gap / 2f
                val y = baseY - (maxBarH * (avgValue / 20.0).coerceIn(0.0, 1.0).toFloat())
                canvas.drawCircle(cx, y, 6f, pointPaint)
                if (index > 0) {
                    val prev = averages[index - 1] ?: return@forEachIndexed
                    val px = left + padX + gap * (index - 1) + gap / 2f
                    val py = baseY - (maxBarH * (prev / 20.0).coerceIn(0.0, 1.0).toFloat())
                    canvas.drawLine(px, py, cx, y, linePaint)
                }
            }
        }
    }

    private fun drawClassTable(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        rows: List<ClassReportRow>,
        classAverage: Double?
    ) {
        val headerH = 54f
        val rowH = 56f
        canvas.drawRoundRect(RectF(x, y, x + width, y + headerH), 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 232, 240) })
        val hp = paint(20f, Color.rgb(30, 41, 59), true)
        val right = x + width
        drawCol(canvas, "رتبه", right - 40f, y + 16f, 80f, hp)
        drawCol(canvas, "نام فراگیر", right - 140f, y + 16f, 190f, hp)
        drawCol(canvas, "میانگین", right - 340f, y + 16f, 100f, hp)
        drawCol(canvas, "میانگین کلاس", right - 450f, y + 16f, 140f, hp)
        drawCol(canvas, "وضعیت", right - 600f, y + 16f, 90f, hp)
        val bp = paint(20f, Color.rgb(30, 41, 59), false)
        rows.forEachIndexed { index, row ->
            val ry = y + headerH + index * rowH
            canvas.drawRoundRect(
                RectF(x, ry, x + width, ry + rowH - 6f),
                10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (index % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252) }
            )
            drawCol(canvas, toFa(row.rank), right - 40f, ry + 15f, 80f, bp)
            drawCol(canvas, row.name, right - 140f, ry + 15f, 190f, bp)
            drawCol(canvas, row.average?.let { toFa(format1(it)) } ?: "—", right - 340f, ry + 15f, 100f, bp)
            drawCol(canvas, classAverage?.let { toFa(format1(it)) } ?: "—", right - 450f, ry + 15f, 140f, bp)
            drawCol(canvas, if ((row.average ?: 0.0) >= 10.0) "✓" else "✗", right - 600f, ry + 15f, 90f, bp.apply {
                color = if ((row.average ?: 0.0) >= 10.0) Color.rgb(21, 128, 61) else Color.rgb(185, 28, 28)
            })
        }
    }

    private fun drawStudentTable(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        rows: List<ExamReportRow>
    ) {
        val headerH = 54f
        val rowH = 60f
        canvas.drawRoundRect(RectF(x, y, x + width, y + headerH), 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 232, 240) })
        val hp = paint(19f, Color.rgb(30, 41, 59), true)
        val right = x + width
        drawCol(canvas, "رتبه", right - 40f, y + 16f, 80f, hp)
        drawCol(canvas, "نام آزمون", right - 130f, y + 16f, 200f, hp)
        drawCol(canvas, "نمره", right - 340f, y + 16f, 100f, hp)
        drawCol(canvas, "میانگین کلاس", right - 450f, y + 16f, 140f, hp)
        drawCol(canvas, "وضعیت", right - 600f, y + 16f, 90f, hp)
        val bp = paint(19f, Color.rgb(30, 41, 59), false)
        rows.forEachIndexed { index, row ->
            val ry = y + headerH + index * rowH
            canvas.drawRoundRect(
                RectF(x, ry, x + width, ry + rowH - 6f),
                10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (index % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252) }
            )
            drawCol(canvas, if (row.rank > 0) toFa(row.rank) else "—", right - 40f, ry + 17f, 80f, bp)
            drawCol(canvas, row.examTitle, right - 130f, ry + 17f, 200f, bp)
            val scoreText = when {
                row.score == null -> "—"
                kotlin.math.abs(row.max - 20.0) < 0.001 -> toFa(format1(row.rawScore ?: row.score))
                else -> "${toFa(format1(row.rawScore ?: 0.0))} از ${toFa(format1(row.max))} = ${toFa(format1(row.score))}"
            }
            drawCol(canvas, scoreText, right - 340f, ry + 17f, 100f, bp)
            drawCol(canvas, row.classAverage?.let { toFa(format1(it)) } ?: "—", right - 450f, ry + 17f, 140f, bp)
            drawCol(canvas, if (row.passed) "✓" else "✗", right - 600f, ry + 17f, 90f, bp.apply {
                color = if (row.passed) Color.rgb(21, 128, 61) else Color.rgb(185, 28, 28)
            })
        }
    }

    private fun drawCol(canvas: Canvas, value: String, right: Float, y: Float, width: Float, paint: TextPaint) {
        drawText(canvas, value, right - width, y, width, paint, Layout.Alignment.ALIGN_CENTER)
    }

    private fun drawFooter(canvas: Canvas, y: Float, label: String) {
        val rect = RectF(70f, y, W - 70f, y + 72f)
        canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(238, 242, 255) })
        drawText(canvas, label, 90f, y + 16f, W - 180f, paint(22f, Color.rgb(67, 56, 202), true), Layout.Alignment.ALIGN_CENTER)
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری گزارش"))
    }

    private fun drawText(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint,
        alignment: Layout.Alignment
    ) {
        if (width <= 0f) return
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setMaxLines(3)
            .setEllipsize(null)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun paint(size: Float, color: Int, bold: Boolean): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun format1(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)
    }
}
