package design.tyncherov.uxtrainer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.data.TelegramSyncService
import design.tyncherov.uxtrainer.ui.components.AVATAR_PRESETS
import design.tyncherov.uxtrainer.ui.components.KeglAvatarBadge
import design.tyncherov.uxtrainer.ui.components.KeglMood
import design.tyncherov.uxtrainer.ui.components.KeglPixelSprite
import design.tyncherov.uxtrainer.ui.components.copyAvatarToInternalStorage
import design.tyncherov.uxtrainer.ui.state.AppUiState
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.theme.BrandColors

@Composable
fun OnboardingScreen(
    ui: AppUiState,
    vm: AppViewModel,
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(ui.progress.displayName) }
    var preset by remember { mutableStateOf(ui.progress.avatarPreset) }
    var customAvatar by remember { mutableStateOf(ui.progress.customAvatarUri) }
    var dailyGoal by remember { mutableIntStateOf(ui.progress.streak.dailyGoal) }
    var syncCode by remember { mutableStateOf("") }
    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            copyAvatarToInternalStorage(context, uri)?.let { customAvatar = it }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Expressive step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (i <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding-step",
            ) { current ->
                when (current) {
                    0 -> Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                                .background(BrandColors.KeglMint),
                            contentAlignment = Alignment.Center,
                        ) {
                            KeglPixelSprite(mood = KeglMood.CELEBRATE, size = 104.dp)
                        }
                        Spacer(Modifier.height(28.dp))
                        Text(
                            text = ui.tr("UX-тренажёр", "UX Trainer"),
                            style = MaterialTheme.typography.displaySmall,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = ui.tr(
                                "25 тем, 174 урока и 1 586 вопросов по UX/UI, Figma и гайдлайнам. Работает оффлайн и бесплатно навсегда.",
                                "25 topics, 174 lessons, and 1,586 questions on UX/UI, Figma, and guidelines. Offline and free forever.",
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        KeglAvatarBadge(presetId = preset, customAvatarUri = customAvatar, size = 84.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = ui.tr("Познакомимся", "Set up your profile"),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Spacer(Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AVATAR_PRESETS.forEach { (id, color) ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .then(
                                            if (customAvatar == null && id == preset) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            preset = id
                                            customAvatar = null
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    KeglPixelSprite(mood = KeglMood.HAPPY, presetId = id, size = 40.dp)
                                }
                            }
                            FilledTonalIconButton(
                                onClick = { avatarPicker.launch("image/*") },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = ui.tr("Фото из галереи", "Pick from gallery"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(32) },
                            label = { Text(ui.tr("Твоё имя или ник", "Your name or nickname")) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = ui.tr("Дневная цель", "Daily goal"),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.align(Alignment.Start),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf(
                                5 to ui.tr("5 вопр.", "5 Q"),
                                10 to ui.tr("10 вопр.", "10 Q"),
                                20 to ui.tr("20 вопр.", "20 Q"),
                            ).forEach { (count, label) ->
                                FilterChip(
                                    selected = dailyGoal == count,
                                    onClick = { dailyGoal = count },
                                    label = {
                                        Text(
                                            text = label,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Center,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                )
                            }
                        }
                    }

                    else -> Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(BrandColors.TelegramBlue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = ui.tr("Синхронизация с Telegram", "Sync with Telegram"),
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = ui.tr(
                                "Если уже занимаешься в @uxuitrainer_bot, перенесём твой стрик и прогресс. Можно пропустить и подключить позже в Настройках.",
                                "Already practicing in @uxuitrainer_bot? Sync your streak and progress. You can skip and connect later in Settings.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        FilledTonalButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TelegramSyncService.BOT_LINK_URL)))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text(ui.tr("Получить код в @uxuitrainer_bot", "Get code in @uxuitrainer_bot"))
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = syncCode,
                                onValueChange = { syncCode = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text(ui.tr("6-значный код", "6-digit code")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { vm.linkWithTelegram(syncCode) },
                                enabled = syncCode.length == 6 && !ui.isSyncing,
                                modifier = Modifier.height(54.dp),
                            ) {
                                Text(if (ui.isSyncing) "..." else ui.tr("Связать", "Link"))
                            }
                        }
                        ui.syncError?.let { err ->
                            Spacer(Modifier.height(8.dp))
                            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (step > 0) {
                    FilledTonalIconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.tr("Назад", "Back"))
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            vm.completeOnboarding(name, preset, customAvatar, dailyGoal)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = when (step) {
                            0 -> ui.tr("Начать", "Get Started")
                            1 -> ui.tr("Продолжить", "Continue")
                            else -> if (ui.isTelegramLinked) ui.tr("Готово", "Finish") else ui.tr("Пропустить и начать", "Skip and Start")
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
