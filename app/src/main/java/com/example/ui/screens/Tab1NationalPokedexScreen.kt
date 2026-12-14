package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.data.repository.PokemonDatabase
import com.example.ui.PokedexPageMode
import com.example.ui.PokemonViewModel
import com.example.ui.ProfileBadgeSettings
import com.example.ui.RatingFilterOption
import com.example.ui.RegionalFilter
import com.example.ui.components.ElementalRadialGlow
import com.example.ui.components.PokeballWatermark
import com.example.ui.components.PokemonCard
import com.example.ui.components.TypePill
import com.example.ui.components.adaptiveInkColor
import com.example.ui.theme.*

@Composable
fun Tab1NationalPokedexScreen(
    viewModel: PokemonViewModel,
    onOpenDrawer: () -> Unit = {},
    onOpenVersusCompare: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ratings by viewModel.ratings.collectAsState()
    val tracker by viewModel.tracker.collectAsState()
    val partySlots by viewModel.partySlots.collectAsState()
    val isShiny by viewModel.isShinyGlobal.collectAsState()
    val regionalFilter by viewModel.regionalFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val typeFilter by viewModel.typeFilter.collectAsState()
    val typeEra by viewModel.typeEra.collectAsState()
    val ratingFilter by viewModel.ratingFilter.collectAsState()
    val isSingleDexView by viewModel.isSingleDexView.collectAsState()
    val pageMode by viewModel.pokedexPageMode.collectAsState()
    val badgeSettings by viewModel.profileBadgeSettings.collectAsState()
    val preferredStages by viewModel.preferredStages.collectAsState()
    val preferredShinyIds by viewModel.preferredShinyIds.collectAsState()

    var showDsMenu by remember { mutableStateOf(false) }
    var showDexMenu by remember { mutableStateOf(false) }
    var showGensMenu by remember { mutableStateOf(false) }
    var showTypesMenu by remember { mutableStateOf(false) }
    var showRatingBatchMenu by remember { mutableStateOf(false) }
    var trackerFilterMode by remember { mutableStateOf(TrackerFilterMode.ALL) }
    var gridColumns by remember { mutableIntStateOf(2) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val isEvolutionFamilyMode = !isSingleDexView

    val partyIds = remember(partySlots) {
        partySlots.mapNotNull { it.pokemonId }.toSet()
    }

    // Helper for active Dex number display
    fun getActiveDexNumber(mon: Pokemon, filter: RegionalFilter): Int {
        return when (filter) {
            RegionalFilter.HGSS_JOHTO -> mon.johtoDexNo ?: mon.id
            RegionalFilter.XY_KALOS -> mon.kalosDexNo ?: mon.id
            RegionalFilter.PLA_HISUI -> mon.hisuiDexNo ?: mon.id
            else -> mon.id
        }
    }

    fun formatActiveDexNumber(mon: Pokemon, filter: RegionalFilter): String {
        return when (filter) {
            RegionalFilter.HGSS_JOHTO -> String.format("#%03d", mon.johtoDexNo ?: mon.id)
            RegionalFilter.XY_KALOS -> String.format("#%03d", mon.kalosDexNo ?: mon.id)
            RegionalFilter.PLA_HISUI -> String.format("#%03d", mon.hisuiDexNo ?: mon.id)
            else -> mon.formattedId()
        }
    }

    // 1. Base pool filtered by Dex / Generation
    val baseDexPool = remember(regionalFilter) {
        val raw = when (regionalFilter) {
            RegionalFilter.ALL -> viewModel.allPokemonList
            RegionalFilter.HGSS_JOHTO -> viewModel.allPokemonList.filter { it.johtoDexNo != null }
            RegionalFilter.XY_KALOS -> viewModel.allPokemonList.filter { it.kalosDexNo != null }
            RegionalFilter.PLA_HISUI -> viewModel.allPokemonList.filter { it.hisuiDexNo != null }
            RegionalFilter.GEN_1 -> viewModel.allPokemonList.filter { it.generation == 1 }
            RegionalFilter.GEN_2 -> viewModel.allPokemonList.filter { it.generation == 2 }
            RegionalFilter.GEN_3 -> viewModel.allPokemonList.filter { it.generation == 3 }
            RegionalFilter.GEN_4 -> viewModel.allPokemonList.filter { it.generation == 4 }
            RegionalFilter.GEN_5 -> viewModel.allPokemonList.filter { it.generation == 5 }
            RegionalFilter.GEN_6 -> viewModel.allPokemonList.filter { it.generation == 6 }
            RegionalFilter.GEN_7 -> viewModel.allPokemonList.filter { it.generation == 7 }
            RegionalFilter.GEN_8 -> viewModel.allPokemonList.filter { it.generation == 8 }
            RegionalFilter.GEN_9 -> viewModel.allPokemonList.filter { it.generation == 9 }
        }
        raw.sortedBy { getActiveDexNumber(it, regionalFilter) }
    }

    val familyMembersMap = remember { PokemonDatabase.familyMembersByFamilyId }

    // 2. Filter base pool by Type, Era auto-sync, Rating Filter, Search Query, and Family Grouping
    val displayedEntries = remember(
        baseDexPool,
        regionalFilter,
        searchQuery,
        typeFilter,
        typeEra,
        ratingFilter,
        isEvolutionFamilyMode,
        preferredStages,
        ratings,
        tracker,
        pageMode,
        trackerFilterMode
    ) {
        val poolIds = baseDexPool.map { it.id }.toHashSet()

        val entries: List<Pair<Pokemon, List<Pokemon>>> = if (isEvolutionFamilyMode) {
            val seenFamilies = HashSet<String>()
            val grouped = ArrayList<Pair<Pokemon, List<Pokemon>>>()
            for (mon in baseDexPool) {
                if (seenFamilies.add(mon.familyId)) {
                    val allStages = familyMembersMap[mon.familyId] ?: listOf(mon)
                    val stagesInDex = allStages.filter { poolIds.contains(it.id) }.ifEmpty { allStages }
                    val prefId = preferredStages[mon.familyId]
                    val activeMon = when {
                        prefId != null -> stagesInDex.firstOrNull { it.id == prefId } ?: stagesInDex.last()
                        typeFilter != null -> stagesInDex.lastOrNull { stage ->
                            val (p, s) = stage.effectiveTypes(typeEra)
                            p == typeFilter || s == typeFilter
                        } ?: stagesInDex.last()
                        else -> stagesInDex.last()
                    }
                    grouped.add(activeMon to stagesInDex)
                }
            }
            grouped
        } else {
            baseDexPool.map { mon ->
                val stages = familyMembersMap[mon.familyId] ?: listOf(mon)
                mon to stages
            }
        }

        var filtered = entries

        // Filter by Element Type (using era-effective types!)
        if (typeFilter != null) {
            filtered = filtered.filter { (mon, stages) ->
                if (isEvolutionFamilyMode) {
                    stages.any { stage ->
                        val (p, s) = stage.effectiveTypes(typeEra)
                        p == typeFilter || s == typeFilter
                    }
                } else {
                    val (p, s) = mon.effectiveTypes(typeEra)
                    p == typeFilter || s == typeFilter
                }
            }
        }

        // Filter by Rating Option
        if (ratingFilter != RatingFilterOption.ALL) {
            filtered = filtered.filter { (mon, _) ->
                val r = ratings[mon.id]
                when (ratingFilter) {
                    RatingFilterOption.ALL -> true
                    RatingFilterOption.ALL_LIKED -> r?.status == RatingStatus.LIKE
                    RatingFilterOption.LIKED_ICON -> r?.status == RatingStatus.LIKE && r.tags.contains(RatingTag.ICON)
                    RatingFilterOption.LIKED_DESIGN -> r?.status == RatingStatus.LIKE && r.tags.contains(RatingTag.DESIGN)
                    RatingFilterOption.LIKED_PARTY -> r?.status == RatingStatus.LIKE && r.tags.contains(RatingTag.PARTY)
                    RatingFilterOption.DISLIKED_ONLY -> r?.status == RatingStatus.DISLIKE
                    RatingFilterOption.UNRATED_ONLY -> r == null || r.status == RatingStatus.UNRATED
                }
            }
        }

        // Filter in Catch 'Em All Tracker mode
        if (pageMode == PokedexPageMode.CATCH_EM_ALL_TRACKER && trackerFilterMode != TrackerFilterMode.ALL) {
            filtered = filtered.filter { (mon, _) ->
                val s = tracker[mon.id]?.status ?: TrackerStatus.UNSEEN
                when (trackerFilterMode) {
                    TrackerFilterMode.ALL -> true
                    TrackerFilterMode.CAUGHT -> s == TrackerStatus.CAUGHT
                    TrackerFilterMode.SEEN_ONLY -> s == TrackerStatus.SEEN
                    TrackerFilterMode.UNCAUGHT -> s != TrackerStatus.CAUGHT
                    TrackerFilterMode.UNSEEN -> s == TrackerStatus.UNSEEN
                }
            }
        }

        // Search Query
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            filtered = filtered.filter { (mon, stages) ->
                val dexStr = getActiveDexNumber(mon, regionalFilter).toString()
                mon.name.lowercase().contains(q) ||
                        mon.id.toString() == q ||
                        dexStr == q ||
                        mon.formattedId().lowercase().contains(q) ||
                        (isEvolutionFamilyMode && stages.any { it.name.lowercase().contains(q) })
            }
        }

        filtered
    }

    // Stats for Love 'Em All Picker mode
    val likedCount = remember(ratings, baseDexPool) {
        baseDexPool.count { ratings[it.id]?.status == RatingStatus.LIKE }
    }
    val dislikeCount = remember(ratings, baseDexPool) {
        baseDexPool.count { ratings[it.id]?.status == RatingStatus.DISLIKE }
    }
    val totalRated = likedCount + dislikeCount
    val likedPct = if (totalRated > 0) (likedCount * 100) / totalRated else 0
    val dislikePct = if (totalRated > 0) 100 - likedPct else 0
    val likeFraction = if (totalRated > 0) likedCount.toFloat() / totalRated else 0.5f

    // Stats for Catch 'Em All Tracker mode
    val totalInDex = baseDexPool.size
    val caughtCount = remember(tracker, baseDexPool) {
        baseDexPool.count { (tracker[it.id]?.status ?: TrackerStatus.UNSEEN) == TrackerStatus.CAUGHT }
    }
    val seenTotalCount = remember(tracker, baseDexPool) {
        baseDexPool.count {
            val s = tracker[it.id]?.status ?: TrackerStatus.UNSEEN
            s == TrackerStatus.SEEN || s == TrackerStatus.CAUGHT
        }
    }
    val uncaughtCount = totalInDex - caughtCount
    val caughtPct = if (totalInDex > 0) (caughtCount * 100) / totalInDex else 0
    val seenPct = if (totalInDex > 0) (seenTotalCount * 100) / totalInDex else 0
    val uncaughtPct = if (totalInDex > 0) (uncaughtCount * 100) / totalInDex else 100

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF10182B), DarkScaffoldBg, DarkScaffoldBg)
                )
            )
    ) {
        // CLEAN BORDERLESS POKÉMON HOME HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceHeader)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ROW 1: Borderless Hamburger · Segmented [Picker | Tracker] · Borderless Actions (✦ ↑ ↺ ⇄ DS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOpenDrawer() }
                        .testTag("btn_open_drawer_pokedex"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open Navigation Menu",
                        tint = InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Segmented Pill Switcher: Picker | Tracker (Warm Gold/Coral & Emerald Gradients, Zero Border)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(DarkSurfaceCard)
                        .padding(3.dp)
                ) {
                    PokedexPageMode.entries.forEach { mode ->
                        val isSelected = pageMode == mode
                        val activeBrush = if (mode == PokedexPageMode.LOVE_EM_ALL_PICKER) {
                            Brush.horizontalGradient(listOf(PokeGold, PokeCoral))
                        } else {
                            Brush.horizontalGradient(listOf(NeonEmerald, Color(0xFF059669)))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) Modifier.background(activeBrush)
                                    else Modifier.background(Color.Transparent)
                                )
                                .clickable { viewModel.setPokedexPageMode(mode) }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == PokedexPageMode.LOVE_EM_ALL_PICKER) "Picker" else "Tracker",
                                color = if (isSelected) InkObsidian else InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Borderless Action Icons: ✦ Shiny · ↑ Family · ↺ History · ⇄ 1v1 · DS
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isShiny) NeonAmber.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { viewModel.toggleShinyGlobal() }
                        .testTag("btn_shiny_global_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✦",
                        color = if (isShiny) NeonAmber else InkSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isEvolutionFamilyMode) NeonBlue.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { viewModel.toggleSingleDexView() }
                        .testTag("btn_family_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↑",
                        color = if (isEvolutionFamilyMode) NeonBlue else InkSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.openRecentModal(true) }
                        .testTag("btn_history_modal"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Rating History",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(NeonBlue.copy(alpha = 0.14f))
                        .clickable { onOpenVersusCompare() }
                        .testTag("btn_quick_versus_pokedex"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CompareArrows,
                        contentDescription = "Versus Compare Lab",
                        tint = NeonBlue,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceLevel2)
                            .clickable { showDsMenu = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("pokedex_ds_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Display Settings",
                            tint = NeonBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "DS",
                            color = InkPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    DropdownMenu(
                        expanded = showDsMenu,
                        onDismissRequest = { showDsMenu = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        Text(
                            text = "Display Settings",
                            color = NeonBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        HorizontalDivider(color = HairlineSubtle)
                        BadgeToggleMenuItem(
                            label = "BST (Base Stat Total)",
                            checked = badgeSettings.showBst,
                            onToggle = {
                                viewModel.updateProfileBadgeSettings(
                                    badgeSettings.copy(showBst = !badgeSettings.showBst)
                                )
                            }
                        )
                        BadgeToggleMenuItem(
                            label = "Tier Rating (S..F)",
                            checked = badgeSettings.showTierRating,
                            onToggle = {
                                viewModel.updateProfileBadgeSettings(
                                    badgeSettings.copy(showTierRating = !badgeSettings.showTierRating)
                                )
                            }
                        )
                        BadgeToggleMenuItem(
                            label = "Legendary & Mythical",
                            checked = badgeSettings.showLegendaryMythical,
                            onToggle = {
                                viewModel.updateProfileBadgeSettings(
                                    badgeSettings.copy(showLegendaryMythical = !badgeSettings.showLegendaryMythical)
                                )
                            }
                        )
                        BadgeToggleMenuItem(
                            label = "Noob Trap Warning",
                            checked = badgeSettings.showNoobTrap,
                            onToggle = {
                                viewModel.updateProfileBadgeSettings(
                                    badgeSettings.copy(showNoobTrap = !badgeSettings.showNoobTrap)
                                )
                            }
                        )
                        BadgeToggleMenuItem(
                            label = "Singular (∅ No Evo)",
                            checked = badgeSettings.showSingularNoEvo,
                            onToggle = {
                                viewModel.updateProfileBadgeSettings(
                                    badgeSettings.copy(showSingularNoEvo = !badgeSettings.showSingularNoEvo)
                                )
                            }
                        )
                    }
                }
            }

            // ROW 2: Soft Tonal Filter Strip (Pokédex · Gens · Types · ❖) — Zero Clashing Borders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Pokédex Filter Pill
                Box(modifier = Modifier.weight(1.25f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceLevel2)
                            .clickable { showDexMenu = true }
                            .padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${regionalFilter.label} (${regionalFilter.count})",
                            color = InkPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select Dex",
                            tint = InkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showDexMenu,
                        onDismissRequest = { showDexMenu = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        RegionalFilter.entries.forEach { rf ->
                            val isSel = regionalFilter == rf
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rf.label,
                                            color = if (isSel) NeonBlue else InkPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "${rf.count}",
                                            color = if (isSel) NeonAmber else InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                onClick = {
                                    viewModel.setRegionalFilter(rf)
                                    showDexMenu = false
                                }
                            )
                        }
                    }
                }

                // 2. Generation Era Pill
                Box(modifier = Modifier.weight(1.1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceLevel2)
                            .clickable { showGensMenu = true }
                            .padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = typeEra.shortLabel,
                            color = NeonAmber,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select Generation",
                            tint = NeonAmber.copy(alpha = 0.8f),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showGensMenu,
                        onDismissRequest = { showGensMenu = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        Text(
                            text = "Generation Era",
                            color = NeonAmber,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        TypeEra.entries.filter { it != TypeEra.ALL_TYPES }.forEach { era ->
                            val isSelEra = typeEra == era
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = era.label,
                                        color = if (isSelEra) NeonAmber else InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelEra) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    viewModel.setTypeEra(era)
                                    showGensMenu = false
                                }
                            )
                        }
                    }
                }

                // 3. Element Type Pill
                Box(modifier = Modifier.weight(1.05f)) {
                    val activeType = typeFilter
                    val typeDisplayLabel = activeType?.displayName ?: "All Types"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(activeType?.color ?: SurfaceLevel2)
                            .clickable { showTypesMenu = true }
                            .padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = typeDisplayLabel,
                            color = activeType?.adaptiveInkColor() ?: InkPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select Type",
                            tint = activeType?.adaptiveInkColor() ?: InkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showTypesMenu,
                        onDismissRequest = { showTypesMenu = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        Text(
                            text = "Element Type",
                            color = NeonBlue,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "All Elements",
                                    color = if (typeFilter == null) NeonBlue else InkPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                viewModel.setTypeFilter(null)
                                showTypesMenu = false
                            }
                        )

                        val availableTypes = when (typeEra) {
                            TypeEra.GEN_1_15 -> PokemonType.entries.filter { it != PokemonType.DARK && it != PokemonType.STEEL && it != PokemonType.FAIRY }
                            TypeEra.GEN_2_5_17 -> PokemonType.entries.filter { it != PokemonType.FAIRY }
                            else -> PokemonType.entries
                        }

                        availableTypes.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TypePill(t)
                                        Text(t.displayName, color = InkPrimary, fontSize = 12.sp)
                                    }
                                },
                                onClick = {
                                    viewModel.setTypeFilter(t)
                                    showTypesMenu = false
                                }
                            )
                        }
                    }
                }

                // 4. Rating Filter Pill (❖) in Picker Mode
                if (pageMode == PokedexPageMode.LOVE_EM_ALL_PICKER) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (ratingFilter != RatingFilterOption.ALL) NeonAmber.copy(alpha = 0.22f) else SurfaceLevel2
                                )
                                .clickable { showRatingBatchMenu = true }
                                .testTag("btn_rating_batch_menu"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "❖",
                                color = if (ratingFilter != RatingFilterOption.ALL) NeonAmber else InkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        DropdownMenu(
                            expanded = showRatingBatchMenu,
                            onDismissRequest = { showRatingBatchMenu = false },
                            modifier = Modifier.background(DarkSurfaceCard)
                        ) {
                            Text(
                                text = "Rating Filter",
                                color = NeonAmber,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            RatingFilterOption.entries.forEach { opt ->
                                val isSel = ratingFilter == opt
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = opt.label,
                                            color = if (isSel) NeonAmber else InkPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        viewModel.setRatingFilter(opt)
                                        showRatingBatchMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ROW 3: Modern 44dp Pill Search Bar + Minimal [1 2 3 4 5] Density Segmented Control
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceLevel2)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search Pokémon or #id...",
                                    color = InkMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = InkPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(NeonBlue),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Grid column density selector (1-5)
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DarkSurfaceCard)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    (1..5).forEach { col ->
                        val isSel = gridColumns == col
                        Box(
                            modifier = Modifier
                                .size(width = 21.dp, height = 34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel) NeonBlue else Color.Transparent)
                                .clickable { gridColumns = col },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$col",
                                color = if (isSel) InkObsidian else InkMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // SLIM TELEMETRY STRIP (Zero Heavy Boxes)
            if (pageMode == PokedexPageMode.LOVE_EM_ALL_PICKER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbUp,
                                contentDescription = "Liked",
                                tint = PokeCoral,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$likedPct%",
                                color = PokeCoral,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(78.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = likeFraction.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(PokeCoral, PokeGold)))
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbDown,
                                contentDescription = "Disliked",
                                tint = InkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$dislikePct%",
                                color = InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
                            )
                        }
                    }

                    Text(
                        text = if (isEvolutionFamilyMode) "${displayedEntries.size} Families" else "${displayedEntries.size} Pokémon",
                        color = InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                // TRACKER SUMMARY STRIP + STATUS FILTER PILLS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UnifiedTrackerSummaryCard(
                        title = "Caught",
                        countText = "$caughtCount/$totalInDex",
                        percentText = "$caughtPct%",
                        progress = if (totalInDex > 0) caughtCount.toFloat() / totalInDex else 0f,
                        accentColor = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    UnifiedTrackerSummaryCard(
                        title = "Seen",
                        countText = "$seenTotalCount/$totalInDex",
                        percentText = "$seenPct%",
                        progress = if (totalInDex > 0) seenTotalCount.toFloat() / totalInDex else 0f,
                        accentColor = NeonBlue,
                        modifier = Modifier.weight(1f)
                    )
                    UnifiedTrackerSummaryCard(
                        title = "Uncaught",
                        countText = "$uncaughtCount/$totalInDex",
                        percentText = "$uncaughtPct%",
                        progress = if (totalInDex > 0) uncaughtCount.toFloat() / totalInDex else 1f,
                        accentColor = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackerFilterMode.entries.forEach { mode ->
                        val isSel = trackerFilterMode == mode
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSel) NeonBlue else SurfaceLevel2)
                                .clickable { trackerFilterMode = mode }
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mode.label,
                                color = if (isSel) InkObsidian else InkSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // MAIN POKÉDEX GRID WITH PINCH-TO-ZOOM GESTURE (1 to 5 columns per row)
        val gridSpacing = when {
            gridColumns >= 4 -> 6.dp
            gridColumns == 3 -> 8.dp
            else -> 10.dp
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        zoomScale *= zoom
                        if (zoomScale > 1.25f) {
                            if (gridColumns > 1) {
                                gridColumns--
                            }
                            zoomScale = 1.0f
                        } else if (zoomScale < 0.75f) {
                            if (gridColumns < 5) {
                                gridColumns++
                            }
                            zoomScale = 1.0f
                        }
                    }
                }
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (gridColumns >= 4) 8.dp else 10.dp)
                    .testTag("pokemon_grid"),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(gridSpacing),
                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
            ) {
                items(
                    items = displayedEntries,
                    key = { (mon, _) ->
                        if (isEvolutionFamilyMode) "fam_${mon.familyId}" else "mon_${mon.id}"
                    }
                ) { (pokemon, familyStages) ->
                    val rating = ratings[pokemon.id]
                    val dexNumberStr = formatActiveDexNumber(pokemon, regionalFilter)
                    val stagesForCard = if (isEvolutionFamilyMode && familyStages.size > 1) familyStages else emptyList()
                    val isMonShiny = isShiny || preferredShinyIds.contains(pokemon.id)

                    if (pageMode == PokedexPageMode.LOVE_EM_ALL_PICKER) {
                        PokemonCard(
                            pokemon = pokemon,
                            rating = rating,
                            isPartyMember = partyIds.contains(pokemon.id),
                            isShiny = isMonShiny,
                            displayDexNumber = dexNumberStr,
                            badgeSettings = badgeSettings,
                            isFamilyMode = isEvolutionFamilyMode,
                            familyStages = stagesForCard,
                            typeEra = typeEra,
                            gridColumns = gridColumns,
                            onSelectStage = { stageMon ->
                                viewModel.setPreferredStage(stageMon.familyId, stageMon.id)
                            },
                            onToggleTag = { tag ->
                                viewModel.toggleRatingTag(pokemon.id, tag)
                            },
                            onDislike = {
                                viewModel.markDislike(pokemon.id)
                            },
                            onUndo = {
                                viewModel.resetRating(pokemon.id)
                            },
                            onOpenDetail = {
                                viewModel.openDetailModal(pokemon)
                            },
                            onSetTier = { tier ->
                                viewModel.setCustomTier(pokemon.id, tier)
                            }
                        )
                    } else {
                        val status = tracker[pokemon.id]?.status ?: TrackerStatus.UNSEEN
                        UnifiedTrackerPokemonCard(
                            pokemon = pokemon,
                            rating = rating,
                            status = status,
                            displayDexNumber = dexNumberStr,
                            isShiny = isMonShiny,
                            badgeSettings = badgeSettings,
                            isFamilyMode = isEvolutionFamilyMode,
                            familyStages = stagesForCard,
                            typeEra = typeEra,
                            gridColumns = gridColumns,
                            onSelectStage = { stageMon ->
                                viewModel.setPreferredStage(stageMon.familyId, stageMon.id)
                            },
                            onSetStatus = { newStatus ->
                                viewModel.setTrackerStatus(pokemon.id, newStatus)
                            },
                            onSetTier = { tier ->
                                viewModel.setCustomTier(pokemon.id, tier)
                            },
                            onOpenDetail = {
                                viewModel.openDetailModal(pokemon)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeToggleMenuItem(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (checked) NeonBlue else Color(0xFF1E293B))
                        .border(1.dp, if (checked) NeonBlue else Color(0xFF475569), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF0B0F19),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        },
        onClick = onToggle
    )
}

@Composable
private fun UnifiedTrackerPokemonCard(
    pokemon: Pokemon,
    rating: PokemonRating?,
    status: TrackerStatus,
    displayDexNumber: String,
    isShiny: Boolean,
    badgeSettings: ProfileBadgeSettings,
    isFamilyMode: Boolean,
    familyStages: List<Pokemon>,
    typeEra: TypeEra,
    gridColumns: Int,
    onSelectStage: (Pokemon) -> Unit,
    onSetStatus: (TrackerStatus) -> Unit,
    onSetTier: (Tier?) -> Unit,
    onOpenDetail: () -> Unit
) {
    var showTierMenu by remember { mutableStateOf(false) }
    val isUnseen = status == TrackerStatus.UNSEEN
    val activeTier = rating?.customTier ?: pokemon.defaultTier
    val tierSingleLetter = if (activeTier == Tier.TRAP) "F" else activeTier.label
    val (effPrim, effSec) = pokemon.effectiveTypes(typeEra)

    val solidTierBg = when (activeTier) {
        Tier.S -> Color(0xFF7C3AED)
        Tier.A -> Color(0xFFEA580C)
        Tier.B -> Color(0xFFD97706)
        Tier.C -> Color(0xFF059669)
        Tier.D -> Color(0xFF2563EB)
        Tier.F -> Color(0xFF475569)
        Tier.TRAP -> Color(0xFFDC2626)
    }

    val cardBorder = when (status) {
        TrackerStatus.CAUGHT -> Color(0xFF10B981).copy(alpha = 0.7f)
        TrackerStatus.SEEN -> Color(0xFF38BDF8).copy(alpha = 0.6f)
        TrackerStatus.UNSEEN -> DarkCardBorder
    }

    val isMicroGrid = gridColumns >= 4
    val isThreeCol = gridColumns == 3
    val isCompactButtons = gridColumns >= 3

    val shortDexStr = remember(displayDexNumber, gridColumns) {
        if (gridColumns >= 3 && displayDexNumber.startsWith("#0") && displayDexNumber.length == 5) {
            "#" + displayDexNumber.substring(2)
        } else {
            displayDexNumber
        }
    }

    val spriteBoxHeight = when (gridColumns) {
        1 -> 136.dp
        2 -> 118.dp
        3 -> 80.dp
        4 -> 56.dp
        else -> 44.dp
    }

    val cardShape = RoundedCornerShape(if (isMicroGrid) 12.dp else 18.dp)
    val surfaceTop = when (status) {
        TrackerStatus.CAUGHT -> lerp(DarkSurfaceCard, NeonEmerald, 0.14f)
        TrackerStatus.SEEN -> lerp(DarkSurfaceCard, NeonBlue, 0.12f)
        TrackerStatus.UNSEEN -> DarkSurfaceCard
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(0.75.dp, if (isUnseen) HairlineSubtle else cardBorder.copy(alpha = 0.45f), cardShape)
            .testTag("tracker_card_${pokemon.id}"),
        shape = cardShape,
        color = Color.Transparent,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(surfaceTop, DarkSurfaceCard)))
        ) {
            PokeballWatermark(
                modifier = Modifier
                    .size(if (isMicroGrid) 48.dp else 104.dp)
                    .align(Alignment.Center),
                tint = Color.White,
                alpha = 0.045f
            )
            if (!isUnseen) {
                ElementalRadialGlow(
                    primaryColor = effPrim.color,
                    secondaryColor = effSec?.color,
                    modifier = Modifier.matchParentSize(),
                    intensity = 0.22f
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isMicroGrid) 5.dp else 9.dp, vertical = if (isMicroGrid) 5.dp else 9.dp)
            ) {
            // Top Row: Dex No + BST + Solid Single-letter Tier (No collision!)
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
                        isMicroGrid -> {
                            Text(
                                text = shortDexStr,
                                color = Color(0xFFCBD5E1),
                                fontSize = if (gridColumns >= 5) 7.5.sp else 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        isThreeCol -> {
                            val headerText = if (badgeSettings.showBst) "$shortDexStr • ${pokemon.bst}" else shortDexStr
                            Text(
                                text = headerText,
                                color = Color(0xFFCBD5E1),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        else -> {
                            Text(
                                text = displayDexNumber,
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (badgeSettings.showBst) {
                                Text(
                                    text = "BST: ${pokemon.bst}",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (badgeSettings.showTierRating) {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (isMicroGrid) 4.dp else 5.dp))
                                .background(solidTierBg)
                                .clickable { showTierMenu = true }
                                .padding(horizontal = if (isMicroGrid) 4.dp else 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = tierSingleLetter,
                                color = Color.White,
                                fontSize = if (isMicroGrid) 7.5.sp else if (isThreeCol) 9.sp else 10.sp,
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

            // Sprite (clickable for detail)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(spriteBoxHeight)
                    .clickable { onOpenDetail() },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = pokemon.spriteUrl(isShiny),
                    contentDescription = pokemon.name,
                    modifier = Modifier.size(spriteBoxHeight - 2.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = if (isUnseen) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
                )
            }

            // Name + Type (Strict single-line anti-wrap guard)
            Text(
                text = pokemon.name,
                color = if (isUnseen) Color(0xFF94A3B8) else Color.White,
                fontSize = when (gridColumns) {
                    1 -> 14.sp
                    2 -> 13.sp
                    3 -> 11.sp
                    4 -> 9.5.sp
                    else -> 8.5.sp
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.padding(top = 2.dp, bottom = if (isMicroGrid) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isMicroGrid || isThreeCol) 3.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TypePill(
                    type = effPrim,
                    useShortCode = isMicroGrid,
                    compact = isThreeCol || isMicroGrid
                )
                effSec?.let {
                    TypePill(
                        type = it,
                        useShortCode = isMicroGrid,
                        compact = isThreeCol || isMicroGrid
                    )
                }
            }

            // Evolution stages row ONLY if Family Mode is active
            if (isFamilyMode && familyStages.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    familyStages.take(4).forEach { stage ->
                        val isCur = stage.id == pokemon.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isCur) Color(0xFF1E293B) else Color(0xFF0F172A))
                                .border(0.8.dp, if (isCur) NeonBlue else DarkCardBorder, RoundedCornerShape(4.dp))
                                .clickable { onSelectStage(stage) }
                                .padding(vertical = 2.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stage.name,
                                color = if (isCur) NeonBlue else Color(0xFF94A3B8),
                                fontSize = if (isMicroGrid) 6.5.sp else 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3-way status toggles: soft tonal capsule (no heavy outer border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x880B101D))
                    .padding(if (isMicroGrid) 1.5.dp else 2.5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TrackerStatusButton(
                    label = if (isCompactButtons) "–" else "Belum",
                    isSelected = status == TrackerStatus.UNSEEN,
                    activeColor = Color(0xFF64748B),
                    compact = isCompactButtons,
                    onClick = { onSetStatus(TrackerStatus.UNSEEN) },
                    modifier = Modifier.weight(1f)
                )
                TrackerStatusButton(
                    label = if (isCompactButtons) "👁" else "Seen",
                    isSelected = status == TrackerStatus.SEEN,
                    activeColor = NeonBlue,
                    compact = isCompactButtons,
                    onClick = { onSetStatus(TrackerStatus.SEEN) },
                    modifier = Modifier.weight(1f)
                )
                TrackerStatusButton(
                    label = if (isCompactButtons) "✓" else "Caught",
                    isSelected = status == TrackerStatus.CAUGHT,
                    activeColor = NeonEmerald,
                    compact = isCompactButtons,
                    onClick = { onSetStatus(TrackerStatus.CAUGHT) },
                    modifier = Modifier.weight(1f)
                )
            }
            }
        }
    }
}

@Composable
private fun TrackerStatusButton(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) activeColor else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = if (compact) 3.dp else 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) InkObsidian else InkSecondary,
            fontSize = if (compact) 8.5.sp else 9.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun UnifiedTrackerSummaryCard(
    title: String,
    countText: String,
    percentText: String,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceLevel2)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = InkSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Text(
                text = percentText,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = countText,
            color = InkPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR_NUMBERS)
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(CircleShape),
            color = accentColor,
            trackColor = Color(0xFF0B101D)
        )
    }
}
