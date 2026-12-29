package com.moonchallenge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemeId(
    val id: String,
    val titleUz: String,
    val titleRu: String,
    val titleEn: String,
    val subUz: String,
    val subRu: String,
    val subEn: String,
    val isLight: Boolean,
    val previewBg: Color,
    val previewAccent1: Color,
    val previewAccent2: Color,
) {
    EMERALD(
        id = "emerald",
        titleUz = "Emerald Titanium",
        titleRu = "Emerald Titanium",
        titleEn = "Emerald Titanium",
        subUz = "Zumrad • Qora",
        subRu = "Изумруд • Тёмная",
        subEn = "Emerald • Dark",
        isLight = false,
        previewBg = Color(0xFF0B1411),
        previewAccent1 = Color(0xFF34D399),
        previewAccent2 = Color(0xFF10B981),
    ),
    SAPPHIRE(
        id = "sapphire",
        titleUz = "Cosmic Sapphire",
        titleRu = "Cosmic Sapphire",
        titleEn = "Cosmic Sapphire",
        subUz = "Sapfir • Moviy",
        subRu = "Сапфир • Синяя",
        subEn = "Sapphire • Cyan",
        isLight = false,
        previewBg = Color(0xFF070E1E),
        previewAccent1 = Color(0xFF38BDF8),
        previewAccent2 = Color(0xFF2563EB),
    ),
    AURORA(
        id = "aurora",
        titleUz = "Velvet Aurora",
        titleRu = "Velvet Aurora",
        titleEn = "Velvet Aurora",
        subUz = "Avrora • Binafsha",
        subRu = "Аврора • Неон",
        subEn = "Aurora • Violet",
        isLight = false,
        previewBg = Color(0xFF12081F),
        previewAccent1 = Color(0xFFC084FC),
        previewAccent2 = Color(0xFFEC4899),
    ),
    ARCTIC(
        id = "arctic",
        titleUz = "Arctic Pearl",
        titleRu = "Arctic Pearl",
        titleEn = "Arctic Pearl",
        subUz = "Marvarid • Yorug‘",
        subRu = "Жемчуг • Светлая",
        subEn = "Pearl • Light",
        isLight = true,
        previewBg = Color(0xFFEEF3F9),
        previewAccent1 = Color(0xFF2563EB),
        previewAccent2 = Color(0xFF0EA5E9),
    );

    fun title(langTag: String): String = when {
        langTag.startsWith("ru") -> titleRu
        langTag.startsWith("en") -> titleEn
        else -> titleUz
    }

    fun subtitle(langTag: String): String = when {
        langTag.startsWith("ru") -> subRu
        langTag.startsWith("en") -> subEn
        else -> subUz
    }

    companion object {
        fun fromId(id: String?): AppThemeId =
            entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

data class MoonPalette(
    val isLight: Boolean,
    val cosmicTop: Color,
    val obsidian: Color,
    val backgroundDeep: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val inputSurface: Color,
    val dockSurface: Color,
    val heroCardStart: Color,
    val heroCardMid: Color,
    val heroCardEnd: Color,
    val doneTaskSurface: Color,
    val iconBoxStart: Color,
    val iconBoxEnd: Color,
    val discCoreMid: Color,
    val discCoreEnd: Color,
    val progressFill: Color,
    val goldLight: Color,
    val goldHighlight: Color,
    val bronzeGold: Color,
    val bronzeDark: Color,
    val onAccent: Color,
    val bronzeBorder: Color,
    val subtleDivider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
)

private val EmeraldPalette = MoonPalette(
    isLight = false,
    cosmicTop = Color(0xFF0D1513),
    obsidian = Color(0xFF0A0E0D),
    backgroundDeep = Color(0xFF060908),
    cardSurface = Color(0xFF131A18),
    cardElevated = Color(0xFF1B2522),
    inputSurface = Color(0xFF0D1311),
    dockSurface = Color(0xF0111816),
    heroCardStart = Color(0xFF152A23),
    heroCardMid = Color(0xFF0F1815),
    heroCardEnd = Color(0xFF121D1A),
    doneTaskSurface = Color(0xFF101D19),
    iconBoxStart = Color(0xFF162722),
    iconBoxEnd = Color(0xFF0E1614),
    discCoreMid = Color(0xFF111B18),
    discCoreEnd = Color(0xFF0B110F),
    progressFill = Color(0xFF133A2C),
    goldLight = Color(0xFFA7F3D0),
    goldHighlight = Color(0xFF34D399),
    bronzeGold = Color(0xFF10B981),
    bronzeDark = Color(0xFF065F46),
    onAccent = Color(0xFF05110D),
    bronzeBorder = Color(0xFF23332E),
    subtleDivider = Color(0xFF1A2421),
    textPrimary = Color(0xFFF1F5F3),
    textSecondary = Color(0xFF94A6A0),
    textMuted = Color(0xFF5A6B65),
    auroraPrimary = Color(0x2610B981),
    auroraSecondary = Color(0x1834D399),
)

private val SapphirePalette = MoonPalette(
    isLight = false,
    cosmicTop = Color(0xFF071124),
    obsidian = Color(0xFF050A15),
    backgroundDeep = Color(0xFF03060D),
    cardSurface = Color(0xFF0D1626),
    cardElevated = Color(0xFF142138),
    inputSurface = Color(0xFF09111F),
    dockSurface = Color(0xF20B1322),
    heroCardStart = Color(0xFF111E36),
    heroCardMid = Color(0xFF0C1526),
    heroCardEnd = Color(0xFF0E192D),
    doneTaskSurface = Color(0xFF0B172B),
    iconBoxStart = Color(0xFF132645),
    iconBoxEnd = Color(0xFF0B1526),
    discCoreMid = Color(0xFF0D1B33),
    discCoreEnd = Color(0xFF070F1E),
    progressFill = Color(0xFF12315E),
    goldLight = Color(0xFFE0F2FE),
    goldHighlight = Color(0xFF38BDF8),
    bronzeGold = Color(0xFF1D7AFC),
    bronzeDark = Color(0xFF1E40AF),
    onAccent = Color(0xFFFFFFFF),
    bronzeBorder = Color(0xFF243B5E),
    subtleDivider = Color(0xFF17263E),
    textPrimary = Color(0xFFF4F8FF),
    textSecondary = Color(0xFF94A9C9),
    textMuted = Color(0xFF5D7396),
    auroraPrimary = Color(0x331D7AFC),
    auroraSecondary = Color(0x2638BDF8),
)

private val AuroraPalette = MoonPalette(
    isLight = false,
    cosmicTop = Color(0xFF170B28),
    obsidian = Color(0xFF0C0614),
    backgroundDeep = Color(0xFF07030D),
    cardSurface = Color(0xFF170E27),
    cardElevated = Color(0xFF23153A),
    inputSurface = Color(0xFF10091C),
    dockSurface = Color(0xF0130B21),
    heroCardStart = Color(0xFF2A1447),
    heroCardMid = Color(0xFF170D28),
    heroCardEnd = Color(0xFF221036),
    doneTaskSurface = Color(0xFF1B0F2E),
    iconBoxStart = Color(0xFF2C164A),
    iconBoxEnd = Color(0xFF150B24),
    discCoreMid = Color(0xFF1E1033),
    discCoreEnd = Color(0xFF10081C),
    progressFill = Color(0xFF38165E),
    goldLight = Color(0xFFF5D0FE),
    goldHighlight = Color(0xFFC084FC),
    bronzeGold = Color(0xFFEC4899),
    bronzeDark = Color(0xFF7E22CE),
    onAccent = Color(0xFFFFFFFF),
    bronzeBorder = Color(0xFF352052),
    subtleDivider = Color(0xFF26163C),
    textPrimary = Color(0xFFFAF5FF),
    textSecondary = Color(0xFFB79FD1),
    textMuted = Color(0xFF786194),
    auroraPrimary = Color(0x2EA855F7),
    auroraSecondary = Color(0x22EC4899),
)

private val ArcticPalette = MoonPalette(
    isLight = true,
    cosmicTop = Color(0xFFF5F8FD),
    obsidian = Color(0xFFEEF3F9),
    backgroundDeep = Color(0xFFE2EAF4),
    cardSurface = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF2F6FC),
    inputSurface = Color(0xFFEDF2F9),
    dockSurface = Color(0xF5FFFFFF),
    heroCardStart = Color(0xFFE8F1FF),
    heroCardMid = Color(0xFFFFFFFF),
    heroCardEnd = Color(0xFFF1F6FE),
    doneTaskSurface = Color(0xFFEAF2FF),
    iconBoxStart = Color(0xFFE3EEFF),
    iconBoxEnd = Color(0xFFF5F9FF),
    discCoreMid = Color(0xFFE4EEFC),
    discCoreEnd = Color(0xFFF4F8FE),
    progressFill = Color(0xFFDBEAFE),
    goldLight = Color(0xFF60A5FA),
    goldHighlight = Color(0xFF2563EB),
    bronzeGold = Color(0xFF0EA5E9),
    bronzeDark = Color(0xFF1D4ED8),
    onAccent = Color(0xFFFFFFFF),
    bronzeBorder = Color(0xFFCBD5E1),
    subtleDivider = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF94A3B8),
    auroraPrimary = Color(0x202563EB),
    auroraSecondary = Color(0x180EA5E9),
)

private fun paletteFor(id: AppThemeId): MoonPalette = when (id) {
    AppThemeId.EMERALD -> EmeraldPalette
    AppThemeId.SAPPHIRE -> SapphirePalette
    AppThemeId.AURORA -> AuroraPalette
    AppThemeId.ARCTIC -> ArcticPalette
}

/**
 * Reactive Multi-Theme Token Engine — backed by Compose State so switching themes
 * updates every screen, icon, radar, Moon halo, and dock at 60 FPS with zero restart.
 */
object MoonColors {
    var currentTheme by mutableStateOf(AppThemeId.EMERALD)
        private set

    fun applyTheme(theme: AppThemeId) {
        currentTheme = theme
    }

    val palette: MoonPalette
        get() = paletteFor(currentTheme)

    val IsLight: Boolean get() = palette.isLight
    val CosmicTop: Color get() = palette.cosmicTop
    val Obsidian: Color get() = palette.obsidian
    val BackgroundDeep: Color get() = palette.backgroundDeep
    val CardSurface: Color get() = palette.cardSurface
    val CardElevated: Color get() = palette.cardElevated
    val InputSurface: Color get() = palette.inputSurface
    val DockSurface: Color get() = palette.dockSurface
    val HeroCardStart: Color get() = palette.heroCardStart
    val HeroCardMid: Color get() = palette.heroCardMid
    val HeroCardEnd: Color get() = palette.heroCardEnd
    val DoneTaskSurface: Color get() = palette.doneTaskSurface
    val IconBoxStart: Color get() = palette.iconBoxStart
    val IconBoxEnd: Color get() = palette.iconBoxEnd
    val DiscCoreMid: Color get() = palette.discCoreMid
    val DiscCoreEnd: Color get() = palette.discCoreEnd
    val ProgressFill: Color get() = palette.progressFill

    val GoldLight: Color get() = palette.goldLight
    val GoldHighlight: Color get() = palette.goldHighlight
    val BronzeGold: Color get() = palette.bronzeGold
    val BronzeDark: Color get() = palette.bronzeDark
    val OnAccent: Color get() = palette.onAccent
    val BronzeBorder: Color get() = palette.bronzeBorder
    val SubtleDivider: Color get() = palette.subtleDivider

    val TextPrimary: Color get() = palette.textPrimary
    val TextSecondary: Color get() = palette.textSecondary
    val TextMuted: Color get() = palette.textMuted
    val AuroraPrimary: Color get() = palette.auroraPrimary
    val AuroraSecondary: Color get() = palette.auroraSecondary
}

@Composable
fun MoonChallengeTheme(content: @Composable () -> Unit) {
    val p = MoonColors.palette
    val scheme = if (p.isLight) {
        lightColorScheme(
            primary = p.goldHighlight,
            onPrimary = p.onAccent,
            secondary = p.bronzeGold,
            onSecondary = p.onAccent,
            background = p.obsidian,
            onBackground = p.textPrimary,
            surface = p.cardSurface,
            onSurface = p.textPrimary,
            surfaceVariant = p.cardElevated,
            onSurfaceVariant = p.textSecondary,
            outline = p.bronzeBorder,
        )
    } else {
        darkColorScheme(
            primary = p.goldHighlight,
            onPrimary = p.onAccent,
            secondary = p.bronzeGold,
            onSecondary = p.onAccent,
            background = p.obsidian,
            onBackground = p.textPrimary,
            surface = p.cardSurface,
            onSurface = p.textPrimary,
            surfaceVariant = p.cardElevated,
            onSurfaceVariant = p.textSecondary,
            outline = p.bronzeBorder,
        )
    }

    val typography = Typography(
        displayLarge = TextStyle(
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp,
            color = p.textPrimary
        ),
        displaySmall = TextStyle(
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 40.sp,
            letterSpacing = (-0.5).sp,
            color = p.textPrimary
        ),
        headlineMedium = TextStyle(
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 32.sp,
            color = p.textPrimary
        ),
        titleMedium = TextStyle(
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.textPrimary
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = p.textSecondary
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = p.textMuted
        )
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        content = content
    )
}
