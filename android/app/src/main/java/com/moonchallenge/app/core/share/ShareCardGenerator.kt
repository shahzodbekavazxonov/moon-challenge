package com.moonchallenge.app.core.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.moonchallenge.app.R
import com.moonchallenge.app.core.model.ChallengeItem
import com.moonchallenge.app.ui.theme.MoonColors
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a high-resolution 1080x1920 Story-ready PNG achievement card
 * featuring the real HD Moon, ambient gold glow, double luxury border,
 * and crisp challenge stats.
 */
object ShareCardGenerator {

    fun shareChallengeCard(context: Context, challenge: ChallengeItem, userName: String) {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val p = MoonColors.palette
        val cTop = p.cosmicTop.toArgb()
        val cMid = p.obsidian.toArgb()
        val cBot = p.backgroundDeep.toArgb()
        val cCard = p.cardSurface.toArgb()
        val cMain = p.goldHighlight.toArgb()
        val cMainAlpha = p.goldHighlight.copy(alpha = 0.65f).toArgb()
        val cSecAlpha = p.bronzeGold.copy(alpha = 0.22f).toArgb()
        val cLight = p.goldLight.toArgb()
        val cText = p.textPrimary.toArgb()
        val cSub = p.textSecondary.toArgb()
        val cMuted = p.textMuted.toArgb()

        // Theme-matched vertical backdrop
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(cTop, cMid, cBot),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Card container with theme border
        val cardRect = RectF(64f, 110f, width - 64f, height - 110f)
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cCard }
        canvas.drawRoundRect(cardRect, 60f, 60f, cardFill)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(cMainAlpha, cSecAlpha, cMainAlpha),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 60f, 60f, borderPaint)

        // Ambient moon halo
        val cx = width / 2f
        val cy = 790f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, 460f,
                intArrayOf(p.goldHighlight.copy(alpha = 0.34f).toArgb(), cSecAlpha, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, 460f, haloPaint)

        // Draw real HD Moon bitmap clipped to circle
        val moonRadius = 290f
        val rawMoon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.moon_hd)
        }.getOrNull()

        canvas.save()
        val clipPath = Path().apply { addCircle(cx, cy, moonRadius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        if (rawMoon != null) {
            val dest = Rect(
                (cx - moonRadius).toInt(),
                (cy - moonRadius).toInt(),
                (cx + moonRadius).toInt(),
                (cy + moonRadius).toInt()
            )
            canvas.drawBitmap(rawMoon, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            rawMoon.recycle()
        } else {
            val fallbackMoon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - 70f, cy - 80f, moonRadius * 1.4f,
                    intArrayOf(0xFFF3EFE8.toInt(), 0xFFBFB8AC.toInt(), 0xFF55514B.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, moonRadius, fallbackMoon)
        }
        canvas.restore()

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = cMainAlpha
        }
        canvas.drawCircle(cx, cy, moonRadius, ringPaint)

        // Typography
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }

        textPaint.color = cMain
        textPaint.textSize = 32f
        textPaint.letterSpacing = 0.25f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("MOON CHALLENGE", cx, 240f, textPaint)

        textPaint.color = if (p.isLight) cSub else cLight
        textPaint.textSize = 26f
        textPaint.letterSpacing = 0.12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(userName.uppercase(), cx, 298f, textPaint)

        textPaint.color = cText
        textPaint.textSize = 84f
        textPaint.letterSpacing = 0.02f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("${challenge.completedDays} / ${challenge.durationDays}", cx, 1250f, textPaint)

        textPaint.color = cMain
        textPaint.textSize = 48f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(challenge.title, cx, 1345f, textPaint)

        // Divider
        val divPaint = Paint().apply {
            color = p.goldHighlight.copy(alpha = 0.34f).toArgb()
            strokeWidth = 2.5f
        }
        canvas.drawLine(340f, 1425f, width - 340f, 1425f, divPaint)

        val percent = (challenge.progressFraction * 100).toInt()
        textPaint.color = cSub
        textPaint.textSize = 34f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("$percent% • ${challenge.daysLeft} days left", cx, 1495f, textPaint)

        textPaint.color = cMuted
        textPaint.textSize = 24f
        textPaint.letterSpacing = 0.18f
        canvas.drawText("@MOON_CHALLENGEBOT", cx, 1715f, textPaint)

        // Save to cache & launch system Share Sheet
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(dir, "moon_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${challenge.title} — ${challenge.completedDays}/${challenge.durationDays} 🌕")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, challenge.title))
    }
}
