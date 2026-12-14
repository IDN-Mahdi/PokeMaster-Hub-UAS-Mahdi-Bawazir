package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.api.PokemonLiveDetail
import com.example.data.model.*
import com.example.device.DeviceMediaManager
import com.example.device.LocalNotificationManager
import com.example.ui.PokemonViewModel
import com.example.ui.components.ElementalRadialGlow
import com.example.ui.components.PermissionSettingsDialog
import com.example.ui.components.PhotoSourcePickerDialog
import com.example.ui.components.PokeballWatermark
import com.example.ui.components.TypePill
import com.example.ui.components.adaptiveInkColor
import com.example.ui.components.deepBottomColor
import com.example.ui.components.luminousTopColor
import com.example.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val FighterADefaultAccent = Color(0xFF38BDF8)
private val FighterBDefaultAccent = Color(0xFFF43F5E)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VersusCompareScreen(
    viewModel: PokemonViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val fighterAId by viewModel.versusFighterAId.collectAsState()
    val fighterBId by viewModel.versusFighterBId.collectAsState()
    val typeEra by viewModel.typeEra.collectAsState()
    val isModern by viewModel.isModern.collectAsState()
    val isShinyGlobal by viewModel.isShinyGlobal.collectAsState()
    val preferredShinyIds by viewModel.preferredShinyIds.collectAsState()
    val liveDetailsMap by viewModel.liveDetailsMap.collectAsState()
    val liveSyncingIds by viewModel.liveSyncingIds.collectAsState()
    val liveErrorsMap by viewModel.liveErrorsMap.collectAsState()
    val savedComparisons by viewModel.savedComparisons.collectAsState()
    val isProcessingMedia by viewModel.isProcessingMedia.collectAsState()
    val context = LocalContext.current

    val fighterA = viewModel.pokeMap[fighterAId] ?: viewModel.allPokemonList.first()
    val fighterB = viewModel.pokeMap[fighterBId] ?: viewModel.allPokemonList.getOrElse(1) { fighterA }

    var isShinyA by remember(fighterA.id, isShinyGlobal, preferredShinyIds) {
        mutableStateOf(isShinyGlobal || preferredShinyIds.contains(fighterA.id))
    }
    var isShinyB by remember(fighterB.id, isShinyGlobal, preferredShinyIds) {
        mutableStateOf(isShinyGlobal || preferredShinyIds.contains(fighterB.id))
    }

    var pickerTargetSlot by remember { mutableStateOf<Int?>(null) } // 1 = Fighter A, 2 = Fighter B
    var showSaveDialog by remember { mutableStateOf(false) }
    var attachedPhotoPath by remember { mutableStateOf<String?>(null) }
    var showAttachSourceDialog by remember { mutableStateOf(false) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingNotificationPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var permissionDialogInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var cameraRequestedBefore by remember { mutableStateOf(false) }
    var galleryRequestedBefore by remember { mutableStateOf(false) }
    var notifRequestedBefore by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.copyMatchupProofFromUri(uri) { savedPath ->
                if (savedPath != null) {
                    attachedPhotoPath = savedPath
                    Toast.makeText(context, "Foto bukti duel siap dilampirkan.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal menyalin foto kamera.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "Pengambilan foto dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.copyMatchupProofFromUri(uri) { savedPath ->
                if (savedPath != null) {
                    attachedPhotoPath = savedPath
                    Toast.makeText(context, "Foto bukti duel dilampirkan.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal menyalin foto galeri.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "Pemilihan foto galeri dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraForProof() {
        if (!DeviceMediaManager.hasCameraHardware(context)) {
            Toast.makeText(context, "Kamera tidak tersedia pada perangkat ini.", Toast.LENGTH_LONG).show()
            return
        }
        val uri = DeviceMediaManager.createTempCameraCaptureUri(context, "matchup_proof")
        if (uri == null) {
            Toast.makeText(context, "Gagal menyiapkan berkas kamera.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingCameraUri = uri
        try {
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraUri = null
            Toast.makeText(context, "Aplikasi kamera tidak tersedia.", Toast.LENGTH_LONG).show()
        }
    }

    fun launchGalleryForProof() {
        try {
            galleryPickerLauncher.launch("image/*")
        } catch (_: Exception) {
            Toast.makeText(context, "Galeri tidak tersedia pada perangkat ini.", Toast.LENGTH_LONG).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraForProof()
        } else if (DeviceMediaManager.isPermanentlyDenied(context, Manifest.permission.CAMERA, cameraRequestedBefore)) {
            permissionDialogInfo = "Izin Kamera Ditolak Permanen" to
                "Aktifkan izin Kamera di Pengaturan Aplikasi untuk mengambil foto bukti duel 1v1."
        } else {
            Toast.makeText(
                context,
                "Izin kamera ditolak. Aktifkan izin kamera untuk melampirkan foto duel.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val perm = DeviceMediaManager.requiredGalleryPermission()
        if (granted) {
            launchGalleryForProof()
        } else if (DeviceMediaManager.isPermanentlyDenied(context, perm, galleryRequestedBefore)) {
            permissionDialogInfo = "Izin Galeri Ditolak Permanen" to
                "Aktifkan izin Galeri di Pengaturan Aplikasi untuk melampirkan screenshot atau foto duel."
        } else {
            Toast.makeText(
                context,
                "Izin galeri ditolak. Izinkan akses foto untuk melampirkan bukti duel.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val payload = pendingNotificationPayload
        pendingNotificationPayload = null
        if (granted && payload != null) {
            LocalNotificationManager.showBattleNotification(context, payload.first, payload.second)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            DeviceMediaManager.isPermanentlyDenied(context, Manifest.permission.POST_NOTIFICATIONS, notifRequestedBefore)
        ) {
            permissionDialogInfo = "Izin Notifikasi Ditolak Permanen" to
                "Matchup tetap tersimpan di SQLite. Aktifkan izin Notifikasi di Pengaturan Aplikasi agar alert lokal tampil."
        } else {
            Toast.makeText(
                context,
                "Matchup tersimpan di SQLite (izin notifikasi lokal ditolak).",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun dispatchMatchupSavedNotification(nameA: String, nameB: String) {
        val title = "Matchup Saved: $nameA vs $nameB"
        val body = "Tersimpan di SQLite lokal & pokemaster_autosave.json."
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LocalNotificationManager.hasNotificationPermission(context)
        ) {
            pendingNotificationPayload = title to body
            notifRequestedBefore = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LocalNotificationManager.showBattleNotification(context, title, body)
        }
    }

    // Effective types synchronized with active Generation Era (Gen 1 15T / Gen 2-5 17T Pre-Fairy / Gen 6-9 18T)
    val effectiveEraModern = remember(typeEra, isModern) {
        when (typeEra) {
            TypeEra.GEN_1_15, TypeEra.GEN_2_5_17 -> false
            TypeEra.GEN_6_9_18 -> true
            TypeEra.ALL_TYPES -> isModern
        }
    }
    val (aPrimary, aSecondary) = remember(fighterA.id, typeEra) { fighterA.effectiveTypes(typeEra) }
    val (bPrimary, bSecondary) = remember(fighterB.id, typeEra) { fighterB.effectiveTypes(typeEra) }

    // Elemental accents for dual-fighter contrast (falls back to Cyan/Coral when both share the same primary type)
    val fighterAAccent = remember(aPrimary, bPrimary) {
        if (aPrimary == bPrimary) FighterADefaultAccent else aPrimary.luminousTopColor()
    }
    val fighterBAccent = remember(aPrimary, bPrimary) {
        if (aPrimary == bPrimary) FighterBDefaultAccent else bPrimary.luminousTopColor()
    }

    // Fetch live PokéAPI v2 details for both fighters
    LaunchedEffect(fighterA.id, fighterB.id) {
        if (!liveDetailsMap.containsKey(fighterA.id)) {
            viewModel.fetchPokemonLiveDetails(fighterA.id)
        }
        if (!liveDetailsMap.containsKey(fighterB.id)) {
            viewModel.fetchPokemonLiveDetails(fighterB.id)
        }
    }

    // Per-STAB Head-to-Head calculation (each STAB type calculated individually against opponent body)
    val aStabBreakdown = remember(aPrimary, aSecondary, bPrimary, bSecondary, effectiveEraModern) {
        buildList {
            add(aPrimary to PokemonType.getDefendingMultiplier(aPrimary, bPrimary, bSecondary, effectiveEraModern))
            aSecondary?.let { sec ->
                add(sec to PokemonType.getDefendingMultiplier(sec, bPrimary, bSecondary, effectiveEraModern))
            }
        }
    }
    val bStabBreakdown = remember(bPrimary, bSecondary, aPrimary, aSecondary, effectiveEraModern) {
        buildList {
            add(bPrimary to PokemonType.getDefendingMultiplier(bPrimary, aPrimary, aSecondary, effectiveEraModern))
            bSecondary?.let { sec ->
                add(sec to PokemonType.getDefendingMultiplier(sec, aPrimary, aSecondary, effectiveEraModern))
            }
        }
    }

    val bestAStab = aStabBreakdown.maxByOrNull { it.second }
    val bestBStab = bStabBreakdown.maxByOrNull { it.second }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkScaffoldBg)
    ) {
        // Clean Borderless Top App Bar (Single Clear Save Pill)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceHeader)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceLevel2)
                            .testTag("btn_versus_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Versus Compare Lab",
                            color = InkPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "1v1 Head-to-Head • ${typeEra.shortLabel}",
                            color = InkSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Single Primary Save Pill
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonBlue, PokeIndigoGlow)
                            )
                        )
                        .clickable { showSaveDialog = true }
                        .padding(horizontal = 14.dp)
                        .testTag("btn_save_comparison_top"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = "Save Matchup",
                        tint = InkObsidian,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Save",
                        color = InkObsidian,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)
        }

        // Scrollable Analytical Arena
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. DUAL ELEMENTAL ARENA STAGE (FIGHTER A vs FIGHTER B)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FighterSelectorCard(
                                slotLabel = "Fighter A",
                                pokemon = fighterA,
                                primaryType = aPrimary,
                                secondaryType = aSecondary,
                                accentColor = fighterAAccent,
                                isShiny = isShinyA,
                                onToggleShiny = { isShinyA = !isShinyA },
                                onSelectClick = { pickerTargetSlot = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("card_fighter_a")
                            )
                            FighterSelectorCard(
                                slotLabel = "Fighter B",
                                pokemon = fighterB,
                                primaryType = bPrimary,
                                secondaryType = bSecondary,
                                accentColor = fighterBAccent,
                                isShiny = isShinyB,
                                onToggleShiny = { isShinyB = !isShinyB },
                                onSelectClick = { pickerTargetSlot = 2 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("card_fighter_b")
                            )
                        }

                        // Sculptural Dual-Elemental VS Medallion
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DarkScaffoldBg)
                                .border(
                                    2.dp,
                                    Brush.horizontalGradient(listOf(aPrimary.color, bPrimary.color)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "VS",
                                color = InkPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Clean 2-Button Stage Control Row (Swap + Random; Save lives in Top Bar)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TacticalActionPill(
                            icon = Icons.Default.SwapHoriz,
                            label = "Swap Sides",
                            accentColor = InkPrimary,
                            containerColor = SurfaceLevel2,
                            onClick = { viewModel.swapVersusFighters() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_versus_swap")
                        )
                        TacticalActionPill(
                            icon = Icons.Default.Shuffle,
                            label = "Random Duel",
                            accentColor = PokeGold,
                            containerColor = PokeGold.copy(alpha = 0.14f),
                            onClick = { viewModel.randomizeVersusFighters() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_versus_random")
                        )
                    }
                }
            }

            // 2. MIRROR STAT COMPARISON + SPEED TIER VERDICT
            item {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = "Base Stats",
                                tint = fighterAAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Base Stat Comparison",
                                color = InkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = "${fighterA.name} vs ${fighterB.name}",
                            color = InkMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)

                    MirrorStatBarRow("HP", fighterA.hp, fighterB.hp, 255, fighterAAccent, fighterBAccent)
                    MirrorStatBarRow("ATK", fighterA.attack, fighterB.attack, 255, fighterAAccent, fighterBAccent)
                    MirrorStatBarRow("DEF", fighterA.defense, fighterB.defense, 255, fighterAAccent, fighterBAccent)
                    MirrorStatBarRow("SPA", fighterA.spAtk, fighterB.spAtk, 255, fighterAAccent, fighterBAccent)
                    MirrorStatBarRow("SPD", fighterA.spDef, fighterB.spDef, 255, fighterAAccent, fighterBAccent)
                    MirrorStatBarRow("SPE", fighterA.speed, fighterB.speed, 255, fighterAAccent, fighterBAccent)

                    HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)

                    MirrorStatBarRow("BST", fighterA.bst, fighterB.bst, 780, fighterAAccent, fighterBAccent, isTotal = true)

                    // Borderless Tinted Speed Tier Verdict Banner
                    val speDiff = fighterA.speed - fighterB.speed
                    val speedAccent = when {
                        speDiff > 0 -> fighterAAccent
                        speDiff < 0 -> fighterBAccent
                        else -> PokeGold
                    }
                    val speedVerdictText = when {
                        speDiff > 0 -> "${fighterA.name} outspeeds ${fighterB.name} by +$speDiff Spe"
                        speDiff < 0 -> "${fighterB.name} outspeeds ${fighterA.name} by +${abs(speDiff)} Spe"
                        else -> "Speed Tie — Equal Turn Priority (${fighterA.speed} Spe)"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(speedAccent.copy(alpha = 0.13f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(speedAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Speed Verdict",
                                tint = speedAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speed Tier Verdict",
                                color = speedAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = speedVerdictText,
                                color = InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. HEAD-TO-HEAD STAB MATCHUP VERDICT (PER-TYPE ACCURATE)
            item {
                val maxA = bestAStab?.second ?: 1f
                val maxB = bestBStab?.second ?: 1f
                val edgeLabel = when {
                    maxA > maxB -> "Edge: ${fighterA.name}"
                    maxB > maxA -> "Edge: ${fighterB.name}"
                    else -> "Balanced Exchange"
                }
                val edgeColor = when {
                    maxA > maxB -> fighterAAccent
                    maxB > maxA -> fighterBAccent
                    else -> PokeGold
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DarkSurfaceCard)
                        .border(0.75.dp, HairlineSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "STAB Matchup",
                                tint = PokeGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Head-to-Head STAB",
                                color = InkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(edgeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = edgeLabel,
                                color = edgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)

                    StabMatchupLane(
                        attackerName = fighterA.name,
                        defenderName = fighterB.name,
                        accentColor = fighterAAccent,
                        stabResults = aStabBreakdown,
                        bestStab = bestAStab
                    )

                    StabMatchupLane(
                        attackerName = fighterB.name,
                        defenderName = fighterA.name,
                        accentColor = fighterBAccent,
                        stabResults = bStabBreakdown,
                        bestStab = bestBStab
                    )
                }
            }

            // 4. LIVE API DEEP SPECS (EXPLICIT 3-STATE: LOADING / ERROR + RETRY / SUCCESS)
            item {
                val detailA = liveDetailsMap[fighterA.id]
                val detailB = liveDetailsMap[fighterB.id]
                val isLoadingAny = liveSyncingIds.contains(fighterA.id) || liveSyncingIds.contains(fighterB.id)
                val errorMsg = liveErrorsMap[fighterA.id] ?: liveErrorsMap[fighterB.id]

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Live API",
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Live API Deep Specs",
                                    color = InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "PokéAPI v2 Abilities & Metrics",
                                    color = InkMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                viewModel.fetchPokemonLiveDetails(fighterA.id, true)
                                viewModel.fetchPokemonLiveDetails(fighterB.id, true)
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NeonEmerald.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh API",
                                tint = NeonEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)

                    when {
                        isLoadingAny && (detailA == null || detailB == null) -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = NeonBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Fetching live abilities & metrics from PokéAPI v2...",
                                    color = InkSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        errorMsg != null && (detailA == null || detailB == null) -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "API Sync Failed: $errorMsg",
                                    color = PokeCoral,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceLevel2)
                                        .clickable {
                                            viewModel.fetchPokemonLiveDetails(fighterA.id, true)
                                            viewModel.fetchPokemonLiveDetails(fighterB.id, true)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Retry Sync", color = InkPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LiveSpecColumn(
                                    title = fighterA.name,
                                    accentColor = fighterAAccent,
                                    detail = detailA,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(104.dp)
                                        .background(HairlineSubtle)
                                )
                                LiveSpecColumn(
                                    title = fighterB.name,
                                    accentColor = fighterBAccent,
                                    detail = detailB,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. SAVED COMPARISONS HISTORY (SQLITE + JSON AUTOSAVE CRUD)
            item {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Saved Comparisons",
                                tint = NeonBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Saved Comparisons (${savedComparisons.size})",
                                color = InkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceLevel2)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "SQLite + JSON",
                                color = InkSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = HairlineSubtle)

                    if (savedComparisons.isEmpty()) {
                        Text(
                            text = "No saved matchups yet. Tap Save in the top bar to archive this 1v1 duel offline.",
                            color = InkMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            savedComparisons.forEach { entry ->
                                val monA = viewModel.pokeMap[entry.fighterAId]
                                val monB = viewModel.pokeMap[entry.fighterBId]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceLevel2)
                                        .clickable {
                                            viewModel.setVersusMatchup(entry.fighterAId, entry.fighterBId)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (monA != null) {
                                            AsyncImage(
                                                model = monA.spriteUrl(false),
                                                contentDescription = monA.name,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                        Text(
                                            text = "vs",
                                            color = InkMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        if (monB != null) {
                                            AsyncImage(
                                                model = monB.spriteUrl(false),
                                                contentDescription = monB.name,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.note.ifBlank { "${monA?.name ?: "#${entry.fighterAId}"} vs ${monB?.name ?: "#${entry.fighterBId}"}" },
                                                color = InkPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = dateFormatter.format(Date(entry.createdAt)),
                                                color = InkMuted,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    val proofFile = entry.photoPath?.let { File(it) }?.takeIf { it.exists() }
                                    if (proofFile != null) {
                                        AsyncImage(
                                            model = proofFile,
                                            contentDescription = "Matchup Proof Photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { previewPhotoPath = proofFile.absolutePath }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteComparison(entry.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Saved Matchup",
                                            tint = InkSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pickerTargetSlot?.let { slot ->
        VersusPokemonPickerDialog(
            slotTitle = if (slot == 1) "Select Fighter A" else "Select Fighter B",
            accentColor = if (slot == 1) fighterAAccent else fighterBAccent,
            allPokemon = viewModel.allPokemonList,
            typeEra = typeEra,
            onSelect = { selectedMon ->
                if (slot == 1) viewModel.setVersusFighterA(selectedMon.id)
                else viewModel.setVersusFighterB(selectedMon.id)
                pickerTargetSlot = null
            },
            onDismiss = { pickerTargetSlot = null }
        )
    }

    if (showSaveDialog) {
        var noteInput by remember { mutableStateOf("${fighterA.name} vs ${fighterB.name}") }
        Dialog(onDismissRequest = {
            showSaveDialog = false
            attachedPhotoPath = null
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(DarkSurfaceHeader)
                    .border(0.75.dp, HairlineSubtle, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Save Head-to-Head Matchup",
                        color = InkPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Stored in SQLite, backed up to JSON, & triggers a local battle alert.",
                        color = InkSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                // Clean Unclipped Tactical Note Input
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Tactical Note",
                        color = InkMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceLevel2)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (noteInput.isEmpty()) {
                            Text("Add duel note...", color = InkMuted, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            singleLine = true,
                            cursorBrush = SolidColor(NeonBlue),
                            textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Optional Matchup Photo Proof Section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceLevel2)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val currentProofFile = attachedPhotoPath?.let { File(it) }?.takeIf { it.exists() }
                        if (currentProofFile != null) {
                            AsyncImage(
                                model = currentProofFile,
                                contentDescription = "Attached Proof Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkSurfaceCard),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isProcessingMedia) {
                                    CircularProgressIndicator(
                                        color = NeonBlue,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = "Attach Photo",
                                        tint = InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Column {
                            Text(
                                text = if (attachedPhotoPath != null) "Photo Proof Attached" else "Attach Photo (Optional)",
                                color = InkPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Camera / Gallery bukti duel",
                                color = InkMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(NeonBlue.copy(alpha = 0.16f))
                            .clickable { showAttachSourceDialog = true }
                            .padding(horizontal = 12.dp)
                            .testTag("btn_attach_matchup_photo"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (attachedPhotoPath != null) "Change" else "Attach",
                            color = NeonBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        showSaveDialog = false
                        attachedPhotoPath = null
                    }) {
                        Text("Cancel", color = InkSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.saveComparison(
                                fighterAId = fighterA.id,
                                fighterBId = fighterB.id,
                                note = noteInput,
                                photoPath = attachedPhotoPath
                            )
                            dispatchMatchupSavedNotification(fighterA.name, fighterB.name)
                            showSaveDialog = false
                            attachedPhotoPath = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonBlue,
                            contentColor = InkObsidian
                        ),
                        shape = CircleShape,
                        modifier = Modifier.testTag("btn_confirm_save_comparison")
                    ) {
                        Text("Save Matchup", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (showAttachSourceDialog) {
        PhotoSourcePickerDialog(
            title = "Attach Matchup Proof",
            subtitle = "Lampirkan foto atau screenshot bukti duel 1v1.",
            showResetOption = attachedPhotoPath != null,
            resetLabel = "Remove Attached Photo",
            onTakePhoto = {
                showAttachSourceDialog = false
                if (DeviceMediaManager.isPermissionGranted(context, Manifest.permission.CAMERA)) {
                    launchCameraForProof()
                } else {
                    cameraRequestedBefore = true
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onChooseGallery = {
                showAttachSourceDialog = false
                val perm = DeviceMediaManager.requiredGalleryPermission()
                if (DeviceMediaManager.isPermissionGranted(context, perm)) {
                    launchGalleryForProof()
                } else {
                    galleryRequestedBefore = true
                    galleryPermissionLauncher.launch(perm)
                }
            },
            onReset = {
                showAttachSourceDialog = false
                attachedPhotoPath = null
            },
            onDismiss = { showAttachSourceDialog = false }
        )
    }

    previewPhotoPath?.let { path ->
        Dialog(onDismissRequest = { previewPhotoPath = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(DarkSurfaceHeader)
                    .border(0.75.dp, HairlineSubtle, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Matchup Proof Photo",
                        color = InkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = { previewPhotoPath = null }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSecondary)
                    }
                }
                AsyncImage(
                    model = File(path),
                    contentDescription = "Full Proof Photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DarkScaffoldBg)
                )
            }
        }
    }

    permissionDialogInfo?.let { (dialogTitle, dialogMessage) ->
        PermissionSettingsDialog(
            title = dialogTitle,
            message = dialogMessage,
            onOpenSettings = {
                permissionDialogInfo = null
                DeviceMediaManager.openAppSettings(context)
            },
            onDismiss = { permissionDialogInfo = null }
        )
    }
}

@Composable
private fun FighterSelectorCard(
    slotLabel: String,
    pokemon: Pokemon,
    primaryType: PokemonType,
    secondaryType: PokemonType?,
    accentColor: Color,
    isShiny: Boolean,
    onToggleShiny: () -> Unit,
    onSelectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        primaryType.color.copy(alpha = 0.24f),
                        DarkSurfaceCard
                    )
                )
            )
            .border(0.75.dp, primaryType.color.copy(alpha = 0.34f), shape)
            .clickable { onSelectClick() }
    ) {
        PokeballWatermark(
            tint = Color.White,
            alpha = 0.05f,
            modifier = Modifier
                .size(100.dp)
                .align(Alignment.TopEnd)
                .offset(x = 24.dp, y = (-20).dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = slotLabel,
                        color = accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Toggle Shiny",
                    tint = if (isShiny) PokeGold else InkMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onToggleShiny() }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier.size(86.dp),
                contentAlignment = Alignment.Center
            ) {
                ElementalRadialGlow(
                    primaryColor = primaryType.color,
                    secondaryColor = secondaryType?.color,
                    intensity = 0.42f,
                    modifier = Modifier.fillMaxSize()
                )
                AsyncImage(
                    model = pokemon.spriteUrl(isShiny),
                    contentDescription = pokemon.name,
                    modifier = Modifier.size(80.dp)
                )
            }

            Text(
                text = pokemon.name,
                color = InkPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${pokemon.formattedId()} • BST ${pokemon.bst}",
                color = InkSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TypePill(primaryType)
                secondaryType?.let { TypePill(it) }
            }
        }
    }
}

@Composable
private fun TacticalActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MirrorStatBarRow(
    statLabel: String,
    valueA: Int,
    valueB: Int,
    maxScale: Int,
    colorA: Color,
    colorB: Color,
    isTotal: Boolean = false
) {
    val aWins = valueA > valueB
    val bWins = valueB > valueA
    val diff = abs(valueA - valueB)
    val ratioA = (valueA.toFloat() / maxScale.toFloat()).coerceIn(0.04f, 1f)
    val ratioB = (valueB.toFloat() / maxScale.toFloat()).coerceIn(0.04f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isTotal) 3.dp else 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Fighter A Value + Delta
        Row(
            modifier = Modifier.width(64.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (aWins) {
                Text(
                    text = "+$diff",
                    color = colorA,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = "$valueA",
                color = if (aWins) colorA else InkSecondary,
                fontSize = if (isTotal) 12.5.sp else 11.5.sp,
                fontWeight = if (aWins || isTotal) FontWeight.ExtraBold else FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                maxLines = 1,
                softWrap = false
            )
        }

        // Mirrored Left Bar (grows from center to left)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (isTotal) 10.dp else 8.dp)
                .clip(CircleShape)
                .background(SurfaceLevel2),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratioA)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (aWins) {
                            Brush.horizontalGradient(listOf(colorA, lerp(colorA, Color.Black, 0.2f)))
                        } else {
                            Brush.horizontalGradient(listOf(SurfaceLevel3, SurfaceLevel3))
                        }
                    )
            )
        }

        // Center Stat Label
        Text(
            text = statLabel,
            color = if (isTotal) InkPrimary else InkSecondary,
            fontSize = if (isTotal) 10.5.sp else 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(34.dp)
        )

        // Mirrored Right Bar (grows from center to right)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (isTotal) 10.dp else 8.dp)
                .clip(CircleShape)
                .background(SurfaceLevel2),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratioB)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (bWins) {
                            Brush.horizontalGradient(listOf(lerp(colorB, Color.Black, 0.2f), colorB))
                        } else {
                            Brush.horizontalGradient(listOf(SurfaceLevel3, SurfaceLevel3))
                        }
                    )
            )
        }

        // Fighter B Value + Delta
        Row(
            modifier = Modifier.width(64.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$valueB",
                color = if (bWins) colorB else InkSecondary,
                fontSize = if (isTotal) 12.5.sp else 11.5.sp,
                fontWeight = if (bWins || isTotal) FontWeight.ExtraBold else FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                maxLines = 1,
                softWrap = false
            )
            if (bWins) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "+$diff",
                    color = colorB,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StabMatchupLane(
    attackerName: String,
    defenderName: String,
    accentColor: Color,
    stabResults: List<Pair<PokemonType, Float>>,
    bestStab: Pair<PokemonType, Float>?
) {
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
            Text(
                text = "$attackerName STAB → $defenderName",
                color = accentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            bestStab?.let { (bestType, mult) ->
                val multStr = formatStabMult(mult)
                val multColor = when {
                    mult >= 4f -> PokeCoral
                    mult >= 2f -> NeonEmerald
                    mult == 1f -> InkSecondary
                    else -> InkMuted
                }
                Text(
                    text = "Best: ${bestType.displayName} ($multStr)",
                    color = multColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stabResults.forEach { (stabType, mult) ->
                val multColor = when {
                    mult >= 4f -> PokeCoral
                    mult >= 2f -> NeonEmerald
                    mult == 1f -> InkSecondary
                    else -> InkMuted
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(DarkSurfaceCard)
                        .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TypePill(stabType)
                    Text(
                        text = formatStabMult(mult),
                        color = multColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun formatStabMult(mult: Float): String = when (mult) {
    4.0f -> "4×"
    2.0f -> "2×"
    1.0f -> "1×"
    0.5f -> "0.5×"
    0.25f -> "0.25×"
    else -> "0×"
}

@Composable
private fun LiveSpecColumn(
    title: String,
    accentColor: Color,
    detail: PokemonLiveDetail?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            color = accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (detail == null) {
            Text(
                text = "Loading...",
                color = InkMuted,
                fontSize = 10.5.sp
            )
        } else {
            Text(
                text = "Abilities",
                color = InkMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detail.abilities.joinToString(", "),
                color = InkPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "H: ${detail.heightMeters} m • W: ${detail.weightKg} kg",
                color = InkSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "Base Exp: ${detail.baseExperience}",
                color = InkSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (detail.isLiveSynced) "Live PokéAPI v2" else "Offline Cache",
                color = if (detail.isLiveSynced) NeonEmerald else PokeGold,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun VersusPokemonPickerDialog(
    slotTitle: String,
    accentColor: Color,
    allPokemon: List<Pokemon>,
    typeEra: TypeEra,
    onSelect: (Pokemon) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<PokemonType?>(null) }
    val activeTypes = remember(typeEra) {
        when (typeEra) {
            TypeEra.GEN_1_15 -> PokemonType.entries.filter { it != PokemonType.DARK && it != PokemonType.STEEL && it != PokemonType.FAIRY }
            TypeEra.GEN_2_5_17 -> PokemonType.entries.filter { it != PokemonType.FAIRY }
            else -> PokemonType.entries
        }
    }

    val filtered = remember(query, selectedType, typeEra) {
        allPokemon.filter { mon ->
            val (pType, sType) = mon.effectiveTypes(typeEra)
            val matchesQ = query.isBlank() ||
                mon.name.lowercase().contains(query.trim().lowercase()) ||
                mon.id.toString() == query.trim()
            val matchesT = selectedType == null || pType == selectedType || sType == selectedType
            matchesQ && matchesT
        }.sortedByDescending { it.bst }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(24.dp))
                .background(DarkSurfaceHeader)
                .border(0.75.dp, HairlineSubtle, RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slotTitle,
                    color = InkPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unclipped Centered Pill Search Input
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
                Icon(Icons.Default.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Search 1,025 Pokémon by name or #id...", color = InkMuted, fontSize = 12.5.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        cursorBrush = SolidColor(accentColor),
                        textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = InkMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { query = "" }
                    )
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
                    val isSel = selectedType == t
                    val chipTextColor = if (isSel) t.adaptiveInkColor() else InkSecondary
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSel) {
                                    Brush.verticalGradient(listOf(t.luminousTopColor(), t.deepBottomColor()))
                                } else {
                                    Brush.verticalGradient(listOf(SurfaceLevel2, SurfaceLevel2))
                                }
                            )
                            .clickable { selectedType = if (isSel) null else t }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = t.displayName,
                            color = chipTextColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filtered, key = { it.id }) { mon ->
                    val (pType, sType) = mon.effectiveTypes(typeEra)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkSurfaceCard)
                            .clickable { onSelect(mon) }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ElementalRadialGlow(
                                    primaryColor = pType.color,
                                    secondaryColor = sType?.color,
                                    intensity = 0.28f,
                                    modifier = Modifier.fillMaxSize()
                                )
                                AsyncImage(
                                    model = mon.spriteUrl(false),
                                    contentDescription = mon.name,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${mon.name} (${mon.formattedShortId()})",
                                    color = InkPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "BST ${mon.bst} • Spe ${mon.speed}",
                                    color = InkSecondary,
                                    fontSize = 10.sp,
                                    style = TextStyle(fontFeatureSettings = TABULAR_NUMBERS),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TypePill(pType)
                            sType?.let { TypePill(it) }
                        }
                    }
                }
            }
        }
    }
}
