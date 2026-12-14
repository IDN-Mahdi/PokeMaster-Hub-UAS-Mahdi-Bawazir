package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BattleDrillsEngine
import com.example.data.DrillCategoryFilter
import com.example.data.DrillQuestionCategory
import com.example.data.model.PokemonType
import com.example.ui.PokemonViewModel
import com.example.ui.components.PokeballWatermark
import com.example.ui.components.TypePill
import com.example.ui.components.adaptiveInkColor
import com.example.ui.components.deepBottomColor
import com.example.ui.components.luminousTopColor
import com.example.ui.theme.*

enum class MentorSection(val label: String) {
    CALCULATOR("Calculator"),
    PRACTICE("Practice"),
    ANALOGIES("Logic Analogies")
}

@Composable
fun Tab4PokeTypeMentorScreen(
    viewModel: PokemonViewModel,
    onOpenDrawer: () -> Unit = {},
    onOpenVersusCompare: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isModern by viewModel.isModern.collectAsState()

    var activeSection by remember { mutableStateOf(MentorSection.CALCULATOR) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkScaffoldBg)
    ) {
        // Modern Borderless Matchup Header + Single Tonal Segmented Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceHeader)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_open_drawer_matchup")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Navigation Menu",
                                tint = InkPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Modern / Gen 4 Chart Toggle Pill
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                                .clickable { viewModel.toggleMechanicMode() }
                                .padding(horizontal = 11.dp)
                                .testTag("mentor_chart_mode_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isModern) NeonEmerald else PokeGold)
                            )
                            Text(
                                text = if (isModern) "Modern (18T)" else "Gen 4 (17T)",
                                color = if (isModern) NeonEmerald else PokeGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Quick-Access 1v1 Versus Compare Lab Pill
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(NeonBlue.copy(alpha = 0.14f))
                            .clickable { onOpenVersusCompare() }
                            .padding(horizontal = 12.dp)
                            .testTag("btn_quick_versus_matchup"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = "Open Versus Compare Lab",
                            tint = NeonBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "1v1 Lab",
                            color = NeonBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Single Tonal Segmented Pill: Calculator | Practice | Logic Analogies
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(DarkSurfaceCard)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MentorSection.entries.forEach { section ->
                        val isSel = activeSection == section
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSel) Brush.horizontalGradient(listOf(NeonBlue, Color(0xFF0EA5E9)))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { activeSection = section }
                                .testTag("mentor_tab_${section.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = section.label,
                                color = if (isSel) InkObsidian else InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
        }

        when (activeSection) {
            MentorSection.CALCULATOR -> CleanDualTypeCalculator(isModern = isModern)
            MentorSection.PRACTICE -> CompleteBattleDrillsView(
                isModern = isModern,
                onAnswer = { viewModel.recordQuizAnswer(it) }
            )
            MentorSection.ANALOGIES -> SingleTypeLogicAnalogiesView(isModern = isModern)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanDualTypeCalculator(isModern: Boolean) {
    val activeTypes = remember(isModern) { PokemonType.activeTypes(isModern) }
    val gridTypes = BattleDrillsEngine.GRID_TYPES_ORDER

    var selectedTypes by remember {
        mutableStateOf(listOf(PokemonType.WATER, PokemonType.GROUND))
    }
    var selectedSimAttackType by remember { mutableStateOf(PokemonType.GRASS) }
    var attackDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(isModern) {
        if (!isModern) {
            val filtered = selectedTypes.filter { it != PokemonType.FAIRY }
            selectedTypes = filtered.ifEmpty { listOf(PokemonType.STEEL) }
            if (selectedSimAttackType == PokemonType.FAIRY) {
                selectedSimAttackType = PokemonType.ICE
            }
        }
    }

    val primaryDef = selectedTypes.firstOrNull() ?: PokemonType.NORMAL
    val secondaryDef = selectedTypes.getOrNull(1)

    val matchedCombo = remember(primaryDef, secondaryDef) {
        BattleDrillsEngine.ALL_171_COMBOS.firstOrNull { c ->
            (c.primary == primaryDef && c.secondary == secondaryDef) ||
                    (secondaryDef != null && c.primary == secondaryDef && c.secondary == primaryDef)
        }
    }

    // Defensive Multipliers grouped by 4x, 2x, 1x, 0.5x, 0.25x, 0x
    val weak4x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 4.0f }
    }
    val weak2x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 2.0f }
    }
    val neutral1x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 1.0f }
    }
    val resist05x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 0.5f }
    }
    val resist025x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 0.25f }
    }
    val immune0x = remember(primaryDef, secondaryDef, isModern) {
        activeTypes.filter { PokemonType.getDefendingMultiplier(it, primaryDef, secondaryDef, isModern) == 0.0f }
    }

    // Offensive STAB Breakdown split per selected type
    val primaryStab2x = remember(primaryDef, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(primaryDef, it, isModern) == 2.0f }
    }
    val primaryStab05x = remember(primaryDef, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(primaryDef, it, isModern) == 0.5f }
    }
    val primaryStab0x = remember(primaryDef, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(primaryDef, it, isModern) == 0.0f }
    }

    val secondaryStab2x = remember(secondaryDef, isModern) {
        secondaryDef?.let { sec -> activeTypes.filter { PokemonType.getMultiplier(sec, it, isModern) == 2.0f } } ?: emptyList()
    }
    val secondaryStab05x = remember(secondaryDef, isModern) {
        secondaryDef?.let { sec -> activeTypes.filter { PokemonType.getMultiplier(sec, it, isModern) == 0.5f } } ?: emptyList()
    }
    val secondaryStab0x = remember(secondaryDef, isModern) {
        secondaryDef?.let { sec -> activeTypes.filter { PokemonType.getMultiplier(sec, it, isModern) == 0.0f } } ?: emptyList()
    }

    val mult1 = PokemonType.getMultiplier(selectedSimAttackType, primaryDef, isModern)
    val mult2 = secondaryDef?.let { PokemonType.getMultiplier(selectedSimAttackType, it, isModern) } ?: 1.0f
    val finalMultiplier = mult1 * mult2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // 6×3 ELEMENTAL TYPE SELECTOR CARD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectedTypeHeaderPill(orderIndex = 1, type = primaryDef)
                    if (secondaryDef != null) {
                        SelectedTypeHeaderPill(orderIndex = 2, type = secondaryDef)
                    } else {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Single Type",
                                color = InkMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (matchedCombo?.isUnusedInMainSeries == true) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(PokeGold.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Unused",
                                color = PokeGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(SurfaceLevel2)
                        .clickable { selectedTypes = listOf(primaryDef) }
                        .padding(horizontal = 11.dp)
                        .testTag("clear_type_selection_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Selection",
                            tint = InkSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Reset",
                            color = InkPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap up to 2 types • 1st Primary, 2nd Secondary",
                color = InkMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))

            // 6×3 Elemental Grid with subtle color tint on unselected tiles so the board feels alive
            val rows = gridTypes.chunked(6)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowTypes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowTypes.forEach { t ->
                            val isDisabledInGen4 = !isModern && t == PokemonType.FAIRY
                            val selIndex = selectedTypes.indexOf(t)
                            val isSelected = selIndex != -1
                            val tileShape = RoundedCornerShape(11.dp)
                            val labelFontSize = when {
                                t.displayName.length >= 8 -> 7.6.sp
                                t.displayName.length >= 7 -> 8.1.sp
                                else -> 8.6.sp
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier.shadow(
                                                elevation = 8.dp,
                                                shape = tileShape,
                                                ambientColor = t.color.copy(alpha = 0.65f),
                                                spotColor = t.color.copy(alpha = 0.65f)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(tileShape)
                                    .background(
                                        when {
                                            isDisabledInGen4 -> Brush.verticalGradient(
                                                listOf(SurfaceLevel2.copy(alpha = 0.3f), SurfaceLevel2.copy(alpha = 0.3f))
                                            )
                                            isSelected -> Brush.verticalGradient(
                                                listOf(t.luminousTopColor(), t.deepBottomColor())
                                            )
                                            else -> Brush.verticalGradient(
                                                listOf(
                                                    t.color.copy(alpha = 0.22f),
                                                    SurfaceLevel2
                                                )
                                            )
                                        }
                                    )
                                    .then(
                                        if (isSelected) Modifier.border(1.4.dp, Color.White.copy(alpha = 0.9f), tileShape)
                                        else Modifier.border(0.6.dp, t.color.copy(alpha = if (isDisabledInGen4) 0.08f else 0.28f), tileShape)
                                    )
                                    .clickable(enabled = !isDisabledInGen4) {
                                        selectedTypes = when {
                                            selectedTypes.contains(t) -> {
                                                if (selectedTypes.size > 1) selectedTypes.filter { it != t }
                                                else selectedTypes
                                            }
                                            selectedTypes.size < 2 -> selectedTypes + t
                                            else -> listOf(selectedTypes.first(), t)
                                        }
                                    }
                                    .testTag("grid_type_${t.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t.displayName.uppercase(),
                                    color = when {
                                        isDisabledInGen4 -> InkMuted.copy(alpha = 0.45f)
                                        isSelected -> t.adaptiveInkColor()
                                        else -> InkPrimary
                                    },
                                    fontSize = labelFontSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 2.dp)
                                )

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 3.dp, end = 3.dp)
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(InkObsidian)
                                            .border(0.9.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (selIndex == 0) "1" else "2",
                                            color = Color.White,
                                            fontSize = 7.5.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. DEFENSIVE DURABILITY SECTION ("How You Take Damage" — FlowRow prevents 1× Neutral clipping!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTacticalHeader(
                iconType = HeaderIconKind.SHIELD,
                tint = NeonBlue,
                title = "How You Take Damage",
                subtitle = "Incoming damage multipliers"
            )

            val defenseTiers = listOf(
                Triple("4×", "Double Weak", Triple(weak4x, Color(0xFFEF4444), Color(0xFFEF4444))),
                Triple("2×", "Weakness", Triple(weak2x, Color(0xFFF97316), Color(0xFFFB923C))),
                Triple("1×", "Neutral", Triple(neutral1x, NeonBlue, NeonBlue)),
                Triple("0.5×", "Resistance", Triple(resist05x, NeonEmerald, NeonEmerald)),
                Triple("0.25×", "Double Resist", Triple(resist025x, Color(0xFF34D399), Color(0xFF34D399))),
                Triple("0×", "Immunity", Triple(immune0x, Color(0xFF94A3B8), Color(0xFFCBD5E1)))
            )

            defenseTiers.forEach { (badge, label, tripleData) ->
                val (list, containerTint, accentTint) = tripleData
                if (list.isNotEmpty()) {
                    CleanMultiplierBlock(
                        badgeText = badge,
                        label = label,
                        types = list,
                        containerColor = containerTint,
                        accentColor = accentTint
                    )
                }
            }

            // Summarize any empty categories cleanly into 1 subtle line instead of empty bordered filler boxes
            val emptyLabels = defenseTiers.filter { it.third.first.isEmpty() }.map { "${it.first} ${it.second}" }
            if (emptyLabels.isNotEmpty()) {
                Text(
                    text = "None: ${emptyLabels.joinToString("  •  ")}",
                    color = InkMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        // 2. OFFENSIVE STAB COVERAGE ("What You Can Hit Hard" — Split Primary & Secondary STAB)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTacticalHeader(
                iconType = HeaderIconKind.SWORD,
                tint = PokeGold,
                title = "What You Can Hit Hard",
                subtitle = "STAB offensive effectiveness"
            )

            // Primary STAB Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(primaryDef.color.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TypePill(primaryDef)
                    Text(
                        text = "${primaryDef.displayName} STAB (Primary)",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (primaryStab2x.isNotEmpty()) {
                    CleanMultiplierBlock("2×", "Super Effective", primaryStab2x, PokeGold, PokeGold)
                }
                if (primaryStab05x.isNotEmpty()) {
                    CleanMultiplierBlock("0.5×", "Not Very Effective", primaryStab05x, Color(0xFF64748B), InkSecondary)
                }
                if (primaryStab0x.isNotEmpty()) {
                    CleanMultiplierBlock("0×", "No Effect", primaryStab0x, Color(0xFF475569), InkMuted)
                }
            }

            // Secondary STAB Block
            if (secondaryDef != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(secondaryDef.color.copy(alpha = 0.08f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TypePill(secondaryDef)
                        Text(
                            text = "${secondaryDef.displayName} STAB (Secondary)",
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (secondaryStab2x.isNotEmpty()) {
                        CleanMultiplierBlock("2×", "Super Effective", secondaryStab2x, PokeGold, PokeGold)
                    }
                    if (secondaryStab05x.isNotEmpty()) {
                        CleanMultiplierBlock("0.5×", "Not Very Effective", secondaryStab05x, Color(0xFF64748B), InkSecondary)
                    }
                    if (secondaryStab0x.isNotEmpty()) {
                        CleanMultiplierBlock("0×", "No Effect", secondaryStab0x, Color(0xFF475569), InkMuted)
                    }
                }
            }
        }

        // 3. SINGLE ATTACK MULTIPLIER SIMULATOR
        val multColor = when (finalMultiplier) {
            4.0f -> Color(0xFFEF4444)
            2.0f -> Color(0xFFFB923C)
            1.0f -> NeonBlue
            0.5f -> NeonEmerald
            0.25f -> Color(0xFF34D399)
            else -> InkSecondary
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            SectionTacticalHeader(
                iconType = HeaderIconKind.TARGET,
                tint = NeonEmerald,
                title = "Single Attack Simulator",
                subtitle = "Check exact incoming multiplier"
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Incoming Attack",
                    color = InkSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Box {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceLevel2)
                            .clickable { attackDropdownExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("single_attack_dropdown"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TypePill(selectedSimAttackType)
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select Attack Type",
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = attackDropdownExpanded,
                        onDismissRequest = { attackDropdownExpanded = false },
                        modifier = Modifier.background(DarkSurfaceHeader)
                    ) {
                        activeTypes.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TypePill(t)
                                        Text(t.displayName, color = InkPrimary, fontSize = 12.5.sp)
                                    }
                                },
                                onClick = {
                                    selectedSimAttackType = t
                                    attackDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(multColor.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${BattleDrillsEngine.formatMult(mult1)}× (${selectedSimAttackType.displayName} → ${primaryDef.displayName})\n× ${BattleDrillsEngine.formatMult(mult2)}× (${selectedSimAttackType.displayName} → ${secondaryDef?.displayName ?: "None"})",
                    color = InkSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(multColor.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${BattleDrillsEngine.formatMult(finalMultiplier)}×",
                        color = multColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SelectedTypeHeaderPill(
    orderIndex: Int,
    type: PokemonType
) {
    val ink = type.adaptiveInkColor()
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(listOf(type.luminousTopColor(), type.deepBottomColor()))
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "$orderIndex • ${type.displayName.uppercase()}",
            color = ink,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

private enum class HeaderIconKind {
    SHIELD,
    SWORD,
    TARGET
}

@Composable
private fun SectionTacticalHeader(
    iconType: HeaderIconKind,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            when (iconType) {
                HeaderIconKind.SHIELD -> {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                HeaderIconKind.SWORD -> {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.18f, h * 0.82f),
                            end = Offset(w * 0.85f, h * 0.15f),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.22f, h * 0.56f),
                            end = Offset(w * 0.44f, h * 0.78f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.82f, h * 0.82f),
                            end = Offset(w * 0.15f, h * 0.15f),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.56f, h * 0.78f),
                            end = Offset(w * 0.78f, h * 0.56f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                HeaderIconKind.TARGET -> {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Column {
            Text(
                text = title,
                color = InkPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = InkSecondary,
                fontSize = 10.5.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanMultiplierBlock(
    badgeText: String,
    label: String,
    types: List<PokemonType>,
    containerColor: Color,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(containerColor.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f))
                    .padding(horizontal = 9.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    color = accentColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                )
            }
            Text(
                text = label,
                color = InkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "(${types.size})",
                color = InkMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
            )
        }

        if (types.isEmpty()) {
            Text("None", color = InkMuted, fontSize = 10.5.sp)
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                types.forEach { t ->
                    TypePill(t)
                }
            }
        }
    }
}

@Composable
fun CompleteBattleDrillsView(
    isModern: Boolean,
    onAnswer: (Boolean) -> Unit
) {
    var categoryFilter by remember { mutableStateOf(DrillCategoryFilter.ALL) }
    var poolPosition by remember { mutableStateOf(0) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var feedbackState by remember { mutableStateOf<Boolean?>(null) }

    val validGlobalIndices = remember(categoryFilter, isModern) {
        BattleDrillsEngine.getValidGlobalIndices(categoryFilter, isModern)
    }

    fun selectPoolPosition(newPos: Int) {
        if (validGlobalIndices.isEmpty()) return
        val wrapped = ((newPos % validGlobalIndices.size) + validGlobalIndices.size) % validGlobalIndices.size
        poolPosition = wrapped
        selectedOptionIndex = null
        feedbackState = null
    }

    fun jumpRandomInCategory() {
        if (validGlobalIndices.isEmpty()) return
        selectPoolPosition(validGlobalIndices.indices.random())
    }

    LaunchedEffect(categoryFilter, isModern) {
        poolPosition = 0
        selectedOptionIndex = null
        feedbackState = null
    }

    val safePoolPos = poolPosition.coerceIn(0, (validGlobalIndices.size - 1).coerceAtLeast(0))
    val currentGlobalIndex = validGlobalIndices.getOrElse(safePoolPos) { 0 }

    val currentQuestion = remember(currentGlobalIndex, isModern) {
        BattleDrillsEngine.generateQuestionByGlobalIndex(currentGlobalIndex, isModern)
    }

    val progressFraction = if (validGlobalIndices.isNotEmpty()) {
        (safePoolPos + 1).toFloat() / validGlobalIndices.size.toFloat()
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Borderless Tonal Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(DarkSurfaceCard)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DrillCategoryFilter.entries.forEach { filter ->
                val isSel = categoryFilter == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(if (isSel) SurfaceLevel3 else Color.Transparent)
                        .clickable { categoryFilter = filter }
                        .testTag("drill_filter_${filter.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        color = if (isSel) NeonBlue else InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Question Counter + Progress Bar + Random Drill Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DarkSurfaceCard)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { selectPoolPosition(safePoolPos - 1) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Question",
                            tint = InkPrimary
                        )
                    }

                    Text(
                        text = "Drill ${safePoolPos + 1} / ${validGlobalIndices.size}",
                        color = InkPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                        maxLines = 1
                    )

                    IconButton(
                        onClick = { selectPoolPosition(safePoolPos + 1) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Question",
                            tint = InkPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PokeGold.copy(alpha = 0.16f))
                        .clickable { jumpRandomInCategory() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("random_drill_question_button")
                ) {
                    Text(
                        text = "Random Drill",
                        color = PokeGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(SurfaceLevel2)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(NeonBlue, PokeIndigoGlow)))
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Battle arena question card
        val leftGlowColor = currentQuestion.playerCombo?.primary?.color
            ?: currentQuestion.neutralCombo?.primary?.color
            ?: NeonBlue
        val rightGlowColor = currentQuestion.opponentCombo?.primary?.color
            ?: currentQuestion.neutralCombo?.secondary?.color
            ?: leftGlowColor

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(22.dp))
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                leftGlowColor.copy(alpha = 0.18f),
                                Color.Transparent,
                                rightGlowColor.copy(alpha = 0.18f)
                            )
                        )
                    )
            )

            PokeballWatermark(
                modifier = Modifier
                    .size(128.dp)
                    .align(Alignment.Center),
                tint = Color.White,
                alpha = 0.045f
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentQuestion.playerCombo != null) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Your Pokémon",
                                    color = InkSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentQuestion.playerCombo.isUnusedInMainSeries) {
                                    Text(
                                        text = "• Unused",
                                        color = PokeGold,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                TypePill(currentQuestion.playerCombo.primary)
                                currentQuestion.playerCombo.secondary?.let { TypePill(it) }
                            }
                        }
                    }

                    if (currentQuestion.playerCombo != null && currentQuestion.opponentCombo != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(DarkScaffoldBg.copy(alpha = 0.85f))
                                .border(1.dp, PokeGold.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "VS",
                                color = PokeGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    if (currentQuestion.opponentCombo != null) {
                        Column(
                            horizontalAlignment = if (currentQuestion.playerCombo != null) Alignment.End else Alignment.Start
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Opponent",
                                    color = InkSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentQuestion.opponentCombo.isUnusedInMainSeries) {
                                    Text(
                                        text = "• Unused",
                                        color = PokeGold,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                TypePill(currentQuestion.opponentCombo.primary)
                                currentQuestion.opponentCombo.secondary?.let { TypePill(it) }
                            }
                        }
                    }

                    if (currentQuestion.neutralCombo != null) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Target Type",
                                    color = InkSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentQuestion.neutralCombo.isUnusedInMainSeries) {
                                    Text(
                                        text = "• Unused",
                                        color = PokeGold,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                TypePill(currentQuestion.neutralCombo.primary)
                                currentQuestion.neutralCombo.secondary?.let { TypePill(it) }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = currentQuestion.questionText,
                    color = InkPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tactile Answer Option Cards (A / B / C)
        val optionLetters = listOf("A", "B", "C", "D")
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            currentQuestion.options.forEachIndexed { idx, optLabel ->
                val isSelected = selectedOptionIndex == idx
                val isCorrect = idx == currentQuestion.correctIndex
                val optTypes = currentQuestion.optionTypes.getOrNull(idx).orEmpty()

                val (bgColor, badgeBg, textColor) = when {
                    feedbackState != null && isCorrect -> Triple(NeonEmerald.copy(alpha = 0.18f), NeonEmerald, Color(0xFF6EE7B7))
                    feedbackState != null && isSelected && !isCorrect -> Triple(Color(0xFFEF4444).copy(alpha = 0.18f), Color(0xFFEF4444), Color(0xFFFCA5A5))
                    else -> Triple(DarkSurfaceCard, SurfaceLevel2, InkPrimary)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(
                            width = if (feedbackState != null && (isCorrect || isSelected)) 1.2.dp else 0.75.dp,
                            color = when {
                                feedbackState != null && isCorrect -> NeonEmerald.copy(alpha = 0.7f)
                                feedbackState != null && isSelected && !isCorrect -> Color(0xFFEF4444).copy(alpha = 0.7f)
                                else -> HairlineSubtle
                            },
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = feedbackState == null) {
                            selectedOptionIndex = idx
                            feedbackState = isCorrect
                            onAnswer(isCorrect)
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .testTag("drill_option_$idx"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = optionLetters.getOrElse(idx) { "${idx + 1}" },
                                color = if (feedbackState != null && (isCorrect || isSelected)) InkObsidian else InkSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (currentQuestion.category == DrillQuestionCategory.ADVANTAGE) {
                            Text(
                                text = optLabel,
                                color = textColor,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            if (optTypes.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    optTypes.forEach { t -> TypePill(t) }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF05070B))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = optLabel.uppercase(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    if (feedbackState != null && isCorrect) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Correct",
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (feedbackState != null && isSelected && !isCorrect) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Incorrect",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (feedbackState != null) {
            val correct = feedbackState!!
            val accent = if (correct) NeonEmerald else Color(0xFFEF4444)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .padding(14.dp)
            ) {
                Text(
                    text = if (correct) "Spot On!" else "Not Quite",
                    color = accent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentQuestion.calculationBreakdown,
                    color = InkPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentQuestion.explanation,
                    color = InkSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { selectPoolPosition(safePoolPos + 1) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = InkObsidian),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text("Next Drill", fontWeight = FontWeight.ExtraBold)
                }

                Button(
                    onClick = { jumpRandomInCategory() },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceLevel2, contentColor = PokeGold),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Random", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

data class TypeLogicGuide(
    val type: PokemonType,
    val archetypeTitle: String,
    val coreConcept: String,
    val offensiveLogic: List<Pair<PokemonType, String>>,
    val defensiveWeakLogic: List<Pair<PokemonType, String>>,
    val defensiveResistLogic: List<String>
)

private val typeLogicMap: Map<PokemonType, TypeLogicGuide> = mapOf(
    PokemonType.NORMAL to TypeLogicGuide(
        type = PokemonType.NORMAL,
        archetypeTitle = "Standard Physical & Biological Baseline",
        coreConcept = "Melambangkan makhluk hidup biasa tanpa manipulasi elemen alam maupun energi supranatural.",
        offensiveLogic = emptyList(),
        defensiveWeakLogic = listOf(
            PokemonType.FIGHTING to "Teknik bela diri terlatih (Fighting) mampu melumpuhkan pertahanan fisik biasa secara telak."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Ghost: Energi arwah/dimensi astral dan tubuh fisik biasa berada di frekuensi yang tidak saling bersentuhan.",
            "0.5x Ditahan oleh Rock & Steel: Pukulan fisik biasa tidak efektif menghancurkan batu keras maupun baja tempa."
        )
    ),
    PokemonType.FIRE to TypeLogicGuide(
        type = PokemonType.FIRE,
        archetypeTitle = "Thermal Combustion & High-Entropy Energy",
        coreConcept = "Energi panas ekstrem yang membakar materi organik, mencairkan pembekuan, dan melunakkan logam.",
        offensiveLogic = listOf(
            PokemonType.GRASS to "Selulosa tumbuhan kering langsung terbakar habis oleh kobaran api.",
            PokemonType.ICE to "Struktur kristal es mencair seketika saat terkena suhu tinggi.",
            PokemonType.BUG to "Eksoskeleton kitin serangga sangat rentan terhadap dehidrasi dan panas ekstrem.",
            PokemonType.STEEL to "Logam baja akan memuai dan meleleh di dalam tungku pembakaran bersuhu tinggi."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.WATER to "Air menyerap panas secara drastis dan memutus suplai oksigen api.",
            PokemonType.GROUND to "Pasir dan tanah menimbun oksigen sehingga mematikan nyala api.",
            PokemonType.ROCK to "Batu vulkanik dan mineral padat tahan panas serta mampu memadamkan bara api."
        ),
        defensiveResistLogic = listOf(
            "Menahan Fire, Grass, Ice, Bug, Steel, dan Fairy berkat pelindung suhu panas tinggi yang menguapkan serangan organik/dingin."
        )
    ),
    PokemonType.WATER to TypeLogicGuide(
        type = PokemonType.WATER,
        archetypeTitle = "Fluid Hydro-Dynamics & Thermal Absorption",
        coreConcept = "Fluida adaptif yang memadamkan panas, mengikis batuan, dan melarutkan mineral tanah.",
        offensiveLogic = listOf(
            PokemonType.FIRE to "Air memutus reaksi oksidasi pembakaran dan menurunkan suhu secara instan.",
            PokemonType.GROUND to "Aliran air deras menyebabkan erosi tanah dan mengubah tanah kering menjadi lumpur.",
            PokemonType.ROCK to "Tekanan hidrolik air mengikis dan memecah struktur batuan mineral."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.ELECTRIC to "Air alami mengandung elektrolit dan mineral terlarut yang menghantarkan arus listrik tegangan tinggi.",
            PokemonType.GRASS to "Sistem akar tumbuhan menyerap air sebagai nutrisi utama pertumbuhan."
        ),
        defensiveResistLogic = listOf(
            "Menahan Fire, Water, Ice, dan Steel karena kapasitas kalor air yang tinggi serta sifat cair yang tidak bisa dipotong logam."
        )
    ),
    PokemonType.GRASS to TypeLogicGuide(
        type = PokemonType.GRASS,
        archetypeTitle = "Botanical Life & Root Absorption",
        coreConcept = "Organisme fotosintesis yang menyerap air serta mineral bumi dan memecah batuan dengan akar.",
        offensiveLogic = listOf(
            PokemonType.WATER to "Tumbuhan menyerap cadangan air hingga kering melalui jaringan kapiler akar.",
            PokemonType.GROUND to "Akar tanaman menembus dan mengisap unsur hara dari lapisan tanah.",
            PokemonType.ROCK to "Pelapukan biologis: akar pohon yang tumbuh mampu membelah batu karang yang keras."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FIRE to "Jaringan tanaman mudah terbakar.",
            PokemonType.ICE to "Suhu beku merusak dinding sel tumbuhan (frostbite).",
            PokemonType.POISON to "Herbisida dan racun kimia mematikan metabolisme flora.",
            PokemonType.FLYING to "Burung mematuk biji-bijian dan daun tanaman dari udara.",
            PokemonType.BUG to "Serangga herbivora memakan dedaunan dan batang tanaman."
        ),
        defensiveResistLogic = listOf(
            "Menahan Water, Electric (kayu/serat organik adalah isolator listrik), Grass, dan Ground."
        )
    ),
    PokemonType.ELECTRIC to TypeLogicGuide(
        type = PokemonType.ELECTRIC,
        archetypeTitle = "High-Voltage Electromagnetic Discharge",
        coreConcept = "Arus elektron berkecepatan tinggi yang menyambar konduktor air dan objek di angkasa.",
        offensiveLogic = listOf(
            PokemonType.WATER to "Air bermuatan ion menjadi konduktor sempurna bagi sengatan listrik.",
            PokemonType.FLYING to "Objek yang terbang tinggi di langit terbuka menjadi sasaran utama sambaran petir tanpa grounding."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.GROUND to "Bumi berfungsi sebagai penetral arus listrik alami (grounding) yang menyerap tegangan ke dalam tanah."
        ),
        defensiveResistLogic = listOf(
            "Menahan Electric, Flying, dan Steel (induksi elektromagnetik pada konduktor logam)."
        )
    ),
    PokemonType.ICE to TypeLogicGuide(
        type = PokemonType.ICE,
        archetypeTitle = "Cryogenic Freezing & Brittle Crystal",
        coreConcept = "Tipe ofensif premier (Glass Cannon) yang membekukan ekosistem udara, tanah, flora, dan reptil naga.",
        offensiveLogic = listOf(
            PokemonType.GRASS to "Membekukan cairan sel tumbuhan hingga mati.",
            PokemonType.GROUND to "Fenomena frost heave: air yang membeku di pori-pori tanah memuai dan meretakkan daratan.",
            PokemonType.FLYING to "Pembekuan sayap dan arus udara dingin menjatuhkan burung dari angkasa.",
            PokemonType.DRAGON to "Naga sebagai reptil mistis berdarah dingin mengalami hipotermia ekstrem pada suhu beku."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FIRE to "Panas mencairkan es dengan cepat.",
            PokemonType.FIGHTING to "Hantaman bela diri terfokus memecahkan balok es yang getas.",
            PokemonType.ROCK to "Hantaman batu padat menghancurkan struktur kristal es.",
            PokemonType.STEEL to "Logam pemecah es (icebreaker) memiliki densitas jauh lebih keras daripada es."
        ),
        defensiveResistLogic = listOf(
            "Secara defensif hanya menahan tipe Ice itu sendiri — menjadikan Ice murni tipe agresif, bukan penahan serangan."
        )
    ),
    PokemonType.FIGHTING to TypeLogicGuide(
        type = PokemonType.FIGHTING,
        archetypeTitle = "Disciplined Martial Arts & Kinetic Impact",
        coreConcept = "Serangan fisik terfokus yang menghancurkan pertahanan keras dan menumbangkan kelicikan.",
        offensiveLogic = listOf(
            PokemonType.NORMAL to "Petarung terlatih dengan mudah mengalahkan kekuatan fisik tanpa teknik.",
            PokemonType.ICE to "Pukulan karate memecahkan balok es.",
            PokemonType.ROCK to "Teknik pukulan terpusat meretakkan batu besar.",
            PokemonType.DARK to "Keadilan dan disiplin ksatria menumpas trik kotor petarung jalanan (Dark).",
            PokemonType.STEEL to "Hantaman kinetik berenergi tinggi membengkokkan pelat baja."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FLYING to "Lawan yang terbang di udara sulit dijangkau oleh petarung jarak dekat.",
            PokemonType.PSYCHIC to "Kekuatan pikiran dan telekinesis mengungguli otot semata (Brain over Brawn).",
            PokemonType.FAIRY to "Sihir suci dan pesona magis melumpuhkan agresivitas fisik kasar."
        ),
        defensiveResistLogic = listOf(
            "Menahan Bug, Rock, dan Dark berkat ketahanan fisik serta fokus mental petarung."
        )
    ),
    PokemonType.POISON to TypeLogicGuide(
        type = PokemonType.POISON,
        archetypeTitle = "Biochemical Toxin & Corrosion",
        coreConcept = "Zat beracun yang merusak jaringan biologis tanaman dan mencemari kemurnian alam.",
        offensiveLogic = listOf(
            PokemonType.GRASS to "Racun kimia dan polusi mematikan jaringan organik tumbuhan.",
            PokemonType.FAIRY to "Polusi dan toksin merusak kemurnian alam tempat makhluk Fairy bergantung."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.GROUND to "Tanah liat dan mineral bumi menyerap serta menetralkan tumpahan racun.",
            PokemonType.PSYCHIC to "Fokus meditasi dan kekuatan mental tingkat tinggi mampu mengendalikan metabolisme terhadap racun."
        ),
        defensiveResistLogic = listOf(
            "Menahan Grass, Fighting, Poison, Bug, dan Fairy; namun 0x tidak mempan terhadap Steel karena baja adalah benda mati tanpa aliran darah."
        )
    ),
    PokemonType.GROUND to TypeLogicGuide(
        type = PokemonType.GROUND,
        archetypeTitle = "Tectonic Force & Subterranean Foundation",
        coreConcept = "Kekuatan gempa tektonik yang meruntuhkan struktur di permukaan bumi dan menyerap listrik.",
        offensiveLogic = listOf(
            PokemonType.FIRE to "Tanah dan pasir memadamkan kobaran api.",
            PokemonType.ELECTRIC to "Bumi menetralkan muatan listrik hingga tuntas.",
            PokemonType.POISON to "Mineral tanah menyerap dan mengubur limbah beracun.",
            PokemonType.ROCK to "Pergeseran lempeng tektonik menghancurkan formasi batuan.",
            PokemonType.STEEL to "Gempa bumi meruntuhkan fondasi bangunan dan konstruksi baja."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.WATER to "Air menghanyutkan dan melunakkan tanah.",
            PokemonType.GRASS to "Akar tumbuhan mengikat dan menyerap nutrisi tanah.",
            PokemonType.ICE to "Es membekukan dan meretakkan permukaan tanah."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Electric (grounding alami) serta menahan Poison dan Rock."
        )
    ),
    PokemonType.FLYING to TypeLogicGuide(
        type = PokemonType.FLYING,
        archetypeTitle = "Aerial Supremacy & High-Altitude Wind",
        coreConcept = "Keunggulan posisi di angkasa yang bebas dari guncangan darat dan menyerang dari atas.",
        offensiveLogic = listOf(
            PokemonType.GRASS to "Burung memakan tanaman dan angin kencang merontokkan dedaunan.",
            PokemonType.FIGHTING to "Serangan menukik dari udara mustahil ditangkis petarung jarak dekat di darat.",
            PokemonType.BUG to "Burung adalah predator alami bagi serangga."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.ELECTRIC to "Target terbuka bagi sambaran petir di langit.",
            PokemonType.ICE to "Suhu dingin membekukan sayap dan menjatuhkan penerbang.",
            PokemonType.ROCK to "Lemparan batu menjatuhkan burung yang sedang terbang ('killing two birds with one stone')."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Ground karena berada di udara di luar jangkauan gempa bumi; menahan Grass, Fighting, dan Bug."
        )
    ),
    PokemonType.PSYCHIC to TypeLogicGuide(
        type = PokemonType.PSYCHIC,
        archetypeTitle = "Cognitive Intellect & Telekinetic Mind",
        coreConcept = "Kekuatan pikiran manusia dan telekinesis yang mengalahkan otot serta racun, namun rentan terhadap fobia dasar manusia.",
        offensiveLogic = listOf(
            PokemonType.FIGHTING to "Akal budi dan telekinesis mengendalikan pergerakan otot petarung (Mind over Matter).",
            PokemonType.POISON to "Kekuatan pikiran dan ilmu pengetahuan menemukan penawar atas racun biologis."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.BUG to "Fobia manusia terhadap serangga merusak konsentrasi pikiran.",
            PokemonType.GHOST to "Ketakutan terhadap hantu/supranatural mengguncang kewarasan mental.",
            PokemonType.DARK to "Ketakutan akan kegelapan dan tipu daya licik mematahkan fokus psikis."
        ),
        defensiveResistLogic = listOf(
            "Menahan Fighting dan Psychic; namun serangan Psychic 0x Immune (tidak mempan) terhadap tipe Dark."
        )
    ),
    PokemonType.BUG to TypeLogicGuide(
        type = PokemonType.BUG,
        archetypeTitle = "Swarm Instinct & Chitinous Predator",
        coreConcept = "Serangga yang memakan tumbuhan dan mengganggu konsentrasi mental maupun tipu muslihat.",
        offensiveLogic = listOf(
            PokemonType.GRASS to "Serangga memakan daun, batang, dan getah tanaman.",
            PokemonType.PSYCHIC to "Serangga memicu fobia yang membuyarkan konsentrasi telekinesis.",
            PokemonType.DARK to "Insting koloni serangga tidak mempan ditipu oleh trik psikologis Dark."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FIRE to "Api membakar tubuh kecil serangga dengan mudah.",
            PokemonType.FLYING to "Burung memangsa serangga dari udara.",
            PokemonType.ROCK to "Batu dengan mudah menggilas cangkang kitin serangga."
        ),
        defensiveResistLogic = listOf(
            "Menahan Grass, Fighting (tubuh kecil & fleksibel sulit dipukul telak), dan Ground (kaki serangga berpijak ringan di atas gempa)."
        )
    ),
    PokemonType.ROCK to TypeLogicGuide(
        type = PokemonType.ROCK,
        archetypeTitle = "Dense Mineral & Crushing Boulder",
        coreConcept = "Batuan padat yang tahan api dan menghantam target rapuh seperti es, burung, dan serangga.",
        offensiveLogic = listOf(
            PokemonType.FIRE to "Batu menimbun dan mematikan nyala api.",
            PokemonType.ICE to "Hantaman batu keras memecahkan es yang rapuh.",
            PokemonType.FLYING to "Proyektil batu menjatuhkan makhluk terbang dari udara.",
            PokemonType.BUG to "Batu besar menggilas eksoskeleton serangga."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.WATER to "Air mengikis batuan melalui erosi.",
            PokemonType.GRASS to "Akar tanaman menembus dan meretakkan celah batu.",
            PokemonType.FIGHTING to "Pukulan bela diri terpusat menghancurkan batu.",
            PokemonType.GROUND to "Gempa bumi meruntuhkan tebing batu.",
            PokemonType.STEEL to "Pahat dan bor baja memotong batuan dengan presisi."
        ),
        defensiveResistLogic = listOf(
            "Menahan Normal, Fire, Poison, dan Flying berkat kekerasan mineralnya."
        )
    ),
    PokemonType.GHOST to TypeLogicGuide(
        type = PokemonType.GHOST,
        archetypeTitle = "Spectral Apparition & Astral Terror",
        coreConcept = "Entitas tak kasatmata yang menembus fisik biasa dan meneror pikiran.",
        offensiveLogic = listOf(
            PokemonType.PSYCHIC to "Teror supranatural menghancurkan ketenangan mental pengguna Psychic.",
            PokemonType.GHOST to "Sesama entitas astral berada pada dimensi yang sama sehingga dapat saling melukai secara fatal."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.GHOST to "Serangan astral mampu menyentuh wujud hantu secara langsung.",
            PokemonType.DARK to "Energi kegelapan dan niat jahat menelan entitas arwah."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Normal & Fighting (tubuh tak berwujud tidak bisa disentuh pukulan biasa), serta menahan Poison dan Bug."
        )
    ),
    PokemonType.DRAGON to TypeLogicGuide(
        type = PokemonType.DRAGON,
        archetypeTitle = "Apex Mythical Elemental Force",
        coreConcept = "Predator puncak mitologi yang menguasai keempat elemen dasar alam (Api, Air, Listrik, Rumput).",
        offensiveLogic = listOf(
            PokemonType.DRAGON to "Kekuatan skala mistis naga hanya dapat ditandingi secara langsung oleh naga lainnya."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.ICE to "Sebagai reptil raksasa, naga sangat rentan terhadap pembekuan suhu ekstrem.",
            PokemonType.DRAGON to "Hantaman energi drakonik menembus sisik naga.",
            PokemonType.FAIRY to "Dalam dongeng kuno, sihir suci bangsa Fairy ditakdirkan menaklukkan naga."
        ),
        defensiveResistLogic = listOf(
            "Menahan keempat elemen dasar alam sekaligus: Fire, Water, Grass, dan Electric."
        )
    ),
    PokemonType.DARK to TypeLogicGuide(
        type = PokemonType.DARK,
        archetypeTitle = "Underhanded Tactics & Pragmatic Ambush",
        coreConcept = "Gaya bertarung oportunis (Aku / Evil) yang mengeksploitasi celah mental dan supranatural.",
        offensiveLogic = listOf(
            PokemonType.PSYCHIC to "Serangan mendadak dan tipu muslihat meruntuhkan fokus intelektual.",
            PokemonType.GHOST to "Energi kegelapan menguasai dan menekan roh astral."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FIGHTING to "Disiplin bela diri murni dan keadilan mengalahkan trik curang.",
            PokemonType.BUG to "Insting serangga tidak terpengaruh intimidasi maupun tipu daya.",
            PokemonType.FAIRY to "Cahaya sihir Fairy mengusir kegelapan."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Psychic (pikiran yang tertutup kelicikan tidak dapat ditembus telepati), serta menahan Ghost dan Dark."
        )
    ),
    PokemonType.STEEL to TypeLogicGuide(
        type = PokemonType.STEEL,
        archetypeTitle = "Tempered Alloy & Ultimate Defensive Bastion",
        coreConcept = "Tipe pertahanan terbaik di seluruh generasi Pokémon dengan jumlah resistensi terbanyak.",
        offensiveLogic = listOf(
            PokemonType.ICE to "Logam baja dengan mudah memecahkan lapisan es.",
            PokemonType.ROCK to "Alat berat dan bor baja menghancurkan batuan mineral.",
            PokemonType.FAIRY to "Dalam cerita rakyat Eropa, besi tempa (Cold Iron) adalah kelemahan mutlak makhluk peri (Fairy)."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.FIRE to "Suhu tungku api melelehkan struktur baja.",
            PokemonType.FIGHTING to "Hantaman kinetik berenergi tinggi membuat perisai baja penyok.",
            PokemonType.GROUND to "Gempa tektonik meruntuhkan struktur logam dari bawah."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Poison, serta menahan 10 tipe sekaligus (11 tipe di Gen 4 HGSS termasuk Ghost & Dark karena perisai baja kuno menangkal kutukan)."
        )
    ),
    PokemonType.FAIRY to TypeLogicGuide(
        type = PokemonType.FAIRY,
        archetypeTitle = "Pure Folklore Magic & Fae Light",
        coreConcept = "Energi magis murni (diperkenalkan di Gen 6+) yang menyeimbangkan dominasi Dragon, Dark, dan Fighting.",
        offensiveLogic = listOf(
            PokemonType.FIGHTING to "Pesona dan sihir membuat kekuatan kasar petarung meleset.",
            PokemonType.DRAGON to "Sihir dongeng menaklukkan amukan naga raksasa.",
            PokemonType.DARK to "Cahaya murni menghapus energi kegelapan."
        ),
        defensiveWeakLogic = listOf(
            PokemonType.POISON to "Polusi dan racun mencemari habitat magis Fairy.",
            PokemonType.STEEL to "Besi dingin (Cold Iron) membakar dan menetralkan sihir peri."
        ),
        defensiveResistLogic = listOf(
            "0x Immune terhadap Dragon, serta menahan Fighting, Bug, dan Dark."
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SingleTypeLogicAnalogiesView(isModern: Boolean) {
    val activeTypes = remember(isModern) { PokemonType.activeTypes(isModern) }
    var selectedType by remember { mutableStateOf(PokemonType.WATER) }

    LaunchedEffect(isModern) {
        if (!isModern && selectedType == PokemonType.FAIRY) {
            selectedType = PokemonType.STEEL
        }
    }

    val guide = typeLogicMap[selectedType] ?: typeLogicMap[PokemonType.WATER]!!

    val deals2xTo = remember(selectedType, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(selectedType, it, isModern) == 2.0f }
    }
    val resists05x = remember(selectedType, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(it, selectedType, isModern) == 0.5f }
    }
    val immuneTo0x = remember(selectedType, isModern) {
        activeTypes.filter { PokemonType.getMultiplier(it, selectedType, isModern) == 0.0f }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // 6×3 Elemental Selector Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "Choose an Element (${activeTypes.size} Types)",
                color = InkSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            val rows = BattleDrillsEngine.GRID_TYPES_ORDER.chunked(6)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowTypes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowTypes.forEach { t ->
                            val isDisabled = !isModern && t == PokemonType.FAIRY
                            val isSel = selectedType == t
                            val tileShape = RoundedCornerShape(10.dp)
                            val labelFontSize = when {
                                t.displayName.length >= 8 -> 7.6.sp
                                t.displayName.length >= 7 -> 8.1.sp
                                else -> 8.6.sp
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(tileShape)
                                    .background(
                                        when {
                                            isDisabled -> Brush.verticalGradient(
                                                listOf(SurfaceLevel2.copy(alpha = 0.3f), SurfaceLevel2.copy(alpha = 0.3f))
                                            )
                                            isSel -> Brush.verticalGradient(
                                                listOf(t.luminousTopColor(), t.deepBottomColor())
                                            )
                                            else -> Brush.verticalGradient(
                                                listOf(t.color.copy(alpha = 0.2f), SurfaceLevel2)
                                            )
                                        }
                                    )
                                    .then(
                                        if (isSel) Modifier.border(1.4.dp, Color.White.copy(alpha = 0.9f), tileShape)
                                        else Modifier.border(0.6.dp, t.color.copy(alpha = if (isDisabled) 0.08f else 0.25f), tileShape)
                                    )
                                    .clickable(enabled = !isDisabled) { selectedType = t },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t.displayName.uppercase(),
                                    color = when {
                                        isDisabled -> InkMuted.copy(alpha = 0.45f)
                                        isSel -> t.adaptiveInkColor()
                                        else -> InkPrimary
                                    },
                                    fontSize = labelFontSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, selectedType.color.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                selectedType.color.copy(alpha = 0.22f),
                                selectedType.color.copy(alpha = 0.04f)
                            )
                        )
                    )
            )
            PokeballWatermark(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 20.dp, y = 20.dp),
                tint = selectedType.color,
                alpha = 0.09f
            )

            Column(modifier = Modifier.padding(16.dp)) {
                // Top Badge Row: [TypePill] on left, [Modern Chart / Gen 4 Chart] on right — ZERO collision!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TypePill(selectedType)

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PokeGold.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isModern) "Modern Chart" else "Gen 4 Chart",
                            color = PokeGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Full-width Archetype Title (never collides or truncates)
                Text(
                    text = guide.archetypeTitle,
                    color = InkPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = guide.coreConcept,
                    color = InkSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // Section 1: Offensive Strength Logic (Clean Left Accent Bar — No Nested Box Fatigue)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Why It Hits Super Effective (2×)",
                    color = PokeGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${deals2xTo.size} Targets",
                    color = InkMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                )
            }

            val activeOffensiveLogic = guide.offensiveLogic.filter { activeTypes.contains(it.first) }
            if (activeOffensiveLogic.isEmpty()) {
                Text(
                    text = "Tipe ${selectedType.displayName} tidak memiliki keunggulan 2× Super Effective terhadap tipe apa pun, melainkan mengandalkan daya rusak netral konsisten.",
                    color = InkSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            } else {
                activeOffensiveLogic.forEach { (targetType, reason) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceLevel2.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(targetType.color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TypePill(targetType)
                            Text(
                                text = reason,
                                color = InkPrimary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Defensive Weakness & Resistance Logic
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceCard)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Why It Takes 2× Damage",
                color = Color(0xFFF87171),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )

            val activeWeakLogic = guide.defensiveWeakLogic.filter { activeTypes.contains(it.first) }
            activeWeakLogic.forEach { (threatType, reason) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TypePill(threatType)
                        Text(
                            text = reason,
                            color = InkPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle, modifier = Modifier.padding(vertical = 2.dp))

            Text(
                text = "Resistances & Immunities (${resists05x.size} Resists / ${immuneTo0x.size} Immune)",
                color = NeonEmerald,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
            )

            if (resists05x.isNotEmpty() || immuneTo0x.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    immuneTo0x.forEach { t -> TypePill(t) }
                    resists05x.forEach { t -> TypePill(t) }
                }
            }

            guide.defensiveResistLogic.forEach { note ->
                Text(
                    text = note,
                    color = InkSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
