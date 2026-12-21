package design.tyncherov.uxtrainer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.ui.components.KeglAvatarBadge
import design.tyncherov.uxtrainer.ui.state.AppUiState
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.state.OverlayScreen
import design.tyncherov.uxtrainer.ui.theme.BrandColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTabScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    val bundle = ui.content ?: return
    val unlockedAwards = ui.awards.count { it.unlocked }
    val nextLesson = bundle.lessons.firstOrNull { !ui.progress.readLessons.contains(it.id) }
    val trackById = bundle.tracks.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Expressive Top Bar: Profile chip + Settings gear
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { vm.openOverlay(OverlayScreen.Profile) }
                        .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KeglAvatarBadge(
                        presetId = ui.progress.avatarPreset,
                        customAvatarUri = ui.progress.customAvatarUri,
                        size = 46.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ui.resolvedDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = if (unlockedAwards > 0) {
                                ui.tr("Награды: $unlockedAwards из ${ui.awards.size}", "Awards: $unlockedAwards of ${ui.awards.size}")
                            } else {
                                ui.tr("Профиль и награды", "Profile and awards")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { vm.openOverlay(OverlayScreen.Settings) },
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = ui.tr("Настройки", "Settings"),
                    )
                }
            }
        }

        // 2. Streak & 7-day circular tracker card
        item {
            Surface(
                onClick = { vm.openOverlay(OverlayScreen.Calendar) },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(BrandColors.Flame.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = BrandColors.Flame,
                                )
                            }
                            Column {
                                Text(
                                    text = ui.tr(
                                        "${ui.progress.streak.current} дн. подряд",
                                        "${ui.progress.streak.current} day streak",
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = ui.tr(
                                        "Сегодня: ${ui.progress.streak.dailyAnsweredCount}/${ui.progress.streak.dailyGoal}",
                                        "Today: ${ui.progress.streak.dailyAnsweredCount}/${ui.progress.streak.dailyGoal}",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${ui.progress.streak.freezesAvailable}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ui.weekSlots.forEach { slot ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                slot.active -> MaterialTheme.colorScheme.primary
                                                slot.frozen -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        )
                                        .then(
                                            if (slot.isToday && !slot.active) Modifier.border(2.dp, BrandColors.Flame, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (slot.active) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else if (slot.frozen) {
                                        Icon(
                                            Icons.Rounded.AcUnit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slot.isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Expressive Hero Practice Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = ui.tr("ЕЖЕДНЕВНАЯ ПРАКТИКА", "DAILY PRACTICE"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = ui.tr("Быстрая разминка", "Quick Warm-up"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = ui.tr(
                            "5 коротких вопросов с умным подбором. Работает полностью оффлайн.",
                            "5 curated questions with spaced repetition. Works completely offline.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { vm.startDailyMix(5) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(ui.tr("Начать разминку", "Start Warm-up"), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // 4. Mistake Review card (if any due)
        if (ui.dueQuestions.isNotEmpty()) {
            item {
                Surface(
                    onClick = { vm.startReview() },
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(BrandColors.Flame.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BrandColors.Flame)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ui.tr("Повторение ошибок", "Mistake Review"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = ui.tr(
                                    "${ui.dueQuestions.size} вопросов ждут повторения",
                                    "${ui.dueQuestions.size} questions due for review",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 5. Continue Roadmap + 5-Stage Progress card
        if (nextLesson != null) {
            item {
                val track = trackById[nextLesson.track]
                val activeStageIdx = bundle.roadmapStages.indexOfFirst { st -> st.tracks.contains(nextLesson.track) }.coerceAtLeast(0)
                val activeStage = bundle.roadmapStages.getOrNull(activeStageIdx)
                val stageLessons = bundle.lessons.filter { activeStage?.tracks?.contains(it.track) == true }
                val stageDone = stageLessons.count { ui.progress.readLessons.contains(it.id) }
                val stagePct = if (stageLessons.isNotEmpty()) stageDone.toFloat() / stageLessons.size else 0f

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = ui.tr("Продолжить маршрут", "Continue Roadmap"),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(onClick = { vm.selectTab(design.tyncherov.uxtrainer.ui.state.MainTab.HANDBOOK) }) {
                        Text(ui.tr("Учебник ›", "Handbook ›"))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Surface(
                    onClick = { vm.openOverlay(OverlayScreen.LessonDetail(nextLesson.id, backToTrack = nextLesson.track)) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (bundle.roadmapStages.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                bundle.roadmapStages.forEachIndexed { idx, st ->
                                    val isCurrent = idx == activeStageIdx
                                    val isDone = idx < activeStageIdx
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.primary
                                            isDone -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    ) {
                                        Text(
                                            text = st.code,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when {
                                                isCurrent -> MaterialTheme.colorScheme.onPrimary
                                                isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            if (activeStage != null) {
                                LinearProgressIndicator(
                                    progress = { stagePct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(track?.emoji ?: "📖", style = MaterialTheme.typography.titleLarge)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nextLesson.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track?.title ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 6. Distinct Knowledge Check (50-question UX Theory Exam)
        item {
            Text(
                text = ui.tr("Проверка знаний", "Knowledge Check"),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                BrandColors.ExamIndigo.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.surfaceContainer,
                            )
                        )
                    )
                    .clickable { vm.setShowExamIntro(true) }
                    .padding(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(BrandColors.ExamIndigo.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = BrandColors.ExamIndigo)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = ui.tr("Экзамен по теории UX", "UX Theory Exam"),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = ui.tr("50 вопросов по всем 25 темам, около 15 мин", "50 questions across all 25 topics, ~15 min"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (ui.showExamIntro) {
        val examSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.setShowExamIntro(false) },
            sheetState = examSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = ui.tr("Экзамен по теории UX", "UX Theory Exam"),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = ui.tr(
                        "Тебя ждут 50 вопросов, по 2 из каждой из 25 тем. Результат покажет уровень именно теоретической базы (не грейд в резюме) и обновит твой 6-осевой радар навыков.",
                        "You will face 50 questions, 2 from each of all 25 topics. Your score reflects theoretical knowledge (not a job title) and updates your 6-axis skill radar.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { vm.startExam() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(ui.tr("Начать экзамен", "Start Exam"))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
