package design.tyncherov.uxtrainer.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.*
import androidx.core.content.FileProvider
import java.io.File

/** Generates opaque full-bleed PNG share cards (no white corners!) and launches Android Share Sheet. */
object ShareCardGenerator {
    fun shareProfileCard(
        context: Context,
        name: String,
        streakDays: Int,
        accuracyPct: Int,
        lessonsRead: Int,
        totalLessons: Int,
        awardsUnlocked: Int,
        awardsTotal: Int,
        lang: String,
    ) {
        val w = 1080
        val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#0F121D"), Color.parseColor("#181D31"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.8f, h * 0.2f, 480f, Color.parseColor("#442563EB"), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 36f
        }
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A8C7FA")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText(if (lang == "en") "UX Trainer for Android" else "UX-тренажёр для Android", 84f, 128f, tagPaint)
        canvas.drawText(name.take(22), 84f, 232f, titlePaint)
        canvas.drawText("@uxuitrainer_bot", 84f, 290f, subPaint)

        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E2438") }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 30f
        }

        val tiles = listOf(
            Triple("$streakDays ${if (lang == "en") "d" else "дн."}", if (lang == "en") "Streak" else "Стрик", Color.parseColor("#FFB77C")),
            Triple("$accuracyPct%", if (lang == "en") "Accuracy" else "Точность", Color.parseColor("#A8C7FA")),
            Triple("$lessonsRead/$totalLessons", if (lang == "en") "Lessons" else "Учебник", Color.WHITE),
            Triple("$awardsUnlocked/$awardsTotal", if (lang == "en") "Awards" else "Награды", Color.parseColor("#34D399")),
        )

        val tw = 436f
        val th = 220f
        val gap = 40f
        tiles.forEachIndexed { idx, (v, l, color) ->
            val col = idx % 2
            val row = idx / 2
            val x = 84f + col * (tw + gap)
            val y = 370f + row * (th + gap)
            canvas.drawRoundRect(RectF(x, y, x + tw, y + th), 36f, 36f, tilePaint)
            valPaint.color = color
            canvas.drawText(v, x + 36f, y + 114f, valPaint)
            canvas.drawText(l, x + 36f, y + 172f, labelPaint)
        }

        canvas.drawText("t.me/uxuitrainer_bot", 84f, h - 96f, tagPaint)

        shareBitmap(
            context = context,
            bitmap = bmp,
            fileName = "ux_trainer_profile.png",
            text = if (lang == "en") "My UX Trainer profile: $streakDays day streak, $awardsUnlocked/$awardsTotal awards"
            else "Мой профиль в UX-тренажёре: стрик $streakDays дн., наград $awardsUnlocked/$awardsTotal",
        )
    }

    fun shareQuizResultCard(
        context: Context,
        title: String,
        pct: Int,
        correct: Int,
        total: Int,
        gradeTitle: String,
        lang: String,
    ) {
        val w = 1080
        val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#0F121D"), Color.parseColor("#181D31"), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E2438") }
        canvas.drawRoundRect(RectF(84f, 220f, w - 84f, 760f), 44f, 44f, cardPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A8C7FA")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("UX-тренажёр", 84f, 140f, tagPaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 180f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$pct%", w / 2f, 470f, bigPaint)

        val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (pct >= 70) Color.parseColor("#34D399") else Color.parseColor("#FFB77C")
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(gradeTitle, w / 2f, 560f, gradePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${title.take(32)} ($correct/$total)", w / 2f, 648f, titlePaint)
        canvas.drawText("t.me/uxuitrainer_bot", 84f, h - 96f, tagPaint)

        shareBitmap(
            context = context,
            bitmap = bmp,
            fileName = "ux_trainer_result.png",
            text = if (lang == "en") "UX Trainer: $pct% ($correct/$total) in $title"
            else "UX-тренажёр: $pct% ($correct/$total) по теме «$title»",
        )
    }

    private fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, text: String) {
        runCatching {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val file = File(dir, fileName)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, null))
        }
    }
}
