package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.PokemonViewModel
import com.example.ui.components.ExportImportDialog
import com.example.ui.components.PokeballWatermark
import com.example.ui.components.PokemonDetailModal
import com.example.ui.components.RecentRatingsModal
import com.example.ui.screens.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File

enum class MainAppTab(val title: String, val icon: ImageVector) {
    POKEDEX_1025("Pokédex", Icons.Default.CatchingPokemon),
    PARTY_BUILDER("Party Lab", Icons.Default.Groups),
    TYPE_MENTOR("Matchup", Icons.Default.Analytics),
    TRAINER_PROFILE("Trainer & Cup", Icons.Default.WorkspacePremium)
}

class MainActivity : ComponentActivity() {

    private val viewModel: PokemonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen(viewModel)
            }
        }
    }
}

@Composable
fun MainAppScreen(viewModel: PokemonViewModel) {
    var selectedTab by remember { mutableStateOf(MainAppTab.POKEDEX_1025) }
    var showVersusCompare by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val isModern by viewModel.isModern.collectAsState()
    val isShiny by viewModel.isShinyGlobal.collectAsState()
    val detailPokemon by viewModel.detailPokemon.collectAsState()
    val showRecentModal by viewModel.showRecentModal.collectAsState()
    val showExportImportModal by viewModel.showExportImportModal.collectAsState()
    val isPlayingCry by viewModel.isPlayingCry.collectAsState()
    val ratings by viewModel.ratings.collectAsState()
    val partySlots by viewModel.partySlots.collectAsState()
    val recentRatings by viewModel.recentRatings.collectAsState()
    val recentTrackerActions by viewModel.recentTrackerActions.collectAsState()
    val pokedexPageMode by viewModel.pokedexPageMode.collectAsState()
    val liveDetailsMap by viewModel.liveDetailsMap.collectAsState()
    val isLiveSyncing by viewModel.isLiveSyncing.collectAsState()
    val preferredShinyIds by viewModel.preferredShinyIds.collectAsState()
    val trainerAvatarPath by viewModel.trainerAvatarPath.collectAsState()
    val trainerAvatarVersion by viewModel.trainerAvatarVersion.collectAsState()

    val openDrawer: () -> Unit = {
        coroutineScope.launch { drawerState.open() }
    }

    val openVersusCompare: (Int?) -> Unit = { initialFighterAId ->
        if (initialFighterAId != null) {
            viewModel.setVersusFighterA(initialFighterAId)
        }
        showVersusCompare = true
    }

    BackHandler(
        enabled = drawerState.isOpen ||
                detailPokemon != null ||
                showRecentModal ||
                showExportImportModal ||
                showVersusCompare ||
                selectedTab != MainAppTab.POKEDEX_1025
    ) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            detailPokemon != null -> viewModel.closeDetailModal()
            showRecentModal -> viewModel.openRecentModal(false)
            showExportImportModal -> viewModel.openExportImportModal(false)
            showVersusCompare -> showVersusCompare = false
            selectedTab != MainAppTab.POKEDEX_1025 -> selectedTab = MainAppTab.POKEDEX_1025
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showVersusCompare,
        drawerContent = {
            TacticalDrawerSheetContent(
                selectedTab = selectedTab,
                isVersusCompareActive = showVersusCompare,
                trainerAvatarPath = trainerAvatarPath,
                trainerAvatarVersion = trainerAvatarVersion,
                onSelectTab = { tab ->
                    showVersusCompare = false
                    selectedTab = tab
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenVersusCompare = {
                    coroutineScope.launch { drawerState.close() }
                    openVersusCompare(null)
                },
                onOpenBackupExport = {
                    coroutineScope.launch { drawerState.close() }
                    viewModel.openExportImportModal(true)
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkScaffoldBg),
            containerColor = DarkScaffoldBg,
            bottomBar = {
                if (!showVersusCompare) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceHeader)
                    ) {
                        HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
                        NavigationBar(
                            containerColor = DarkSurfaceHeader,
                            tonalElevation = 0.dp
                        ) {
                            MainAppTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.title,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonBlue,
                                        selectedTextColor = NeonBlue,
                                        unselectedIconColor = InkMuted,
                                        unselectedTextColor = InkMuted,
                                        indicatorColor = NeonBlue.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showVersusCompare) {
                    VersusCompareScreen(
                        viewModel = viewModel,
                        onBack = { showVersusCompare = false }
                    )
                } else {
                    when (selectedTab) {
                        MainAppTab.POKEDEX_1025 -> Tab1NationalPokedexScreen(
                            viewModel = viewModel,
                            onOpenDrawer = openDrawer,
                            onOpenVersusCompare = { openVersusCompare(null) }
                        )
                        MainAppTab.PARTY_BUILDER -> Tab3PartyBuilderScreen(
                            viewModel = viewModel,
                            onOpenDrawer = openDrawer
                        )
                        MainAppTab.TYPE_MENTOR -> Tab4PokeTypeMentorScreen(
                            viewModel = viewModel,
                            onOpenDrawer = openDrawer,
                            onOpenVersusCompare = { openVersusCompare(null) }
                        )
                        MainAppTab.TRAINER_PROFILE -> Tab5TrainerProfileScreen(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }

    if (detailPokemon != null) {
        val mon = detailPokemon!!
        val rating = ratings[mon.id]
        val isPartyMember = partySlots.any { it.pokemonId == mon.id }
        val familyMembers = remember(mon.familyId) {
            viewModel.allPokemonList.filter { it.familyId == mon.familyId }
        }

        LaunchedEffect(mon.id) {
            viewModel.fetchPokemonLiveDetails(mon.id)
        }

        PokemonDetailModal(
            pokemon = mon,
            rating = rating,
            familyMembers = familyMembers,
            isModern = isModern,
            isShiny = isShiny,
            isPlayingCry = isPlayingCry,
            liveDetail = liveDetailsMap[mon.id],
            isLiveSyncing = isLiveSyncing,
            isPreferredShiny = preferredShinyIds.contains(mon.id),
            onTogglePreferredShiny = { isPref -> viewModel.togglePreferredShiny(mon.id, isPref) },
            isPartyMember = isPartyMember,
            onTogglePartyMember = { viewModel.togglePartyMembership(mon.id) },
            onComparePokemon = {
                viewModel.closeDetailModal()
                openVersusCompare(mon.id)
            },
            onPlayCry = { viewModel.playAudioCry(mon.id) },
            onRefreshLiveApi = { viewModel.fetchPokemonLiveDetails(mon.id, true) },
            onSelectFamilyStage = { viewModel.openDetailModal(it) },
            onSetTier = { viewModel.setCustomTier(mon.id, it) },
            onClose = { viewModel.closeDetailModal() }
        )
    }

    if (showRecentModal) {
        RecentRatingsModal(
            recentActions = recentRatings,
            recentTrackerActions = recentTrackerActions,
            currentMode = pokedexPageMode,
            onUndoAction = { viewModel.undoLastRating(it) },
            onUndoTrackerAction = { viewModel.undoTrackerAction(it) },
            onClose = { viewModel.openRecentModal(false) }
        )
    }

    if (showExportImportModal) {
        ExportImportDialog(
            jsonContent = viewModel.exportJsonString(),
            markdownContent = viewModel.exportMarkdownSummary(),
            showdownContent = viewModel.exportShowdown(),
            onImportJson = { viewModel.importJsonString(it) },
            onClose = { viewModel.openExportImportModal(false) }
        )
    }
}

@Composable
private fun TacticalDrawerSheetContent(
    selectedTab: MainAppTab,
    isVersusCompareActive: Boolean,
    trainerAvatarPath: String?,
    trainerAvatarVersion: Long,
    onSelectTab: (MainAppTab) -> Unit,
    onOpenVersusCompare: () -> Unit,
    onOpenBackupExport: () -> Unit
) {
    val context = LocalContext.current
    val avatarFile = remember(trainerAvatarPath, trainerAvatarVersion) {
        trainerAvatarPath?.let { File(it) }?.takeIf { it.exists() }
    }

    ModalDrawerSheet(
        drawerContainerColor = DarkSurfaceHeader,
        drawerContentColor = InkPrimary,
        modifier = Modifier.width(296.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Pokémon HOME Styled Brand & Trainer Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1A2542),
                                Color(0xFF121C35)
                            )
                        )
                    )
                    .border(0.75.dp, HairlineSubtle, RoundedCornerShape(18.dp))
            ) {
                PokeballWatermark(
                    modifier = Modifier
                        .size(96.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 18.dp, y = 18.dp),
                    tint = NeonBlue,
                    alpha = 0.09f
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    // Gradient-ring Trainer Portrait or Pokéball Emblem
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(NeonBlue, PokeIndigoGlow, PokeGold))
                            )
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(DarkScaffoldBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarFile != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(avatarFile)
                                        .memoryCachePolicy(CachePolicy.DISABLED)
                                        .diskCachePolicy(CachePolicy.DISABLED)
                                        .setParameter("v", trainerAvatarVersion)
                                        .build(),
                                    contentDescription = "Trainer Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CatchingPokemon,
                                    contentDescription = null,
                                    tint = NeonBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "PokéMaster Hub",
                            color = InkPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "National 1025 & HGSS Suite",
                            color = InkSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Explore",
                color = InkMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )

            MainAppTab.entries.forEach { tab ->
                val active = !isVersusCompareActive && selectedTab == tab
                DrawerNavRow(
                    icon = tab.icon,
                    title = tab.title,
                    subtitle = when (tab) {
                        MainAppTab.POKEDEX_1025 -> "1,025 Species • Picker & Tracker"
                        MainAppTab.PARTY_BUILDER -> "6-Slot Party & Coverage Radar"
                        MainAppTab.TYPE_MENTOR -> "Split STAB Calculator & Drills"
                        MainAppTab.TRAINER_PROFILE -> "HGSS Hall of Fame & Cup"
                    },
                    isSelected = active,
                    accentColor = NeonBlue,
                    badgeText = null,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("drawer_tab_${tab.name.lowercase()}")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Battle Lab",
                color = InkMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )

            // Featured NEW Route: Versus Compare Lab
            DrawerNavRow(
                icon = Icons.Default.CompareArrows,
                title = "Versus Compare Lab",
                subtitle = "1v1 Stats, Speed Tier & STAB",
                isSelected = isVersusCompareActive,
                accentColor = NeonBlue,
                badgeText = "NEW",
                onClick = onOpenVersusCompare,
                modifier = Modifier.testTag("drawer_item_versus_compare")
            )

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Data & Tools",
                color = InkMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )

            DrawerNavRow(
                icon = Icons.Default.ImportExport,
                title = "Backup & Export",
                subtitle = "JSON, Markdown & Showdown",
                isSelected = false,
                accentColor = NeonEmerald,
                badgeText = null,
                onClick = onOpenBackupExport,
                modifier = Modifier.testTag("drawer_item_backup_export")
            )
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    accentColor: Color,
    badgeText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isSelected -> accentColor.copy(alpha = 0.16f)
                    badgeText != null -> accentColor.copy(alpha = 0.08f)
                    else -> Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected || badgeText != null) accentColor else InkSecondary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    color = if (isSelected || badgeText != null) InkPrimary else InkPrimary.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected || badgeText != null) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = subtitle,
                    color = InkMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(NeonBlue, PokeIndigoGlow))
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun GeometricSparkleVector(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx, cy, w, cy)
            quadraticTo(cx, cy, cx, h)
            quadraticTo(cx, cy, 0f, cy)
            quadraticTo(cx, cy, cx, 0f)
            close()
        }
        drawPath(path = path, color = tint)
        drawPath(path = path, color = tint.copy(alpha = 0.4f), style = Stroke(width = 1.5f))
    }
}
