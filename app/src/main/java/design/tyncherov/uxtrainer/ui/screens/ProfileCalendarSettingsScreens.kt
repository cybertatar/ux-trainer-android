package design.tyncherov.uxtrainer.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.data.TelegramSyncService
import design.tyncherov.uxtrainer.core.engine.Award
import design.tyncherov.uxtrainer.core.model.AppAppearance
import design.tyncherov.uxtrainer.core.model.AppLanguage
import design.tyncherov.uxtrainer.ui.components.*
import design.tyncherov.uxtrainer.ui.state.AppUiState
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.state.OverlayScreen
import design.tyncherov.uxtrainer.ui.theme.BrandColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    var selectedAward by remember { mutableStateOf<Award?>(null) }
    var showAllAwards by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(ui.progress.displayName) { mutableStateOf(ui.progress.displayName) }
    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            copyAvatarToInternalStorage(context, uri)?.let { savedPath ->
                vm.updateAvatar(ui.progress.avatarPreset, savedPath)
            }
        }
    }
    val totalLessons = ui.content?.lessons?.size ?: 174
    val unlockedCount = ui.awards.count { it.unlocked }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(ui.tr("Профиль", "Profile")) },
                navigationIcon = {
                    IconButton(onClick = { vm.closeOverlay() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.tr("Назад", "Back"))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            ShareCardGenerator.shareProfileCard(
                                context = context,
                                name = ui.resolvedDisplayName,
                                streakDays = ui.progress.streak.current,
                                accuracyPct = ui.accuracyPct,
                                lessonsRead = ui.progress.readLessons.size,
                                totalLessons = totalLessons,
                                awardsUnlocked = unlockedCount,
                                awardsTotal = ui.awards.size,
                                lang = ui.lang,
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = ui.tr("Поделиться профилем", "Share profile"))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            KeglAvatarBadge(
                                presetId = ui.progress.avatarPreset,
                                customAvatarUri = ui.progress.customAvatarUri,
                                size = 72.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (editingName) {
                                    OutlinedTextField(
                                        value = nameDraft,
                                        onValueChange = { nameDraft = it.take(32) },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                vm.updateDisplayName(nameDraft)
                                                editingName = false
                                            }) {
                                                Icon(Icons.Rounded.Check, contentDescription = ui.tr("Сохранить", "Save"))
                                            }
                                        },
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { editingName = true },
                                    ) {
                                        Text(ui.resolvedDisplayName, style = MaterialTheme.typography.headlineSmall)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = ui.tr("Изменить имя", "Edit name"),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                ui.progress.telegramUsername?.let { handle ->
                                    Text("@$handle", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AVATAR_PRESETS.forEach { (id, color) ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .then(
                                            if (ui.progress.customAvatarUri == null && id == ui.progress.avatarPreset) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else Modifier
                                        )
                                        .clickable { vm.updateAvatar(id, null) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    KeglPixelSprite(mood = KeglMood.HAPPY, presetId = id, size = 36.dp)
                                }
                            }
                            FilledTonalIconButton(
                                onClick = { avatarPicker.launch("image/*") },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = ui.tr("Загрузить из галереи", "Pick from gallery"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3 KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProfileKpi(
                        value = "${ui.progress.streak.current} ${ui.tr("дн.", "d")}",
                        label = ui.tr("Стрик", "Streak"),
                        sub = "${ui.tr("Рекорд", "Best")}: ${ui.progress.streak.best}",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileKpi(
                        value = if (ui.totalAttempts > 0) "${ui.accuracyPct}%" else "—",
                        label = ui.tr("Точность", "Accuracy"),
                        sub = "${ui.progress.answers.size} ${ui.tr("вопр.", "Q")}",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileKpi(
                        value = "${ui.progress.readLessons.size}",
                        label = ui.tr("Учебник", "Lessons"),
                        sub = "${ui.tr("из", "of")} $totalLessons",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Awards trophy shelf
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(ui.tr("Награды", "Awards"), style = MaterialTheme.typography.titleLarge)
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "$unlockedCount/${ui.awards.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            TextButton(onClick = { showAllAwards = !showAllAwards }) {
                                Text(if (showAllAwards) ui.tr("Свернуть", "Collapse") else ui.tr("Все ›", "All ›"))
                            }
                        }

                        if (showAllAwards) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                ui.awards.chunked(3).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        row.forEach { award ->
                                            AwardTileItem(
                                                award = award,
                                                onClick = { selectedAward = award },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ui.awards.forEach { award ->
                                    AwardTileItem(
                                        award = award,
                                        onClick = { selectedAward = award },
                                        modifier = Modifier.width(86.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Circular Skill Radar
            item {
                SkillRadarCard(axes = ui.axisScores, tr = { r, e -> ui.tr(r, e) })
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    selectedAward?.let { award ->
        AwardDetailSheet(
            award = award,
            tr = { r, e -> ui.tr(r, e) },
            onDismiss = { selectedAward = null },
        )
    }
}

@Composable
private fun ProfileKpi(value: String, label: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AwardTileItem(award: Award, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AwardMedalVisual(award = award, size = 62.dp)
        Text(
            text = award.title,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(30.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDateKey by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)) }
    val today = LocalDate.now()
    val firstOfMonth = month.atDay(1)
    val startOffset = (firstOfMonth.dayOfWeek.value - 1) // Monday = 0
    val daysInMonth = month.lengthOfMonth()
    val weekdays = if (ui.isEn) listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    else listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val locale = if (ui.isEn) Locale.ENGLISH else Locale.forLanguageTag("ru")
    val monthTitle = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        .replaceFirstChar { it.titlecase(locale) }
    val activeDaysCount = ui.progress.dailyHistory.values.count { it.active }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(ui.tr("Календарь", "Calendar")) },
                navigationIcon = {
                    IconButton(onClick = { vm.closeOverlay() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.tr("Назад", "Back"))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProfileKpi(
                        value = "${ui.progress.streak.current}",
                        label = ui.tr("Стрик", "Streak"),
                        sub = ui.tr("дн. подряд", "days"),
                        modifier = Modifier.weight(1f),
                    )
                    ProfileKpi(
                        value = "${ui.progress.streak.best}",
                        label = ui.tr("Рекорд", "Best"),
                        sub = ui.tr("максимум", "record"),
                        modifier = Modifier.weight(1f),
                    )
                    ProfileKpi(
                        value = "$activeDaysCount",
                        label = ui.tr("Всего", "Active"),
                        sub = ui.tr("акт. дн.", "days"),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { month = month.minusMonths(1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                            }
                            Text(
                                text = "$monthTitle ${month.year}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(
                                onClick = { month = month.plusMonths(1) },
                                enabled = month < YearMonth.now(),
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.forEach { w ->
                                Text(
                                    text = w,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        val totalCells = startOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0 until rows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val dayNum = r * 7 + c - startOffset + 1
                                        if (dayNum !in 1..daysInMonth) {
                                            Spacer(Modifier.weight(1f))
                                        } else {
                                            val date = month.atDay(dayNum)
                                            val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                            val act = ui.progress.dailyHistory[key]
                                            val isToday = date == today
                                            val isSelected = key == selectedDateKey
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clickable { selectedDateKey = key },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                act?.active == true -> MaterialTheme.colorScheme.primary
                                                                act?.frozen == true -> MaterialTheme.colorScheme.primaryContainer
                                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                            }
                                                        )
                                                        .then(
                                                            when {
                                                                isSelected -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                                isToday -> Modifier.border(2.dp, BrandColors.adaptiveFlame(), CircleShape)
                                                                else -> Modifier
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = when {
                                                            act?.active == true -> MaterialTheme.colorScheme.onPrimary
                                                            act?.frozen == true -> MaterialTheme.colorScheme.onPrimaryContainer
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        },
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
            }

            item {
                val act = ui.progress.dailyHistory[selectedDateKey]
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(selectedDateKey, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = when {
                                act != null && act.answers > 0 -> ui.tr(
                                    "Ответов: ${act.answers}, верно: ${act.correct}",
                                    "Answers: ${act.answers}, correct: ${act.correct}",
                                )
                                act?.active == true -> ui.tr("День засчитан (чтение урока)", "Day completed (lesson read)")
                                act?.frozen == true -> ui.tr("Стрик сохранён заморозкой", "Streak saved by freeze")
                                else -> ui.tr("В этот день активности не было", "No activity recorded on this day")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    val context = LocalContext.current
    var linkCode by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui.tr("Настройки", "Settings")) },
                navigationIcon = {
                    IconButton(onClick = { vm.closeOverlay() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.tr("Назад", "Back"))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Telegram Sync
            item {
                Text(ui.tr("Синхронизация с Telegram", "Telegram Sync"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (ui.isTelegramLinked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(BrandColors.Success),
                                )
                                Text(
                                    text = ui.progress.telegramUsername?.let { "@$it" }
                                        ?: ui.progress.telegramFirstName
                                        ?: ui.tr("Подключён", "Connected"),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { vm.syncWithTelegram(silent = false) },
                                    enabled = !ui.isSyncing,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (ui.isSyncing) "..." else ui.tr("Синхронизировать", "Sync Now"))
                                }
                                OutlinedButton(onClick = { vm.unlinkTelegram() }) {
                                    Text(ui.tr("Отвязать", "Unlink"))
                                }
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TelegramSyncService.BOT_LINK_URL)))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(ui.tr("Получить код в @uxuitrainer_bot", "Get code in @uxuitrainer_bot"))
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = linkCode,
                                    onValueChange = { linkCode = it.filter { c -> c.isDigit() }.take(6) },
                                    label = { Text(ui.tr("6-значный код", "6-digit code")) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        val code = linkCode
                                        linkCode = ""
                                        vm.linkWithTelegram(code)
                                    },
                                    enabled = linkCode.length == 6 && !ui.isSyncing,
                                ) {
                                    Text(ui.tr("Связать", "Link"))
                                }
                            }
                        }
                        ui.syncError?.let { err ->
                            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // 2. Material 3 Expressive Appearance & Language
            item {
                Text(ui.tr("Оформление и язык", "Appearance & Language"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppAppearance.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = ui.progress.appearance == mode,
                                    onClick = { vm.setAppearance(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, AppAppearance.entries.size),
                                ) {
                                    Text(mode.title(ui.lang))
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ui.tr("Цвета обоев (Material You)", "Dynamic Color (Material You)"), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = ui.tr("Подстраивает палитру под систему", "Adapts colors to your wallpaper"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = ui.progress.dynamicColor, onCheckedChange = { vm.setDynamicColor(it) })
                            }
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppLanguage.entries.forEachIndexed { idx, option ->
                                SegmentedButton(
                                    selected = ui.progress.language == option,
                                    onClick = { vm.setLanguage(option) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                                ) {
                                    Text(option.title(ui.lang))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Sound & Goal
            item {
                Text(ui.tr("Привычка и звук", "Habit & Sound"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ui.tr("Звуковые эффекты", "Sound Effects"), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = ui.tr("Ответы, уроки и стрик", "Answers, lessons, and streaks"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = ui.progress.soundsEnabled, onCheckedChange = { vm.setSoundsEnabled(it) })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = ui.tr("Цель на день: ${ui.progress.streak.dailyGoal} вопр.", "Daily goal: ${ui.progress.streak.dailyGoal} Q"),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(onClick = { vm.setDailyGoal(ui.progress.streak.dailyGoal - 1) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null)
                                }
                                FilledTonalIconButton(onClick = { vm.setDailyGoal(ui.progress.streak.dailyGoal + 1) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Community & Reset
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text(ui.tr("Канал автора", "Author's Channel")) },
                            supportingContent = { Text("@daniiltyncherov") },
                            leadingContent = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
                            modifier = Modifier.clickable {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/daniiltyncherov")))
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text(ui.tr("Сбросить прогресс", "Reset Progress"), color = MaterialTheme.colorScheme.error) },
                            leadingContent = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            modifier = Modifier.clickable { showResetConfirm = true },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(ui.tr("Сбросить прогресс?", "Reset progress?")) },
            text = { Text(ui.tr("Локальные ответы, стрик и прочитанные уроки будут очищены.", "Local answers, streak, and read lessons will be cleared.")) },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetProgress()
                    showResetConfirm = false
                }) {
                    Text(ui.tr("Сбросить", "Reset"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(ui.tr("Отмена", "Cancel"))
                }
            },
        )
    }
}
