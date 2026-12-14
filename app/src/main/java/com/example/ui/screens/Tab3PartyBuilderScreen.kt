package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ai.TacticalCoachAI
import com.example.data.model.*
import com.example.ui.PokemonViewModel
import com.example.ui.components.ElementalRadialGlow
import com.example.ui.components.PokeballWatermark
import com.example.ui.components.TypePill
import com.example.ui.components.adaptiveInkColor
import com.example.ui.components.deepBottomColor
import com.example.ui.components.luminousTopColor
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Tab3PartyBuilderScreen(
    viewModel: PokemonViewModel,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val partySlots by viewModel.partySlots.collectAsState()
    val isModern by viewModel.isModern.collectAsState()
    val aiChatMessages by viewModel.aiChatMessages.collectAsState()

    var showAiChatModal by remember { mutableStateOf(false) }
    var pokemonPickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    // Pair(slot, moveIndex: 1..4 for Moves, 5 for Secret Type)
    var typePickerTarget by remember { mutableStateOf<Pair<PartySlot, Int>?>(null) }

    // Default to 6-Slot Pokéball Party Dock (2x3 Grid) so users never see 6 stacked empty boxes
    var isCompactPartyGrid by remember { mutableStateOf(true) }
    var expandedSlotInCompactMode by remember { mutableStateOf<Int?>(null) }

    var selectedDefenseType by remember { mutableStateOf<PokemonType?>(null) }
    var selectedOffenseType by remember { mutableStateOf<PokemonType?>(null) }

    val pokeMap = viewModel.pokeMap
    val activeTypes = remember(isModern) { PokemonType.activeTypes(isModern) }

    val activeSlotsWithMon = remember(partySlots, pokeMap) {
        partySlots.mapNotNull { slot ->
            slot.pokemonId?.let { id -> pokeMap[id]?.let { mon -> Pair(slot, mon) } }
        }
    }
    val activeMembers = remember(activeSlotsWithMon) {
        activeSlotsWithMon.map { it.second }
    }

    // Panel A: Defensive Profile based on Pokémon body types
    val defensiveProfile = remember(partySlots, isModern) {
        viewModel.calculateTeamDefensiveProfile()
    }
    val stackedWeaknesses = remember(defensiveProfile) {
        defensiveProfile.filter { it.totalWeak >= 3 }
    }
    val dangerThreats = remember(defensiveProfile) {
        defensiveProfile.filter { it.totalWeak > 0 }
            .sortedByDescending { it.weak4xCount * 3 + it.weak2xCount * 2 - (if (it.resistOrImmuneCount > 0) 1 else 0) }
    }
    val shieldTypes = remember(defensiveProfile) {
        defensiveProfile.filter { it.resistOrImmuneCount > 0 }
            .sortedByDescending { it.resistOrImmuneCount }
    }
    val neutralTypes = remember(defensiveProfile) {
        defensiveProfile.filter { it.totalWeak == 0 && it.resistOrImmuneCount == 0 }.map { it.type }
    }

    // Calculate Team Defense Grade
    val defenseGradePair = remember(defensiveProfile, activeMembers.size) {
        if (activeMembers.isEmpty()) {
            Pair("Unrated", InkMuted)
        } else {
            val unshieldedThreats = defensiveProfile.count { it.totalWeak > 0 && it.resistOrImmuneCount == 0 }
            val stackedCount = stackedWeaknesses.size
            when {
                stackedCount == 0 && unshieldedThreats <= 2 -> Pair("Grade S", NeonEmerald)
                stackedCount == 0 && unshieldedThreats <= 5 -> Pair("Grade A", NeonBlue)
                stackedCount <= 1 && unshieldedThreats <= 8 -> Pair("Grade B", NeonAmber)
                stackedCount <= 2 -> Pair("Grade C", Color(0xFFF97316))
                else -> Pair("Grade D", Color(0xFFEF4444))
            }
        }
    }

    // Panel B: True Offensive Coverage from 4 Moves + Secret Type
    val coverageBreakdown = remember(partySlots, isModern) {
        viewModel.calculateDetailedOffensiveCoverage()
    }
    val recommendedMovesForBlindSpots = remember(coverageBreakdown.blindSpots, isModern) {
        TacticalCoachAI.recommendMoveTypesForBlindSpots(coverageBreakdown.blindSpots, isModern)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkScaffoldBg)
    ) {
        // Modern Borderless Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceHeader)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("btn_open_drawer_party")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = InkPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Party Lab",
                            color = InkPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "${activeMembers.size}/6 Ready  •  ${coverageBreakdown.coveredTypes.size}/${activeTypes.size} Types Covered",
                            color = InkSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Tonal View Toggle: 2×3 Dock vs Full List
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (isCompactPartyGrid) SurfaceLevel2 else PokeGold.copy(alpha = 0.16f))
                            .clickable { isCompactPartyGrid = !isCompactPartyGrid }
                            .padding(horizontal = 11.dp)
                            .testTag("toggle_party_compact_grid"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompactPartyGrid) "2×3 Dock" else "Full List",
                            color = if (isCompactPartyGrid) InkPrimary else PokeGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Tactile AI Coach Pill Button
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(listOf(NeonBlue, Color(0xFF0EA5E9)))
                            )
                            .clickable { showAiChatModal = true }
                            .padding(horizontal = 12.dp)
                            .testTag("btn_ai_coach"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = "Open AI Coach",
                                tint = InkObsidian,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Coach",
                                color = InkObsidian,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
        }

        // Scrollable Content: 6-Slot Party Dock + Panel A (Defense) + Panel B (Offense)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 6-SLOT POKÉBALL PARTY DOCK (2×3) OR FULL LIST
            if (isCompactPartyGrid) {
                item {
                    PokeballSixSlotPartyDock(
                        partySlots = partySlots,
                        pokeMap = pokeMap,
                        selectedSlotIndex = expandedSlotInCompactMode,
                        onSelectSlot = { idx ->
                            expandedSlotInCompactMode = if (expandedSlotInCompactMode == idx) null else idx
                        },
                        onPickPokemonForEmpty = { idx ->
                            expandedSlotInCompactMode = idx
                            pokemonPickerSlotIndex = idx
                        }
                    )
                }

                expandedSlotInCompactMode?.let { activeIdx ->
                    val slot = partySlots.getOrNull(activeIdx)
                    if (slot != null) {
                        item(key = "compact_expanded_${slot.slotIndex}") {
                            val mon = slot.pokemonId?.let { pokeMap[it] }
                            PartySlotTacticalCard(
                                slot = slot,
                                pokemon = mon,
                                onToggleShiny = { viewModel.togglePartySlotShiny(slot.slotIndex) },
                                onSelectPokemon = { pokemonPickerSlotIndex = slot.slotIndex },
                                onClearSlot = {
                                    viewModel.assignPokemonToPartySlot(slot.slotIndex, null)
                                },
                                onPickMoveType = { moveIdx -> typePickerTarget = Pair(slot, moveIdx) },
                                onToggleMoveCategory = { moveIdx ->
                                    val updated = when (moveIdx) {
                                        1 -> slot.copy(move1Category = if (slot.move1Category == "Special") "Physical" else "Special")
                                        2 -> slot.copy(move2Category = if (slot.move2Category == "Special") "Physical" else "Special")
                                        3 -> slot.copy(move3Category = if (slot.move3Category == "Special") "Physical" else "Special")
                                        4 -> slot.copy(move4Category = if (slot.move4Category == "Special") "Physical" else "Special")
                                        else -> slot.copy(secretCategory = if (slot.secretCategory == "Special") "Physical" else "Special")
                                    }
                                    viewModel.updatePartySlot(updated)
                                },
                                onOpenDetail = { if (mon != null) viewModel.openDetailModal(mon) }
                            )
                        }
                    }
                }
            } else {
                items(partySlots, key = { it.slotIndex }) { slot ->
                    val mon = slot.pokemonId?.let { pokeMap[it] }
                    PartySlotTacticalCard(
                        slot = slot,
                        pokemon = mon,
                        onToggleShiny = { viewModel.togglePartySlotShiny(slot.slotIndex) },
                        onSelectPokemon = { pokemonPickerSlotIndex = slot.slotIndex },
                        onClearSlot = { viewModel.assignPokemonToPartySlot(slot.slotIndex, null) },
                        onPickMoveType = { moveIdx -> typePickerTarget = Pair(slot, moveIdx) },
                        onToggleMoveCategory = { moveIdx ->
                            val updated = when (moveIdx) {
                                1 -> slot.copy(move1Category = if (slot.move1Category == "Special") "Physical" else "Special")
                                2 -> slot.copy(move2Category = if (slot.move2Category == "Special") "Physical" else "Special")
                                3 -> slot.copy(move3Category = if (slot.move3Category == "Special") "Physical" else "Special")
                                4 -> slot.copy(move4Category = if (slot.move4Category == "Special") "Physical" else "Special")
                                else -> slot.copy(secretCategory = if (slot.secretCategory == "Special") "Physical" else "Special")
                            }
                            viewModel.updatePartySlot(updated)
                        },
                        onOpenDetail = { if (mon != null) viewModel.openDetailModal(mon) }
                    )
                }
            }

            // 2. PANEL A: "HOW YOUR TEAM TAKES DAMAGE" (OPEN TONAL LAYOUT)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DarkSurfaceCard)
                        .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    // Editorial Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NeonBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "How Your Team Takes Damage",
                                    tint = NeonBlue,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "How Your Team Takes Damage",
                                    color = InkPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Defensive weaknesses & resistances by species type",
                                    color = InkSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(defenseGradePair.second.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = defenseGradePair.first,
                                color = defenseGradePair.second,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (stackedWeaknesses.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stacked Weakness (3+ weak): " +
                                        stackedWeaknesses.joinToString { "${it.type.displayName} (${it.totalWeak})" },
                                color = Color(0xFFFECACA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Selected type defensive breakdown
                    selectedDefenseType?.let { inspectedType ->
                        Spacer(modifier = Modifier.height(12.dp))
                        val w4List = activeMembers.filter { mon ->
                            PokemonType.getDefendingMultiplier(inspectedType, mon.primaryType, mon.secondaryType, isModern) >= 4.0f
                        }
                        val w2List = activeMembers.filter { mon ->
                            val mult = PokemonType.getDefendingMultiplier(inspectedType, mon.primaryType, mon.secondaryType, isModern)
                            mult >= 2.0f && mult < 4.0f
                        }
                        val resistList = activeMembers.filter { mon ->
                            val mult = PokemonType.getDefendingMultiplier(inspectedType, mon.primaryType, mon.secondaryType, isModern)
                            mult > 0f && mult < 1.0f
                        }
                        val immuneList = activeMembers.filter { mon ->
                            PokemonType.getDefendingMultiplier(inspectedType, mon.primaryType, mon.secondaryType, isModern) == 0f
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceLevel2)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                    TypePill(inspectedType)
                                    Text(
                                        text = "Impact Breakdown",
                                        color = InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Close",
                                    color = InkMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { selectedDefenseType = null }
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
                            if (w4List.isNotEmpty()) {
                                Text("• 4× Double Weak: ${w4List.joinToString { it.name }}", color = Color(0xFFFCA5A5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            if (w2List.isNotEmpty()) {
                                Text("• 2× Weak: ${w2List.joinToString { it.name }}", color = PokeGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (resistList.isNotEmpty()) {
                                Text("• Resistant (½× / ¼×): ${resistList.joinToString { it.name }}", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (immuneList.isNotEmpty()) {
                                Text("• Immune (0×): ${immuneList.joinToString { it.name }}", color = NeonBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Danger Zones
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF87171)))
                        Text(
                            text = "Danger Zones",
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (activeMembers.isEmpty()) {
                        Text(
                            text = "Tap any slot in your Party Dock above to analyze team weaknesses and resistances.",
                            color = InkMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    } else if (dangerThreats.isEmpty()) {
                        Text(
                            text = "No defensive weaknesses detected.",
                            color = NeonEmerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dangerThreats.forEach { stat ->
                                val isSelected = selectedDefenseType == stat.type
                                val weakMons = activeSlotsWithMon.mapNotNull { (slot, mon) ->
                                    val mult = PokemonType.getDefendingMultiplier(stat.type, mon.primaryType, mon.secondaryType, isModern)
                                    if (mult >= 2.0f) Triple(slot, mon, mult) else null
                                }
                                val isShielded = stat.resistOrImmuneCount > 0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) SurfaceLevel3 else SurfaceLevel2.copy(alpha = 0.72f))
                                        .clickable {
                                            selectedDefenseType = if (isSelected) null else stat.type
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.width(68.dp)) {
                                        TypePill(stat.type)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        weakMons.forEach { (slot, mon, mult) ->
                                            val is4x = mult >= 4.0f
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (is4x) Color(0xFFEF4444).copy(alpha = 0.22f)
                                                        else Color(0xFFF97316).copy(alpha = 0.18f)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                AsyncImage(
                                                    model = mon.spriteUrl(slot.isShiny),
                                                    contentDescription = mon.name,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = if (is4x) "4×" else "2×",
                                                    color = if (is4x) Color(0xFFFCA5A5) else Color(0xFFFDBA74),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isShielded) NeonEmerald.copy(alpha = 0.15f)
                                                else Color(0xFFEF4444).copy(alpha = 0.16f)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (isShielded) "${stat.resistOrImmuneCount} Shield" else "Exposed",
                                            color = if (isShielded) NeonEmerald else Color(0xFFFCA5A5),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Team Shields & Immunities
                    if (shieldTypes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonEmerald))
                            Text(
                                text = "Team Shields & Immunities",
                                color = InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            shieldTypes.forEach { stat ->
                                val isSelected = selectedDefenseType == stat.type
                                val shieldMons = activeSlotsWithMon.mapNotNull { (slot, mon) ->
                                    val mult = PokemonType.getDefendingMultiplier(stat.type, mon.primaryType, mon.secondaryType, isModern)
                                    if (mult < 1.0f) Triple(slot, mon, mult) else null
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) SurfaceLevel3 else SurfaceLevel2.copy(alpha = 0.65f))
                                        .clickable {
                                            selectedDefenseType = if (isSelected) null else stat.type
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.width(68.dp)) {
                                        TypePill(stat.type)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState())
                                            .padding(start = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        shieldMons.forEach { (slot, mon, mult) ->
                                            val badgeTxt = when (mult) {
                                                0f -> "0×"
                                                0.25f -> "¼×"
                                                else -> "½×"
                                            }
                                            val badgeCol = if (mult == 0f) NeonBlue else NeonEmerald
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(badgeCol.copy(alpha = 0.15f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                AsyncImage(
                                                    model = mon.spriteUrl(slot.isShiny),
                                                    contentDescription = mon.name,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = badgeTxt,
                                                    color = badgeCol,
                                                    fontSize = 9.5.sp,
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

                    if (neutralTypes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(InkMuted))
                            Text(
                                text = "Neutral Matchups (1×)",
                                color = InkSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            neutralTypes.forEach { t ->
                                TypePill(t)
                            }
                        }
                    }
                }
            }

            // 3. PANEL B: "WHAT YOUR TEAM CAN HIT HARD" (OFFENSIVE COVERAGE MATRIX)
            item {
                val rawTotalMoves = coverageBreakdown.physicalCount + coverageBreakdown.specialCount
                val hasMoves = rawTotalMoves > 0
                val physRatio = if (hasMoves) coverageBreakdown.physicalCount.toFloat() / rawTotalMoves else 0f
                val physPct = if (hasMoves) (physRatio * 100).toInt() else 0
                val specPct = if (hasMoves) (100 - physPct) else 0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DarkSurfaceCard)
                        .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(PokeGold.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(18.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    drawLine(
                                        color = PokeGold,
                                        start = Offset(w * 0.18f, h * 0.82f),
                                        end = Offset(w * 0.85f, h * 0.15f),
                                        strokeWidth = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = PokeGold,
                                        start = Offset(w * 0.22f, h * 0.56f),
                                        end = Offset(w * 0.44f, h * 0.78f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = PokeGold,
                                        start = Offset(w * 0.82f, h * 0.82f),
                                        end = Offset(w * 0.15f, h * 0.15f),
                                        strokeWidth = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = PokeGold,
                                        start = Offset(w * 0.56f, h * 0.78f),
                                        end = Offset(w * 0.78f, h * 0.56f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "What Your Team Can Hit Hard",
                                    color = InkPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Super-effective move & Secret Type coverage",
                                    color = InkSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NeonEmerald.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${coverageBreakdown.coveredTypes.size}/${activeTypes.size} Hit",
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!hasMoves) {
                        Text(
                            text = "0 Physical  •  0 Special  (Add Pokémon moves to analyze)",
                            color = InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Physical: ${coverageBreakdown.physicalCount} ($physPct%)",
                                color = Color(0xFFFB923C),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Special: ${coverageBreakdown.specialCount} ($specPct%)",
                                color = NeonBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                        ) {
                            if (physRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(physRatio.coerceIn(0.04f, 1f))
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFEA580C), Color(0xFFFB923C))
                                            )
                                        )
                                )
                            }
                            if (physRatio < 1f) {
                                Box(
                                    modifier = Modifier
                                        .weight((1f - physRatio).coerceIn(0.04f, 1f))
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(NeonBlue, Color(0xFF0284C7))
                                            )
                                        )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Uncovered Blind Spots — FlowRow prevents any right-edge badge clipping
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (coverageBreakdown.blindSpots.isEmpty()) NeonEmerald.copy(alpha = 0.12f)
                                else Color(0xFFEF4444).copy(alpha = 0.12f)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (coverageBreakdown.blindSpots.isEmpty()) {
                                "100% Super-Effective Coverage — Zero Blind Spots"
                            } else {
                                "Uncovered Blind Spots (${coverageBreakdown.blindSpots.size} types)"
                            },
                            color = if (coverageBreakdown.blindSpots.isEmpty()) NeonEmerald else Color(0xFFFCA5A5),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (coverageBreakdown.blindSpots.isEmpty()) {
                            Text(
                                text = "Every type in the chart can be hit for 2× Super Effective damage by at least one team member.",
                                color = Color(0xFFD1FAE5),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                coverageBreakdown.blindSpots.forEach { t ->
                                    TypePill(t)
                                }
                            }

                            if (recommendedMovesForBlindSpots.isNotEmpty()) {
                                val recText = recommendedMovesForBlindSpots.joinToString(" or ") { it.displayName }
                                Text(
                                    text = "Tip: Add a $recText move or Secret Type to close these gaps.",
                                    color = PokeGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    selectedOffenseType?.let { inspectedType ->
                        Spacer(modifier = Modifier.height(12.dp))
                        val hittingEntries = mutableListOf<Triple<PartySlot, Pokemon, List<String>>>()
                        activeSlotsWithMon.forEach { (slot, mon) ->
                            val movePairs = buildList {
                                add(Triple("M1", slot.move1Type, slot.move1Category))
                                add(Triple("M2", slot.move2Type, slot.move2Category))
                                add(Triple("M3", slot.move3Type, slot.move3Category))
                                add(Triple("M4", slot.move4Type, slot.move4Category))
                                slot.secretType?.let { st ->
                                    add(Triple("Secret", st, slot.secretCategory))
                                }
                            }
                            val hittingMoves = movePairs.filter { (_, atkType, _) ->
                                PokemonType.getMultiplier(atkType, inspectedType, isModern) >= 2.0f
                            }.map { (slotLbl, atkType, cat) ->
                                "$slotLbl: ${atkType.displayName} ($cat)"
                            }
                            if (hittingMoves.isNotEmpty()) {
                                hittingEntries.add(Triple(slot, mon, hittingMoves))
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceLevel2)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    TypePill(inspectedType)
                                    Text(
                                        text = "Super-Effective Hitters",
                                        color = InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Close",
                                    color = InkMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { selectedOffenseType = null }
                                )
                            }

                            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)

                            if (hittingEntries.isNotEmpty()) {
                                hittingEntries.forEach { (slot, mon, moveDescs) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = mon.spriteUrl(slot.isShiny),
                                            contentDescription = mon.name,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Column {
                                            Text(
                                                text = mon.name,
                                                color = InkPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = moveDescs.joinToString("  •  "),
                                                color = NeonEmerald,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "0/6 Pokémon carry a move or Secret Type that hits ${inspectedType.displayName} for 2×.",
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Coverage Matrix (Clean Tonal 2-Column Tiles)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Coverage Matrix",
                            color = InkPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap type to inspect",
                            color = InkMuted,
                            fontSize = 10.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val covRows = activeTypes.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        covRows.forEach { rTypes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rTypes.forEach { t ->
                                    val memberHits = (coverageBreakdown.typeHitCounts[t] ?: 0).coerceIn(0, 6)
                                    val isSelected = selectedOffenseType == t
                                    val statusColor = when {
                                        memberHits >= 3 -> NeonEmerald
                                        memberHits in 1..2 -> PokeGold
                                        else -> Color(0xFFEF4444)
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) SurfaceLevel3 else SurfaceLevel2.copy(alpha = 0.72f))
                                            .clickable {
                                                selectedOffenseType = if (isSelected) null else t
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TypePill(t)
                                            Text(
                                                text = "$memberHits/6",
                                                color = statusColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            for (seg in 1..6) {
                                                val lit = seg <= memberHits
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (lit) statusColor else DarkScaffoldBg.copy(alpha = 0.65f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(2 - rTypes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Pokémon picker dialog for party slot
    pokemonPickerSlotIndex?.let { targetSlotIdx ->
        var query by remember { mutableStateOf("") }
        var filterT by remember { mutableStateOf<PokemonType?>(null) }

        val filteredMons = remember(query, filterT) {
            viewModel.allPokemonList.filter { mon ->
                val matchQ = query.isBlank() || mon.name.lowercase().contains(query.lowercase()) || mon.id.toString() == query.trim()
                val matchT = filterT == null || mon.primaryType == filterT || mon.secondaryType == filterT
                matchQ && matchT
            }.sortedByDescending { it.bst }
        }

        Dialog(
            onDismissRequest = { pokemonPickerSlotIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { pokemonPickerSlotIndex = null },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.86f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(DarkSurfaceHeader)
                        .clickable(enabled = false) {}
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(SurfaceLevel3)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Choose Pokémon for Slot ${targetSlotIdx + 1}",
                            color = InkPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = { pokemonPickerSlotIndex = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Unclipped centered search pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clip(CircleShape)
                            .background(SurfaceLevel2)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search Pokémon name or #id...",
                                    color = InkMuted,
                                    fontSize = 13.sp
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                cursorBrush = SolidColor(NeonBlue),
                                textStyle = TextStyle(
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = InkSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeTypes.forEach { t ->
                            val isSel = filterT == t
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSel) t.color else SurfaceLevel2)
                                    .clickable { filterT = if (isSel) null else t }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = t.displayName,
                                    color = if (isSel) t.adaptiveInkColor() else InkSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredMons, key = { it.id }) { mon ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DarkSurfaceCard)
                                    .clickable {
                                        viewModel.assignPokemonToPartySlot(targetSlotIdx, mon.id)
                                        pokemonPickerSlotIndex = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ElementalRadialGlow(
                                            primaryColor = mon.primaryType.color,
                                            secondaryColor = mon.secondaryType?.color,
                                            modifier = Modifier.fillMaxSize(),
                                            intensity = 0.25f
                                        )
                                        AsyncImage(
                                            model = mon.spriteUrl(false),
                                            contentDescription = mon.name,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${mon.name} ${mon.formattedShortId()}",
                                            color = InkPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "BST ${mon.bst}  •  Atk ${mon.attack} / SpA ${mon.spAtk}",
                                            color = InkSecondary,
                                            fontSize = 10.5.sp,
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TypePill(mon.primaryType)
                                    mon.secondaryType?.let { TypePill(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Move and Secret Type picker dialog
    typePickerTarget?.let { (targetSlot, moveIndex) ->
        val isSecretPicker = moveIndex == 5
        val titleLabel = if (isSecretPicker) {
            "Secret Type (Hidden Power / Tera)"
        } else {
            "Choose Move #$moveIndex Type"
        }
        Dialog(onDismissRequest = { typePickerTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(DarkSurfaceHeader)
                    .border(0.75.dp, HairlineSubtle, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(titleLabel, color = InkPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = { typePickerTarget = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isSecretPicker) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceLevel2)
                            .clickable {
                                viewModel.updatePartySlot(targetSlot.copy(secretType = null))
                                typePickerTarget = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "None (Disable Secret Type)",
                            color = InkSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val typeRows = activeTypes.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    typeRows.forEach { rTypes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            rTypes.forEach { t ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.verticalGradient(listOf(t.luminousTopColor(), t.deepBottomColor()))
                                        )
                                        .clickable {
                                            val updated = when (moveIndex) {
                                                1 -> targetSlot.copy(move1Type = t)
                                                2 -> targetSlot.copy(move2Type = t)
                                                3 -> targetSlot.copy(move3Type = t)
                                                4 -> targetSlot.copy(move4Type = t)
                                                else -> targetSlot.copy(secretType = t)
                                            }
                                            viewModel.updatePartySlot(updated)
                                            typePickerTarget = null
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.displayName.uppercase(),
                                        color = t.adaptiveInkColor(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            repeat(3 - rTypes.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Tactical Coach chat dialog
    if (showAiChatModal) {
        var chatInput by remember { mutableStateOf("") }

        Dialog(
            onDismissRequest = { showAiChatModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showAiChatModal = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(DarkSurfaceHeader)
                        .clickable(enabled = false) {}
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // Subtle Bottom Sheet Handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(SurfaceLevel3)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Clean Sheet Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(NeonBlue.copy(alpha = 0.25f), PokeIndigoGlow.copy(alpha = 0.28f)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forum,
                                    contentDescription = null,
                                    tint = NeonBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Tactical Coach",
                                    color = InkPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Party analysis • ${activeMembers.size}/6 active slots",
                                    color = NeonBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(onClick = { showAiChatModal = false }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick suggestions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val quickQuestions = listOf(
                            "Cek Blind Spot & Coverage",
                            "Cek Kelemahan Defensif",
                            "Rasio Physical vs Special",
                            "Rekomendasi Roster & Tipe"
                        )
                        quickQuestions.forEach { question ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SurfaceLevel2)
                                    .clickable { viewModel.sendAiCoachMessage(question) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = question,
                                    color = InkPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Chat Stream
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkScaffoldBg)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(aiChatMessages, key = { it.id }) { msg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                            ) {
                                Text(
                                    text = msg.senderLabel,
                                    color = if (msg.isUser) PokeGold else NeonBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 14.dp,
                                                topEnd = 14.dp,
                                                bottomStart = if (msg.isUser) 14.dp else 4.dp,
                                                bottomEnd = if (msg.isUser) 4.dp else 14.dp
                                            )
                                        )
                                        .background(if (msg.isUser) NeonBlue else SurfaceLevel2)
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = msg.message,
                                        color = if (msg.isUser) InkObsidian else InkPrimary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = if (msg.isUser) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (chatInput.isEmpty()) {
                                Text(
                                    text = "Ask about blind spots, weaknesses...",
                                    color = InkMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                singleLine = true,
                                cursorBrush = SolidColor(NeonBlue),
                                textStyle = TextStyle(
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(NeonBlue, Color(0xFF0EA5E9)))
                                )
                                .clickable {
                                    if (chatInput.isNotBlank()) {
                                        viewModel.sendAiCoachMessage(chatInput)
                                        chatInput = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = InkObsidian,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PokeballSixSlotPartyDock(
    partySlots: List<PartySlot>,
    pokeMap: Map<Int, Pokemon>,
    selectedSlotIndex: Int?,
    onSelectSlot: (Int) -> Unit,
    onPickPokemonForEmpty: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkSurfaceCard)
            .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Active Party Dock",
                color = InkPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Tap any slot to configure",
                color = InkMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }

        val rows = partySlots.chunked(3)
        rows.forEach { rowSlots ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowSlots.forEach { slot ->
                    val mon = slot.pokemonId?.let { pokeMap[it] }
                    val isSelected = selectedSlotIndex == slot.slotIndex
                    val accentColor = mon?.primaryType?.color ?: PokeIndigoGlow

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) SurfaceLevel3
                                else if (mon != null) SurfaceLevel2.copy(alpha = 0.9f)
                                else SurfaceLevel2.copy(alpha = 0.55f)
                            )
                            .border(
                                width = if (isSelected) 1.4.dp else 0.6.dp,
                                color = if (isSelected) accentColor else HairlineSubtle,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (mon == null) onPickPokemonForEmpty(slot.slotIndex)
                                else onSelectSlot(slot.slotIndex)
                            }
                    ) {
                        // Subtle geometric Pokéball watermark
                        PokeballWatermark(
                            modifier = Modifier
                                .size(68.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 12.dp, y = 12.dp),
                            tint = if (mon != null) mon.primaryType.color else Color.White,
                            alpha = if (mon != null) 0.08f else 0.045f
                        )

                        if (mon != null) {
                            ElementalRadialGlow(
                                primaryColor = mon.primaryType.color,
                                secondaryColor = mon.secondaryType?.color,
                                modifier = Modifier
                                    .size(70.dp)
                                    .align(Alignment.TopCenter)
                                    .offset(y = 4.dp),
                                intensity = 0.28f
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    AsyncImage(
                                        model = mon.spriteUrl(slot.isShiny),
                                        contentDescription = mon.name,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .align(Alignment.Center)
                                    )
                                    if (slot.isShiny) {
                                        Text(
                                            text = "✦",
                                            color = PokeGold,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        )
                                    }
                                }

                                Text(
                                    text = mon.name,
                                    color = InkPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // 4-Move Elemental Color Dots
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(slot.move1Type, slot.move2Type, slot.move3Type, slot.move4Type).forEach { mType ->
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(mType.color)
                                        )
                                    }
                                    slot.secretType?.let { sType ->
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(sType.color)
                                                .border(1.dp, PokeGold, CircleShape)
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(DarkSurfaceCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Pokémon to Slot ${slot.slotIndex + 1}",
                                        tint = InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Slot ${slot.slotIndex + 1}",
                                    color = InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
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

@Composable
private fun PartySlotTacticalCard(
    slot: PartySlot,
    pokemon: Pokemon?,
    onToggleShiny: () -> Unit,
    onSelectPokemon: () -> Unit,
    onClearSlot: () -> Unit,
    onPickMoveType: (Int) -> Unit,
    onToggleMoveCategory: (Int) -> Unit,
    onOpenDetail: () -> Unit
) {
    val accentColor = pokemon?.primaryType?.color ?: PokeIndigoGlow

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkSurfaceCard)
            .border(
                0.75.dp,
                if (pokemon != null) accentColor.copy(alpha = 0.25f) else HairlineSubtle,
                RoundedCornerShape(20.dp)
            )
    ) {
        if (pokemon != null) {
            PokeballWatermark(
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 20.dp, y = (-16).dp),
                tint = pokemon.primaryType.color,
                alpha = 0.06f
            )
        }

        Column(modifier = Modifier.padding(14.dp)) {
            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Slot ${slot.slotIndex + 1}",
                    color = InkSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pokemon != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (slot.isShiny) PokeGold.copy(alpha = 0.2f) else SurfaceLevel2)
                                .clickable { onToggleShiny() }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("btn_shiny_slot_${slot.slotIndex}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (slot.isShiny) "✦ Shiny" else "Normal",
                                color = if (slot.isShiny) PokeGold else InkSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonBlue.copy(alpha = 0.14f))
                            .clickable { onSelectPokemon() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (pokemon != null) "Swap" else "+ Choose",
                            color = NeonBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (pokemon != null) {
                        IconButton(
                            onClick = onClearSlot,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove Pokémon",
                                tint = InkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (pokemon != null) {
                Spacer(modifier = Modifier.height(8.dp))

                // Pokémon Identity Row with Elemental Radial Glow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceLevel2)
                            .clickable { onOpenDetail() },
                        contentAlignment = Alignment.Center
                    ) {
                        ElementalRadialGlow(
                            primaryColor = pokemon.primaryType.color,
                            secondaryColor = pokemon.secondaryType?.color,
                            modifier = Modifier.fillMaxSize(),
                            intensity = 0.34f
                        )
                        AsyncImage(
                            model = pokemon.spriteUrl(slot.isShiny),
                            contentDescription = pokemon.name,
                            modifier = Modifier.size(50.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pokemon.name,
                                color = InkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onOpenDetail() }
                            )
                            TypePill(pokemon.primaryType)
                            pokemon.secondaryType?.let { TypePill(it) }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "BST ${pokemon.bst}  •  Atk ${pokemon.attack}  •  SpA ${pokemon.spAtk}  •  Spe ${pokemon.speed}",
                            color = InkSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4 Moves Configuration Grid (2×2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoveTypeCategorySlot(
                        label = "M1",
                        resolvedType = slot.move1Type,
                        category = slot.move1Category,
                        onPickType = { onPickMoveType(1) },
                        onToggleCategory = { onToggleMoveCategory(1) },
                        modifier = Modifier.weight(1f)
                    )
                    MoveTypeCategorySlot(
                        label = "M2",
                        resolvedType = slot.move2Type,
                        category = slot.move2Category,
                        onPickType = { onPickMoveType(2) },
                        onToggleCategory = { onToggleMoveCategory(2) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoveTypeCategorySlot(
                        label = "M3",
                        resolvedType = slot.move3Type,
                        category = slot.move3Category,
                        onPickType = { onPickMoveType(3) },
                        onToggleCategory = { onToggleMoveCategory(3) },
                        modifier = Modifier.weight(1f)
                    )
                    MoveTypeCategorySlot(
                        label = "M4",
                        resolvedType = slot.move4Type,
                        category = slot.move4Category,
                        onPickType = { onPickMoveType(4) },
                        onToggleCategory = { onToggleMoveCategory(4) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // 5th Row: Secret Type (Hidden Power / Tera) + [Phys | Spec] Toggle
                SecretTypeCategoryRow(
                    secretType = slot.secretType,
                    category = slot.secretCategory,
                    onPickSecretType = { onPickMoveType(5) },
                    onToggleCategory = { onToggleMoveCategory(5) }
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceLevel2.copy(alpha = 0.65f))
                        .clickable { onSelectPokemon() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Assign Pokémon & Moves",
                        color = InkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MoveTypeCategorySlot(
    label: String,
    resolvedType: PokemonType,
    category: String,
    onPickType: () -> Unit,
    onToggleCategory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpecial = category.equals("Special", ignoreCase = true)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(SurfaceLevel2)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                color = InkMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(resolvedType.luminousTopColor(), resolvedType.deepBottomColor())
                        )
                    )
                    .clickable(onClick = onPickType)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = resolvedType.displayName.uppercase(),
                    color = resolvedType.adaptiveInkColor(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (isSpecial) NeonBlue.copy(alpha = 0.16f) else Color(0xFFFB923C).copy(alpha = 0.16f)
                )
                .clickable(onClick = onToggleCategory)
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (isSpecial) "Spec" else "Phys",
                color = if (isSpecial) NeonBlue else Color(0xFFFB923C),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SecretTypeCategoryRow(
    secretType: PokemonType?,
    category: String,
    onPickSecretType: () -> Unit,
    onToggleCategory: () -> Unit
) {
    val isSpecial = category.equals("Special", ignoreCase = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(SurfaceLevel2)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "✦ Secret Type (HP / Tera)",
                color = PokeGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (secretType != null) Brush.verticalGradient(
                            listOf(secretType.luminousTopColor(), secretType.deepBottomColor())
                        ) else Brush.verticalGradient(listOf(SurfaceLevel3, SurfaceLevel3))
                    )
                    .clickable(onClick = onPickSecretType)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = secretType?.displayName?.uppercase() ?: "NONE",
                    color = secretType?.adaptiveInkColor() ?: InkSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (isSpecial) NeonBlue.copy(alpha = 0.16f) else Color(0xFFFB923C).copy(alpha = 0.16f)
                )
                .clickable(onClick = onToggleCategory)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (isSpecial) "Spec" else "Phys",
                color = if (isSpecial) NeonBlue else Color(0xFFFB923C),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
