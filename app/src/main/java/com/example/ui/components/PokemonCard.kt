package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.ProfileBadgeSettings
import com.example.ui.theme.*

private val CardUnratedSurface = DarkSurfaceCard // Elevated Slate #141C2F
private val CardDislikeSurface = Color(0xFF1E1B4B) // Deep Indigo Slate

// Tag palette ordered top-to-bottom for multi-like split collage: Party -> Icon -> Design
private val PartyRedColor = Color(0xFFE11D48)
private val IconGoldColor = Color(0xFFF59E0B)
private val DesignPlatinumColor = Color(0xFFF1F5F9)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PokemonCard(
    pokemon: Pokemon,
    rating: PokemonRating?,
    isPartyMember: Boolean,
    isShiny: Boolean,
    onToggleTag: (RatingTag) -> Unit,
    onDislike: () -> Unit,
    onUndo: () -> Unit,
    onOpenDetail: () -> Unit,
    onSetTier: (Tier?) -> Unit,
    modifier: Modifier = Modifier,
    displayDexNumber: String = pokemon.formattedId(),
    badgeSettings: ProfileBadgeSettings = ProfileBadgeSettings(),
    isFamilyMode: Boolean = false,
    familyStages: List<Pokemon> = emptyList(),
    onSelectStage: ((Pokemon) -> Unit)? = null,
    typeEra: TypeEra = TypeEra.ALL_TYPES,
    gridColumns: Int = 2
) {
    var showTierMenu by remember { mutableStateOf(false) }

    val status = rating?.status ?: RatingStatus.UNRATED
    val tags = rating?.tags ?: emptySet()
    val activeTier = rating?.customTier ?: pokemon.defaultTier

    // Calculate effective era types (auto-syncs 22 pre-Fairy Pokémon & Gen 1 Magnemite/Magneton)
    val (effectivePrimary, effectiveSecondary) = remember(pokemon, typeEra) {
        pokemon.effectiveTypes(typeEra)
    }

    // Split Collage Colors strictly ordered Top-to-Bottom: 1. Party (Red) -> 2. Icon (Gold) -> 3. Design (Platinum)
    val sortedLikedColors = remember(tags) {
        val list = mutableListOf<Color>()
        if (tags.contains(RatingTag.PARTY)) list.add(PartyRedColor)
        if (tags.contains(RatingTag.ICON)) list.add(IconGoldColor)
        if (tags.contains(RatingTag.DESIGN)) list.add(DesignPlatinumColor)
        list
    }

    val topBgColor = remember(status, sortedLikedColors) {
        when {
            status == RatingStatus.LIKE && sortedLikedColors.isNotEmpty() -> sortedLikedColors.first()
            status == RatingStatus.DISLIKE -> CardDislikeSurface
            else -> CardUnratedSurface
        }
    }

    val bottomBgColor = remember(status, sortedLikedColors) {
        when {
            status == RatingStatus.LIKE && sortedLikedColors.isNotEmpty() -> sortedLikedColors.last()
            status == RatingStatus.DISLIKE -> CardDislikeSurface
            else -> CardUnratedSurface
        }
    }

    // Adaptive Contrast Ink: Deep Obsidian #0F172A on Gold/Platinum, Crisp White #FFFFFF on Dark/Red/Indigo
    val isTopLight = topBgColor == DesignPlatinumColor || topBgColor == IconGoldColor
    val isBottomLight = bottomBgColor == DesignPlatinumColor || bottomBgColor == IconGoldColor

    val topDexColor = if (isTopLight) InkObsidian else Color.White
    val topBstColor = when {
        isTopLight -> Color(0xFF1E293B)
        topBgColor == PartyRedColor -> Color(0xFFFFE4E6)
        else -> Color(0xFFA5B4FC)
    }
    val bottomNameColor = if (isBottomLight) InkObsidian else Color.White

    val solidTierBg = when (activeTier) {
        Tier.S -> Color(0xFF7C3AED)
        Tier.A -> Color(0xFFEA580C)
        Tier.B -> Color(0xFFD97706)
        Tier.C -> Color(0xFF059669)
        Tier.D -> Color(0xFF2563EB)
        Tier.F -> Color(0xFF475569)
        Tier.TRAP -> Color(0xFFDC2626)
    }

    val tierSingleLetter = if (activeTier == Tier.TRAP) "F" else activeTier.label

    // Whisper-thin tonal border (replaces heavy 1.5dp neon outlines)
    val cardBorderColor = remember(status, tags, effectivePrimary) {
        when {
            status == RatingStatus.LIKE && tags.isNotEmpty() -> {
                when {
                    tags.contains(RatingTag.PARTY) -> Color(0x66FDA4AF)
                    tags.contains(RatingTag.ICON) -> Color(0x66FDE68A)
                    else -> Color(0x55FFFFFF)
                }
            }
            status == RatingStatus.DISLIKE -> Color(0x446366F1)
            else -> Color.White.copy(alpha = 0.06f)
        }
    }

    // Evolution stage pills ONLY appear when Family Mode (↑) is active
    val showEvolutionPills = isFamilyMode && familyStages.size > 1 && onSelectStage != null

    // Responsive sizing based on 1..5 columns
    val isMicroGrid = gridColumns >= 4
    val isThreeCol = gridColumns == 3
    val isOneCol = gridColumns == 1

    val cardHeight: Dp = when (gridColumns) {
        1 -> if (showEvolutionPills) 292.dp else 252.dp
        2 -> if (showEvolutionPills) 304.dp else 264.dp
        3 -> if (showEvolutionPills) 232.dp else 202.dp
        4 -> if (showEvolutionPills) 178.dp else 154.dp
        else -> if (showEvolutionPills) 158.dp else 136.dp
    }

    val spriteSize: Dp = when (gridColumns) {
        1 -> 148.dp
        2 -> 134.dp
        3 -> 88.dp
        4 -> 62.dp
        else -> 48.dp
    }

    val cardPaddingH: Dp = when {
        gridColumns >= 4 -> 5.dp
        gridColumns == 3 -> 7.dp
        else -> 10.dp
    }
    val cardPaddingV: Dp = when {
        gridColumns >= 4 -> 5.dp
        gridColumns == 3 -> 7.dp
        else -> 9.dp
    }

    val shortDexStr = remember(displayDexNumber, pokemon.id, gridColumns) {
        if (gridColumns >= 3 && displayDexNumber.startsWith("#0") && displayDexNumber.length == 5) {
            "#" + displayDexNumber.substring(2)
        } else {
            displayDexNumber
        }
    }

    val cardShape = RoundedCornerShape(if (isMicroGrid) 12.dp else 18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(cardShape)
            .border(0.75.dp, cardBorderColor, cardShape)
            .testTag("pokemon_card_${pokemon.id}"),
        shape = cardShape,
        color = Color.Transparent,
        tonalElevation = if (isMicroGrid) 1.dp else 3.dp,
        shadowElevation = if (isMicroGrid) 2.dp else 6.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isVeryNarrow = maxWidth < 95.dp

            // Card background (multi-like split collage or elemental glow)
            when {
                status == RatingStatus.LIKE && sortedLikedColors.isNotEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            sortedLikedColors.forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    lerp(color, Color.White, 0.08f),
                                                    color,
                                                    lerp(color, Color.Black, 0.08f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                        PokeballWatermark(
                            modifier = Modifier
                                .size(if (isMicroGrid) 56.dp else 120.dp)
                                .align(Alignment.Center),
                            tint = if (isTopLight) InkObsidian else Color.White,
                            alpha = 0.06f
                        )
                    }
                }
                status == RatingStatus.DISLIKE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF252159), CardDislikeSurface)
                                )
                            )
                    ) {
                        PokeballWatermark(
                            modifier = Modifier
                                .size(if (isMicroGrid) 54.dp else 112.dp)
                                .align(Alignment.Center),
                            tint = Color.White,
                            alpha = 0.045f
                        )
                    }
                }
                else -> {
                    // Rich Elevated Slate with Dynamic Elemental Radial Glow & Subtle Pokéball Watermark
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        lerp(CardUnratedSurface, effectivePrimary.color, 0.10f),
                                        CardUnratedSurface,
                                        Color(0xFF101727)
                                    )
                                )
                            )
                    ) {
                        PokeballWatermark(
                            modifier = Modifier
                                .size(if (isMicroGrid) 58.dp else 126.dp)
                                .align(Alignment.Center),
                            tint = Color.White,
                            alpha = 0.048f
                        )
                        ElementalRadialGlow(
                            primaryColor = effectivePrimary.color,
                            secondaryColor = effectiveSecondary?.color,
                            modifier = Modifier.fillMaxSize(),
                            intensity = if (isMicroGrid) 0.22f else 0.28f
                        )
                    }
                }
            }

            // Gesture hit zones: top 3 columns toggle tags, bottom toggles dislike/undo, long-press opens detail
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .combinedClickable(
                                onClick = { onToggleTag(RatingTag.DESIGN) },
                                onLongClick = onOpenDetail
                            )
                            .testTag("hit_zone_top_left_design_${pokemon.id}")
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .combinedClickable(
                                onClick = { onToggleTag(RatingTag.ICON) },
                                onLongClick = onOpenDetail
                            )
                            .testTag("hit_zone_top_mid_icon_${pokemon.id}")
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .combinedClickable(
                                onClick = { onToggleTag(RatingTag.PARTY) },
                                onLongClick = onOpenDetail
                            )
                            .testTag("hit_zone_top_right_party_${pokemon.id}")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .combinedClickable(
                            onClick = { onDislike() },
                            onDoubleClick = { onUndo() },
                            onLongClick = onOpenDetail
                        )
                        .testTag("hit_zone_bottom_dislike_undo_${pokemon.id}")
                )
            }

            // Sprite and metadata overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = cardPaddingH, vertical = cardPaddingV),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TOP METADATA ROW
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isThreeCol || isMicroGrid) 3.dp else 6.dp)
                    ) {
                        when {
                            isMicroGrid || isVeryNarrow -> {
                                Text(
                                    text = shortDexStr,
                                    color = topDexColor,
                                    fontSize = if (gridColumns >= 5) 7.5.sp else 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                            isThreeCol -> {
                                val compactHeader = if (badgeSettings.showBst) "$shortDexStr • ${pokemon.bst}" else shortDexStr
                                Text(
                                    text = compactHeader,
                                    color = topDexColor,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            else -> {
                                Text(
                                    text = displayDexNumber,
                                    color = topDexColor,
                                    fontSize = if (isOneCol) 12.sp else 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (badgeSettings.showBst) {
                                    Text(
                                        text = "BST ${pokemon.bst}",
                                        color = topBstColor,
                                        fontSize = if (isOneCol) 11.sp else 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (pokemon.isLegendary && badgeSettings.showLegendaryMythical) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isTopLight) InkObsidian else NeonAmber.copy(alpha = 0.25f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "★",
                                            color = NeonAmber,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (pokemon.isSingular && badgeSettings.showSingularNoEvo) {
                                    Text(
                                        text = "∅",
                                        color = if (isTopLight) Color(0xFF581C87) else SingularFuchsiaText,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (pokemon.isTrap && badgeSettings.showNoobTrap) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFDC2626))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "TRAP",
                                            color = Color.White,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    // Right: Single-letter solid Tier Badge (S, A, B, C, D, F)
                    if (badgeSettings.showTierRating) {
                        Box {
                            val badgeBoxSize = when {
                                gridColumns >= 5 -> 15.dp
                                gridColumns == 4 -> 16.dp
                                gridColumns == 3 -> 19.dp
                                else -> 22.dp
                            }
                            val badgeFontSize = when {
                                gridColumns >= 4 -> 7.5.sp
                                gridColumns == 3 -> 9.sp
                                else -> 10.5.sp
                            }
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = badgeBoxSize, minHeight = badgeBoxSize)
                                    .clip(RoundedCornerShape(if (isMicroGrid) 5.dp else 7.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(lerp(solidTierBg, Color.White, 0.16f), solidTierBg)
                                        )
                                    )
                                    .clickable { showTierMenu = true }
                                    .padding(horizontal = if (isMicroGrid) 3.dp else 6.dp, vertical = 1.dp)
                                    .testTag("tier_badge_${pokemon.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tierSingleLetter,
                                    color = Color.White,
                                    fontSize = badgeFontSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            DropdownMenu(
                                expanded = showTierMenu,
                                onDismissRequest = { showTierMenu = false }
                            ) {
                                Tier.entries.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text("${t.label}-Tier") },
                                        onClick = {
                                            onSetTier(t)
                                            showTierMenu = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Reset to Default") },
                                    onClick = {
                                        onSetTier(null)
                                        showTierMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // MIDDLE: Vibrant Pokémon Sprite centered cleanly over elemental aura
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = pokemon.spriteUrl(isShiny),
                        contentDescription = pokemon.name,
                        modifier = Modifier.size(spriteSize),
                        contentScale = ContentScale.Fit
                    )
                }

                // BOTTOM: Pokémon Name + Rich Elemental Type Pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pokemon.name,
                            color = bottomNameColor,
                            fontSize = when (gridColumns) {
                                1 -> 16.sp
                                2 -> 14.sp
                                3 -> 11.5.sp
                                4 -> 9.5.sp
                                else -> 8.5.sp
                            },
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isMicroGrid && badgeSettings.showBst && gridColumns == 4) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${pokemon.bst}",
                                color = if (isBottomLight) Color(0xFF334155) else Color(0xFFA5B4FC),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isMicroGrid) 2.dp else 5.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isMicroGrid || isThreeCol) 3.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TypePill(
                            type = effectivePrimary,
                            useShortCode = isMicroGrid || isVeryNarrow,
                            compact = isThreeCol || isMicroGrid
                        )
                        effectiveSecondary?.let {
                            TypePill(
                                type = it,
                                useShortCode = isMicroGrid || isVeryNarrow,
                                compact = isThreeCol || isMicroGrid
                            )
                        }
                    }
                }

                // Optional Evolution Family Stage Selector Pills (ONLY visible when ↑ Family Mode is active)
                if (showEvolutionPills) {
                    Spacer(modifier = Modifier.height(if (isMicroGrid) 2.dp else 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        familyStages.take(4).forEach { stage ->
                            val isCurrentStage = stage.id == pokemon.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isCurrentStage) {
                                            if (isBottomLight) InkObsidian else SurfaceLevel2
                                        } else {
                                            if (isBottomLight) Color(0x220F172A) else Color(0x440B101D)
                                        }
                                    )
                                    .clickable { onSelectStage?.invoke(stage) }
                                    .padding(vertical = 2.5.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stage.name,
                                    color = if (isCurrentStage) {
                                        if (isBottomLight) Color.White else NeonBlue
                                    } else {
                                        if (isBottomLight) InkObsidian else Color(0xFFCBD5E1)
                                    },
                                    fontSize = if (isMicroGrid) 6.5.sp else 7.5.sp,
                                    fontWeight = if (isCurrentStage) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rich Elemental Type Pill: soft top luminous gradient, organic rounded pill corners,
 * tight editorial letter-spacing (0.4.sp), and Adaptive Contrast Ink (#0F172A on light types).
 */
@Composable
fun TypePill(
    type: PokemonType,
    modifier: Modifier = Modifier,
    useShortCode: Boolean = false,
    compact: Boolean = false,
    fontSizeOverride: TextUnit? = null
) {
    val label = if (useShortCode) type.shortCode else type.displayName.uppercase()
    val fontSize = fontSizeOverride ?: when {
        useShortCode -> 7.5.sp
        compact -> 7.5.sp
        else -> 8.5.sp
    }
    val hPad = when {
        useShortCode -> 5.dp
        compact -> 5.dp
        else -> 8.dp
    }
    val vPad = if (useShortCode || compact) 1.5.dp else 2.5.dp
    val pillShape = RoundedCornerShape(if (useShortCode || compact) 6.dp else 8.dp)

    Box(
        modifier = modifier
            .clip(pillShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(type.luminousTopColor(), type.color, type.deepBottomColor())
                )
            )
            .padding(horizontal = hPad, vertical = vPad),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = type.adaptiveInkColor(),
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
