package design.tyncherov.uxtrainer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.engine.SearchEngine
import design.tyncherov.uxtrainer.core.model.Lesson
import design.tyncherov.uxtrainer.ui.components.KeglMood
import design.tyncherov.uxtrainer.ui.components.KeglPixelSprite
import design.tyncherov.uxtrainer.ui.components.WireframeSvgView
import design.tyncherov.uxtrainer.ui.state.AppUiState
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.state.OverlayScreen
import design.tyncherov.uxtrainer.ui.theme.BrandColors

@Composable
fun TopicsTabScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val sectionIds = remember(bundle) { listOf("all") + bundle.sections.map { it.id } }
    val sectionTitles = remember(bundle, ui.lang) {
        listOf(ui.tr("Все", "All")) + bundle.sections.map { it.title }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { sectionIds.size })
    val scope = rememberCoroutineScope()
    val trackById = remember(bundle) { bundle.tracks.associateBy { it.id } }
    val questionsByTrack = remember(bundle) { bundle.questions.groupBy { it.track } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        ) {
            Text(
                text = ui.tr("Темы", "Topics"),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sectionIds.forEachIndexed { idx, _ ->
                    FilterChip(
                        selected = pagerState.currentPage == idx,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        label = { Text(sectionTitles[idx]) },
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            val secId = sectionIds[page]
            val shownTracks = remember(bundle, secId) {
                if (secId == "all") bundle.tracks
                else bundle.sections.firstOrNull { it.id == secId }?.tracks?.mapNotNull { trackById[it] }.orEmpty()
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shownTracks, key = { it.id }) { track ->
                    val qs = questionsByTrack[track.id].orEmpty()
                    val mastered = qs.count { ui.progress.answers[it.id]?.lastCorrect == true }
                    val pct = if (qs.isNotEmpty()) mastered.toFloat() / qs.size else 0f

                    Surface(
                        onClick = { vm.startTrackPractice(track) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(track.emoji, style = MaterialTheme.typography.headlineSmall)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = track.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                )
                                Text(
                                    text = ui.tr("Освоено $mastered из ${qs.size}", "Mastered $mastered of ${qs.size}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun HandbookTabScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val trackById = remember(bundle) { bundle.tracks.associateBy { it.id } }
    val lessonsByTrack = remember(bundle) { bundle.lessons.groupBy { it.track } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        ) {
            Text(
                text = ui.tr("Учебник", "Handbook"),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = pagerState.currentPage == 0,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text(ui.tr("Маршрут", "Roadmap"))
                }
                SegmentedButton(
                    selected = pagerState.currentPage == 1,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text(ui.tr("По разделам", "By Section"))
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (page == 0) {
                    items(bundle.roadmapStages, key = { it.id }) { stage ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = stage.code,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    Text(stage.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = stage.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                stage.tracks.forEach { tid ->
                                    val track = trackById[tid] ?: return@forEach
                                    val list = lessonsByTrack[tid].orEmpty()
                                    val done = list.count { ui.progress.readLessons.contains(it.id) }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable { vm.openOverlay(OverlayScreen.LearnTrack(tid)) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(track.emoji, style = MaterialTheme.typography.titleMedium)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "$done / ${list.size} ${ui.tr("ур.", "lessons")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(bundle.sections, key = { it.id }) { sec ->
                        Text(
                            text = sec.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sec.tracks.forEach { tid ->
                                val track = trackById[tid] ?: return@forEach
                                val list = lessonsByTrack[tid].orEmpty()
                                if (list.isEmpty()) return@forEach
                                val done = list.count { ui.progress.readLessons.contains(it.id) }
                                Surface(
                                    onClick = { vm.openOverlay(OverlayScreen.LearnTrack(tid)) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(track.emoji, style = MaterialTheme.typography.titleLarge)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "$done / ${list.size} ${ui.tr("прочитано", "read")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun SearchTabScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val trackById = bundle.tracks.associateBy { it.id }
    val results = remember(ui.searchQuery, bundle) { SearchEngine.searchLessons(ui.searchQuery, bundle) }
    val chips = if (ui.isEn) listOf("Fitts", "contrast", "auto layout", "WCAG", "modal", "tokens")
    else listOf("Фиттс", "контраст", "автолейаут", "WCAG", "модал", "токены")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(ui.tr("Поиск", "Search"), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = ui.searchQuery,
                onValueChange = { vm.setSearchQuery(it) },
                placeholder = { Text(ui.tr("Поиск по ${bundle.lessons.size} урокам...", "Search ${bundle.lessons.size} lessons...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (ui.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = ui.tr("Очистить", "Clear"))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (ui.searchQuery.isBlank()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    chips.forEach { chip ->
                        AssistChip(
                            onClick = { vm.setSearchQuery(chip) },
                            label = { Text(chip) },
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KeglPixelSprite(mood = KeglMood.HAPPY, size = 84.dp)
                    Text(
                        text = ui.tr("Кегль найдёт любой из ${bundle.lessons.size} уроков", "Kegle can search all ${bundle.lessons.size} lessons"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (results.isEmpty()) {
            item {
                Text(
                    text = ui.tr("Ничего не нашлось. Попробуй другой запрос.", "Nothing found. Try another keyword."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(results, key = { it.id }) { lesson ->
                val track = trackById[lesson.track]
                Surface(
                    onClick = { vm.openOverlay(OverlayScreen.LessonDetail(lesson.id)) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(track?.emoji ?: "📖", style = MaterialTheme.typography.titleLarge)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = lesson.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnTrackScreen(
    trackId: String,
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val track = bundle.tracks.firstOrNull { it.id == trackId } ?: return
    val list = bundle.lessons.filter { it.track == trackId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(list.size) { index ->
                val lesson = list[index]
                val isRead = ui.progress.readLessons.contains(lesson.id)
                Surface(
                    onClick = { vm.openOverlay(OverlayScreen.LessonDetail(lesson.id, backToTrack = trackId)) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isRead) BrandColors.Success.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isRead) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = BrandColors.Success, modifier = Modifier.size(18.dp))
                            } else {
                                Text("${index + 1}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = lesson.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun parseBoldMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("\\*\\*(.+?)\\*\\*")
    var cursor = 0
    for (m in regex.findAll(raw)) {
        if (m.range.first > cursor) append(raw.substring(cursor, m.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(m.groupValues[1])
        }
        cursor = m.range.last + 1
    }
    if (cursor < raw.length) append(raw.substring(cursor))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lessonId: String,
    backToTrack: String?,
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val lesson: Lesson = bundle.lessons.firstOrNull { it.id == lessonId } ?: return
    val trackLessons = remember(bundle, lesson.track) { bundle.lessons.filter { it.track == lesson.track } }
    val currentPos = trackLessons.indexOfFirst { it.id == lessonId }
    val nextLesson = if (currentPos >= 0 && currentPos + 1 < trackLessons.size) trackLessons[currentPos + 1] else null
    val isRead = ui.progress.readLessons.contains(lessonId)
    val successCol = BrandColors.adaptiveSuccess()
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(ui.tr("Урок", "Lesson")) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (backToTrack != null) vm.openOverlay(OverlayScreen.LearnTrack(backToTrack))
                        else vm.closeOverlay()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.tr("Назад", "Back"))
                    }
                },
                actions = {
                    FilterChip(
                        selected = isRead,
                        onClick = { vm.toggleLessonRead(lessonId) },
                        label = {
                            Text(
                                text = if (isRead) ui.tr("Прочитано", "Read") else ui.tr("Отметить", "Mark read"),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = if (isRead) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
            )
        },
        bottomBar = {
            if (lesson.practice.isNotEmpty() || nextLesson != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (lesson.practice.isNotEmpty()) {
                            Button(
                                onClick = {
                                    vm.markLessonRead(lessonId)
                                    vm.startLessonPractice(lesson)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Text(
                                    text = ui.tr(
                                        "Закрепить: ${lesson.practice.size} вопр.",
                                        "Practice: ${lesson.practice.size} Q",
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }
                        if (nextLesson != null) {
                            FilledTonalButton(
                                onClick = {
                                    vm.markLessonRead(lessonId)
                                    vm.openOverlay(OverlayScreen.LessonDetail(nextLesson.id, backToTrack = backToTrack))
                                },
                                modifier = Modifier.height(52.dp),
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Text(ui.tr("Дальше", "Next"), style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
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
                Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = lesson.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(lesson.blocks.size) { idx ->
                val block = lesson.blocks[idx]
                when (block.type) {
                    "h" -> {
                        block.text?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }

                    "p" -> {
                        block.text?.let {
                            Text(
                                text = parseBoldMarkdown(it),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    "term" -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                block.term?.let { t ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = t,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                block.text?.let {
                                    Text(
                                        text = parseBoldMarkdown(it),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    "life" -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = ui.tr("Из практики", "In practice"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                                block.text?.let {
                                    Text(
                                        text = parseBoldMarkdown(it),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    "list" -> {
                        val listItems = block.items.orEmpty()
                        if (listItems.isNotEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    listItems.forEach { itemText ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 8.dp)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                            Text(
                                                text = parseBoldMarkdown(itemText),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "image" -> {
                        val asset = block.image?.let { ui.illustrations[it] }
                        if (asset != null) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    WireframeSvgView(asset = asset)
                                    block.caption?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "compare" -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                block.bad?.let { badKey ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.errorContainer,
                                        ) {
                                            Text(
                                                text = ui.tr("Плохо", "Don't"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                        WireframeSvgView(asset = ui.illustrations[badKey])
                                    }
                                }
                                block.good?.let { goodKey ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = successCol.copy(alpha = 0.16f),
                                        ) {
                                            Text(
                                                text = ui.tr("Хорошо", "Do"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = successCol,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                        WireframeSvgView(asset = ui.illustrations[goodKey])
                                    }
                                }
                                block.caption?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        block.text?.let {
                            Text(text = parseBoldMarkdown(it), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (lesson.takeaways.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = ui.tr("Запомни главное", "Key Takeaways"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            lesson.takeaways.forEach { t ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = t,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (lesson.sources.isNotEmpty()) {
                item {
                    Text(ui.tr("Первоисточники", "Sources"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lesson.sources.forEach { src ->
                            Surface(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url))) }
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(src.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
