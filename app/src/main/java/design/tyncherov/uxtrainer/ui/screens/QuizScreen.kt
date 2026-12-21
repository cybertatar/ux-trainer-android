package design.tyncherov.uxtrainer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.engine.DiagnosticEngine
import design.tyncherov.uxtrainer.core.model.IllustrationAsset
import design.tyncherov.uxtrainer.core.model.Question
import design.tyncherov.uxtrainer.core.model.QuizGrade
import design.tyncherov.uxtrainer.ui.components.KeglResultScene
import design.tyncherov.uxtrainer.ui.components.ShareCardGenerator
import design.tyncherov.uxtrainer.ui.components.WireframeSvgView
import design.tyncherov.uxtrainer.ui.state.AppUiState
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.state.QuizMode
import design.tyncherov.uxtrainer.ui.state.QuizSession
import design.tyncherov.uxtrainer.ui.theme.BrandColors
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    session: QuizSession,
    ui: AppUiState,
    vm: AppViewModel,
) {
    var index by remember(session) { mutableIntStateOf(0) }
    var checked by remember(session) { mutableStateOf(false) }
    var isCurrentCorrect by remember(session) { mutableStateOf(false) }
    val results = remember(session) { mutableStateListOf<Boolean>() }
    var finished by remember(session) { mutableStateOf(false) }

    // Per-question selection state
    var selectedOption by remember(session, index) { mutableStateOf<Int?>(null) }
    val selectedMulti = remember(session, index) { mutableStateListOf<Int>() }
    val selectedOrder = remember(session, index) { mutableStateListOf<Int>() }
    var sliderVal by remember(session, index) {
        val q = session.questions.getOrNull(index)
        val init = if (q?.min != null && q.max != null) ((q.min + q.max) / 2.0).toFloat() else 0f
        mutableFloatStateOf(init)
    }
    var sliderMoved by remember(session, index) { mutableStateOf(false) }

    // Match mechanic state: map of leftIdx -> rightIdx
    var activeLeftMatch by remember(session, index) { mutableStateOf<Int?>(null) }
    val matchedPairs = remember(session, index) { mutableStateMapOf<Int, Int>() }

    // Hotspot / Spot tap points in SVG coordinate space
    var hotspotTap by remember(session, index) { mutableStateOf<Offset?>(null) }
    val spotTaps = remember(session, index) { mutableStateListOf<Offset>() }

    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    if (finished) {
        val correctCount = results.count { it }
        val totalCount = results.size.coerceAtLeast(1)
        val pct = (correctCount.toDouble() / totalCount * 100.0).roundToInt()
        val grade = QuizGrade.from(pct)
        val isExam = session.mode is QuizMode.Exam
        val statusColor = if (grade.isPositive) BrandColors.adaptiveSuccess() else BrandColors.adaptiveFlame()

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                ShareCardGenerator.shareQuizResultCard(
                                    context = context,
                                    title = session.mode.title(ui.lang),
                                    pct = pct,
                                    correct = correctCount,
                                    total = totalCount,
                                    gradeTitle = grade.title(ui.lang),
                                    lang = ui.lang,
                                )
                            },
                            modifier = Modifier.size(54.dp),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = ui.tr("Поделиться", "Share"))
                        }
                        Button(
                            onClick = { vm.closeOverlay() },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Text(ui.tr("Продолжить", "Continue"), style = MaterialTheme.typography.titleSmall)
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KeglResultScene(positive = grade.isPositive, lang = ui.lang)
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = if (isExam) DiagnosticEngine.theoryLevelLabel(pct, ui.lang) else grade.title(ui.lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                            Text("$pct%", style = MaterialTheme.typography.displaySmall)
                            Text(
                                text = grade.subtitle(ui.lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard(ui.tr("Верно", "Correct"), "$correctCount/$totalCount", Modifier.weight(1f))
                        StatMiniCard(ui.tr("Точность", "Accuracy"), "$pct%", Modifier.weight(1f))
                        StatMiniCard(ui.tr("Стрик", "Streak"), "${ui.progress.streak.current} ${ui.tr("дн.", "d")}", Modifier.weight(1f))
                    }
                }

                // Study links & authoritative source articles (just like Mini App)
                val mistakes = session.questions.filterIndexed { i, _ -> results.getOrNull(i) == false }
                val allLessons = ui.content?.lessons.orEmpty()
                if (mistakes.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = ui.tr("Что подтянуть", "What to review"),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = ui.tr(
                                    "Эти вопросы вернутся на повторение завтра. Пока можно открыть урок или первоисточник.",
                                    "These questions will return for review tomorrow. Read the lesson or original source below.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    items(mistakes.size) { mIdx ->
                        val mq = mistakes[mIdx]
                        val relatedLesson = allLessons.firstOrNull { l ->
                            l.practice.contains(mq.id) || (l.track == mq.track && l.topics.contains(mq.topic))
                        }
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = mq.topic,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                if (mq.summary.isNotBlank()) {
                                    Text(mq.summary, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (relatedLesson != null) {
                                    Surface(
                                        onClick = {
                                            vm.openOverlay(
                                                design.tyncherov.uxtrainer.ui.state.OverlayScreen.LessonDetail(relatedLesson.id)
                                            )
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ui.tr("Урок в учебнике", "Handbook lesson"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                                )
                                                Text(
                                                    text = relatedLesson.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                }
                                mq.links.forEach { link ->
                                    Surface(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url))) }
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = link.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val uniqueLinks = session.questions.flatMap { it.links }.distinctBy { it.url }.take(6)
                    if (uniqueLinks.isNotEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = ui.tr("Почитать по теме", "Further reading"),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    uniqueLinks.forEach { link ->
                                        Surface(
                                            onClick = {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url))) }
                                            },
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = link.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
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
        return
    }

    val q: Question = session.questions.getOrNull(index) ?: return
    val shuffledIndices = remember(q.id) {
        val count = q.options?.size ?: q.items?.size ?: 0
        (0 until count).shuffled()
    }
    val shuffledRightMatch = remember(q.id) {
        val count = q.pairs?.size ?: 0
        (0 until count).shuffled()
    }

    val targetAsset: IllustrationAsset? = q.image?.let { ui.illustrations[it] }

    fun pointInZone(pt: Offset, rect: List<Double>, pad: Double = 14.0): Boolean {
        if (rect.size < 4) return false
        val x = rect[0]
        val y = rect[1]
        val w = rect[2]
        val h = rect[3]
        return pt.x >= (x - pad) && pt.x <= (x + w + pad) && pt.y >= (y - pad) && pt.y <= (y + h + pad)
    }

    val hasSelection = when (q.kind) {
        "multi" -> selectedMulti.isNotEmpty()
        "order" -> q.items != null && selectedOrder.size == q.items.size
        "slider" -> sliderMoved
        "match" -> q.pairs != null && matchedPairs.size == q.pairs.size
        "hotspot" -> hotspotTap != null
        "spot" -> spotTaps.size >= (q.zones?.size ?: 1)
        else -> selectedOption != null
    }

    fun checkAnswer() {
        val correct = when (q.kind) {
            "multi" -> {
                val expected = q.correctIndices.toSet()
                selectedMulti.toSet() == expected && expected.isNotEmpty()
            }
            "order" -> selectedOrder.indices.all { i -> selectedOrder[i] == i }
            "slider" -> {
                val target = q.target ?: 0.0
                val tol = q.tolerance ?: 0.0
                abs(sliderVal.toDouble() - target) <= tol + 1e-6
            }
            "match" -> {
                val count = q.pairs?.size ?: 0
                count > 0 && (0 until count).all { i -> matchedPairs[i] == i }
            }
            "hotspot" -> {
                val pt = hotspotTap
                val rect = q.zone?.let { targetAsset?.zones?.get(it) }
                pt != null && rect != null && pointInZone(pt, rect)
            }
            "spot" -> {
                val zoneNames = q.zones.orEmpty()
                val rects = zoneNames.mapNotNull { targetAsset?.zones?.get(it) }
                rects.isNotEmpty() && rects.all { rect -> spotTaps.any { pt -> pointInZone(pt, rect) } }
            }
            else -> selectedOption == (q.correctIndex ?: 0)
        }
        isCurrentCorrect = correct
        checked = true
        results.add(correct)
        haptics.performHapticFeedback(if (correct) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
        vm.recordAnswer(q.id, correct)
    }

    fun nextQuestion() {
        if (index + 1 >= session.questions.size) {
            val correctCount = results.count { it }
            val pct = (correctCount.toDouble() / results.size.coerceAtLeast(1) * 100.0).roundToInt()
            vm.recordQuizCompletion(
                perfect = correctCount == results.size,
                isExam = session.mode is QuizMode.Exam,
                passed = pct >= 70,
            )
            finished = true
        } else {
            index += 1
            checked = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "${index + 1} / ${session.questions.size}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { vm.closeOverlay() }) {
                        Icon(Icons.Rounded.Close, contentDescription = ui.tr("Закрыть", "Close"))
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = { if (checked) nextQuestion() else checkAnswer() },
                        enabled = checked || hasSelection,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Text(
                            text = if (!checked) ui.tr("Проверить", "Check")
                            else if (index + 1 >= session.questions.size) ui.tr("Завершить", "Finish")
                            else ui.tr("Дальше", "Next"),
                            style = MaterialTheme.typography.titleSmall,
                        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LinearProgressIndicator(
                    progress = { (index + if (checked) 1 else 0).toFloat() / session.questions.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                )
            }

            // Question text
            item {
                Text(q.text, style = MaterialTheme.typography.titleLarge)
            }

            // Interactive hotspot / spot illustration OR passive illustration
            if (q.kind == "hotspot" || q.kind == "spot") {
                if (targetAsset != null) {
                    item {
                        val neededCount = if (q.kind == "spot") (q.zones?.size ?: 1) else 1
                        val highlightZones = if (checked) {
                            if (q.kind == "hotspot") listOfNotNull(q.zone?.let { targetAsset.zones[it] })
                            else q.zones.orEmpty().mapNotNull { targetAsset.zones[it] }
                        } else emptyList()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (q.kind == "spot") {
                                    ui.tr("Отмечено: ${spotTaps.size} из $neededCount", "Marked: ${spotTaps.size} of $neededCount")
                                } else {
                                    ui.tr("Нажми прямо на проблемную область на макете", "Tap directly on the issue area in the wireframe")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            InteractiveHotspotWireframe(
                                asset = targetAsset,
                                pins = if (q.kind == "hotspot") listOfNotNull(hotspotTap) else spotTaps.toList(),
                                highlightZones = highlightZones,
                                enabled = !checked,
                                onTapSvgPoint = { pt ->
                                    if (q.kind == "hotspot") {
                                        hotspotTap = pt
                                    } else {
                                        if (spotTaps.size < neededCount) {
                                            spotTaps.add(pt)
                                        } else {
                                            spotTaps[spotTaps.lastIndex] = pt
                                        }
                                    }
                                },
                            )
                            if (q.kind == "spot" && !checked && spotTaps.isNotEmpty()) {
                                TextButton(onClick = { spotTaps.clear() }) {
                                    Text(ui.tr("Сбросить отметки", "Clear marks"))
                                }
                            }
                        }
                    }
                }
            } else {
                q.image?.let { imgKey ->
                    item {
                        WireframeSvgView(asset = ui.illustrations[imgKey])
                    }
                }
            }

            // Interactive answer mechanics
            when (q.kind) {
                "hotspot", "spot" -> Unit // Handled directly on the wireframe above

                "slider" -> {
                    item {
                        val minV = (q.min ?: 0.0).toFloat()
                        val maxV = (q.max ?: 100.0).toFloat()
                        val unit = q.unit.orEmpty()
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${sliderVal.roundToInt()}$unit",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Slider(
                                    value = sliderVal,
                                    onValueChange = {
                                        if (!checked) {
                                            sliderVal = it
                                            sliderMoved = true
                                        }
                                    },
                                    valueRange = minV..maxV,
                                    enabled = !checked,
                                )
                            }
                        }
                    }
                }

                "match" -> {
                    val pairs = q.pairs.orEmpty()
                    item {
                        Text(
                            text = ui.tr("Выбери элемент слева, затем его пару справа", "Pick an item on the left, then its match on the right"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(pairs.size) { rowIdx ->
                        val leftLabel = pairs[rowIdx].getOrNull(0).orEmpty()
                        val rightOrigIdx = shuffledRightMatch.getOrElse(rowIdx) { rowIdx }
                        val rightLabel = pairs.getOrNull(rightOrigIdx)?.getOrNull(1).orEmpty()
                        val isLeftActive = activeLeftMatch == rowIdx
                        val assignedRight = matchedPairs[rowIdx]
                        val matchedByLeft = matchedPairs.entries.firstOrNull { it.value == rightOrigIdx }?.key

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val leftBorder = when {
                                checked && assignedRight == rowIdx -> BrandColors.Success
                                checked && assignedRight != rowIdx -> MaterialTheme.colorScheme.error
                                isLeftActive -> MaterialTheme.colorScheme.primary
                                assignedRight != null -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                onClick = { if (!checked) activeLeftMatch = rowIdx },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isLeftActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.5.dp, leftBorder, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${rowIdx + 1}. $leftLabel", style = MaterialTheme.typography.bodyMedium)
                                    if (assignedRight != null) {
                                        Text(
                                            text = "→ ${('A' + shuffledRightMatch.indexOf(assignedRight))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            val rightBorder = when {
                                checked && matchedByLeft == rightOrigIdx -> BrandColors.Success
                                checked && matchedByLeft != null -> MaterialTheme.colorScheme.error
                                matchedByLeft != null -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                onClick = {
                                    if (!checked && activeLeftMatch != null) {
                                        matchedPairs[activeLeftMatch!!] = rightOrigIdx
                                        activeLeftMatch = null
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .border(1.5.dp, rightBorder, MaterialTheme.shapes.medium),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${('A' + rowIdx)}. $rightLabel", style = MaterialTheme.typography.bodySmall)
                                    if (matchedByLeft != null) {
                                        Text(
                                            text = "#${matchedByLeft + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "order" -> {
                    val items = q.items.orEmpty()
                    items(shuffledIndices.size) { pos ->
                        val orig = shuffledIndices[pos]
                        val pickPos = selectedOrder.indexOf(orig)
                        Surface(
                            onClick = {
                                if (!checked) {
                                    if (pickPos >= 0) selectedOrder.removeAt(pickPos) else selectedOrder.add(orig)
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (pickPos >= 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(if (pickPos >= 0) "${pickPos + 1}" else "", style = MaterialTheme.typography.labelLarge)
                                }
                                Text(items[orig], style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                "multi" -> {
                    val opts = q.options.orEmpty()
                    val isImgOpts = q.images == true
                    items(shuffledIndices.size) { pos ->
                        val orig = shuffledIndices[pos]
                        val picked = selectedMulti.contains(orig)
                        val isExpected = q.correctIndices.contains(orig)
                        val borderCol = when {
                            !checked && picked -> MaterialTheme.colorScheme.primary
                            checked && isExpected -> BrandColors.Success
                            checked && picked && !isExpected -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(1.5.dp, borderCol, MaterialTheme.shapes.medium)
                                .clickable(enabled = !checked) {
                                    if (picked) selectedMulti.remove(orig) else selectedMulti.add(orig)
                                }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Checkbox(checked = picked, onCheckedChange = null)
                                if (isImgOpts) {
                                    Text("${('A' + pos)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    Text(opts[orig], style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                }
                            }
                            if (isImgOpts) {
                                WireframeSvgView(asset = ui.illustrations[opts[orig]])
                            }
                        }
                    }
                }

                "image-choice" -> {
                    val opts = q.options.orEmpty()
                    val correctIdx = q.correctIndex ?: 0
                    items(shuffledIndices.size) { pos ->
                        val orig = shuffledIndices[pos]
                        val picked = selectedOption == orig
                        val borderCol = when {
                            !checked && picked -> MaterialTheme.colorScheme.primary
                            checked && orig == correctIdx -> BrandColors.Success
                            checked && picked && orig != correctIdx -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(2.dp, borderCol, MaterialTheme.shapes.large)
                                .clickable(enabled = !checked) { selectedOption = orig }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "${('A' + pos)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = ui.tr("Вариант ${('A' + pos)}", "Option ${('A' + pos)}"),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            WireframeSvgView(asset = ui.illustrations[opts[orig]])
                        }
                    }
                }

                else -> {
                    val opts = q.options.orEmpty()
                    val correctIdx = q.correctIndex ?: 0
                    items(shuffledIndices.size) { pos ->
                        val orig = shuffledIndices[pos]
                        val picked = selectedOption == orig
                        val borderCol = when {
                            !checked && picked -> MaterialTheme.colorScheme.primary
                            checked && orig == correctIdx -> BrandColors.Success
                            checked && picked && orig != correctIdx -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val bgCol = when {
                            !checked && picked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            checked && orig == correctIdx -> BrandColors.Success.copy(alpha = 0.14f)
                            checked && picked && orig != correctIdx -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(bgCol)
                                .border(1.5.dp, borderCol, MaterialTheme.shapes.medium)
                                .clickable(enabled = !checked) { selectedOption = orig }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "${('A' + pos)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(opts[orig], style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Explanation feedback card
            if (checked) {
                item {
                    val feedbackColor = if (isCurrentCorrect) BrandColors.adaptiveSuccess() else MaterialTheme.colorScheme.error
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = feedbackColor.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isCurrentCorrect) ui.tr("Верно!", "Correct!") else ui.tr("Не совсем", "Not quite"),
                                style = MaterialTheme.typography.titleMedium,
                                color = feedbackColor,
                            )
                            if (q.summary.isNotBlank()) {
                                Text(q.summary, style = MaterialTheme.typography.titleSmall)
                            }
                            if (q.explanation.isNotBlank()) {
                                Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                            }
                            q.fix?.let { fixKey ->
                                WireframeSvgView(asset = ui.illustrations[fixKey])
                            }
                            if (q.links.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                q.links.forEach { link ->
                                    Surface(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url))) }
                                        },
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = link.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InteractiveHotspotWireframe(
    asset: IllustrationAsset,
    pins: List<Offset>,
    highlightZones: List<List<Double>>,
    enabled: Boolean,
    onTapSvgPoint: (Offset) -> Unit,
) {
    val primaryCol = MaterialTheme.colorScheme.primary
    val aspect = (asset.w.toFloat() / asset.h.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.4f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(MaterialTheme.shapes.large)
            .pointerInput(enabled, asset) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val svgX = (offset.x / size.width.coerceAtLeast(1)) * asset.w
                    val svgY = (offset.y / size.height.coerceAtLeast(1)) * asset.h
                    onTapSvgPoint(Offset(svgX, svgY))
                }
            },
    ) {
        WireframeSvgView(asset = asset, modifier = Modifier.fillMaxSize())
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width / asset.w.coerceAtLeast(1)
            val scaleY = size.height / asset.h.coerceAtLeast(1)

            // Draw revealed target zones after checking
            highlightZones.forEach { z ->
                if (z.size >= 4) {
                    val left = (z[0] * scaleX).toFloat()
                    val top = (z[1] * scaleY).toFloat()
                    val width = (z[2] * scaleX).toFloat()
                    val height = (z[3] * scaleY).toFloat()
                    drawRoundRect(
                        color = BrandColors.Success.copy(alpha = 0.24f),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = BrandColors.Success,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 4f),
                    )
                }
            }

            // Draw user tap pins
            pins.forEach { pt ->
                val cx = pt.x * scaleX
                val cy = pt.y * scaleY
                drawCircle(color = primaryCol.copy(alpha = 0.25f), radius = 26f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = 12f, center = Offset(cx, cy))
                drawCircle(color = primaryCol, radius = 8f, center = Offset(cx, cy))
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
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
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
