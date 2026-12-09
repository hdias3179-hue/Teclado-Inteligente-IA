package com.example.ui.companion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiToneStyle
import com.example.data.AppLanguage
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupAndTestScreen(
  imeStatus: SystemImeStatus,
  aiTestState: AiTestUiState,
  translationTestState: AiTranslationTestState,
  toneTestState: AiToneTestState,
  aiGrammarEnabled: Boolean,
  aiToneRewriteEnabled: Boolean,
  translationEnabled: Boolean,
  translationTargetLanguage: AppLanguage,
  onOpenImeSettings: () -> Unit,
  onShowInputMethodPicker: () -> Unit,
  onRequestMicPermission: () -> Unit,
  onCorrectWithAi: (String) -> Unit,
  onTranslateWithAi: (String, AppLanguage) -> Unit,
  onRewriteToneWithAi: (String, AiToneStyle) -> Unit,
  onSelectTranslationTarget: (AppLanguage) -> Unit,
  onClearAiState: () -> Unit,
  onClearTranslationState: () -> Unit,
  onClearToneState: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var testText by rememberSaveable { mutableStateOf("") }
  val isFullyReady = imeStatus.isEnabledInSettings && imeStatus.isSelectedDefault
  val testFieldFocusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 640.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner Card
      Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_keyboard_hero_1796836452028),
            contentDescription = strings.appTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color(0x660B132B),
                    Color(0xEE0B132B),
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              color = if (isFullyReady) Color(0xFF10B981).copy(alpha = 0.22f) else Color(0xFFF59E0B).copy(alpha = 0.22f),
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isFullyReady) Color(0xFF34D399) else Color(0xFFFBBF24))
                )
                Text(
                  text = if (isFullyReady) strings.heroReady else strings.heroPending,
                  color = Color.White,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Text(
                text = strings.heroSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
              )
            }
          }
        }
      }

      // Activation Checklist
      Text(
        text = strings.activationSection,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )

      ActivationStepCard(
        stepNumber = "1",
        title = strings.step1Title,
        description = strings.step1Desc,
        icon = Icons.Filled.Settings,
        isCompleted = imeStatus.isEnabledInSettings,
        completedLabel = strings.step1Done,
        actionLabel = strings.step1Action,
        testTag = "enable_ime_button",
        onAction = onOpenImeSettings,
      )

      ActivationStepCard(
        stepNumber = "2",
        title = strings.step2Title,
        description = strings.step2Desc,
        icon = Icons.Filled.Keyboard,
        isCompleted = imeStatus.isSelectedDefault,
        completedLabel = strings.step2Done,
        actionLabel = strings.step2Action,
        testTag = "select_ime_button",
        enabled = true,
        onAction = onShowInputMethodPicker,
      )

      ActivationStepCard(
        stepNumber = "3",
        title = strings.step3Title,
        description = strings.step3Desc,
        icon = Icons.Filled.Mic,
        isCompleted = imeStatus.hasMicPermission,
        completedLabel = strings.step3Done,
        actionLabel = strings.step3Action,
        testTag = "request_mic_button",
        onAction = onRequestMicPermission,
      )

      // Live Test Area
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.TouchApp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.liveTestTitle,
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Text(
            text = strings.liveTestHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedTextField(
            value = testText,
            onValueChange = {
              testText = it
              if (aiTestState !is AiTestUiState.Idle) onClearAiState()
              if (translationTestState !is AiTranslationTestState.Idle) onClearTranslationState()
              if (toneTestState !is AiToneTestState.Idle) onClearToneState()
            },
            label = { Text(strings.liveTestPlaceholder) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(testFieldFocusRequester)
              .testTag("live_test_input"),
          )

          if (translationEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.translateToLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AppLanguage.entries.forEach { lang ->
                  FilterChip(
                    selected = lang == translationTargetLanguage,
                    onClick = { onSelectTranslationTarget(lang) },
                    label = { Text("${lang.flag} ${lang.nativeName}") },
                    modifier = Modifier.testTag("test_target_lang_${lang.code}"),
                  )
                }
              }
            }
          }

          if (aiToneRewriteEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.toneSelectPrompt,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AiToneStyle.entries.forEach { style ->
                  val label = when (style) {
                    AiToneStyle.FORMAL -> strings.toneFormal
                    AiToneStyle.FRIENDLY -> strings.toneFriendly
                    AiToneStyle.CONCISE -> strings.toneConcise
                    AiToneStyle.EXPANDED -> strings.toneExpanded
                  }
                  val isActive = (toneTestState as? AiToneTestState.Loading)?.style == style ||
                    (toneTestState as? AiToneTestState.Success)?.style == style
                  FilterChip(
                    selected = isActive,
                    enabled = testText.isNotBlank() && toneTestState !is AiToneTestState.Loading,
                    onClick = { onRewriteToneWithAi(testText, style) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("test_tone_chip_${style.storageKey}"),
                  )
                }
              }
            }
          }

          when (aiTestState) {
            AiTestUiState.Idle -> {}
            AiTestUiState.Loading -> {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Text(
                    text = strings.aiAnalyzing,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
            is AiTestUiState.Success -> {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (aiTestState.hasChanges) aiTestState.correctedText else strings.textAlreadyCorrect,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = aiTestState.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                  )
                  if (aiTestState.hasChanges) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      Button(
                        onClick = {
                          testText = aiTestState.correctedText
                          onClearAiState()
                        },
                        modifier = Modifier.testTag("apply_ai_test_button"),
                      ) {
                        Text(strings.applyCorrection)
                      }
                    }
                  }
                }
              }
            }
            is AiTestUiState.Error -> {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = aiTestState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }

          when (translationTestState) {
            AiTranslationTestState.Idle -> {}
            AiTranslationTestState.Loading -> {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Text(
                    text = strings.aiTranslating,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
            is AiTranslationTestState.Success -> {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = strings.imeTranslatedTo("${translationTestState.targetLanguage.flag} ${translationTestState.targetLanguage.nativeName}"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Text(
                    text = translationTestState.translatedText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                  ) {
                    Button(
                      onClick = {
                        testText = translationTestState.translatedText
                        onClearTranslationState()
                      },
                      modifier = Modifier.testTag("apply_translation_test_button"),
                    ) {
                      Text(strings.applyTranslation)
                    }
                  }
                }
              }
            }
            is AiTranslationTestState.Error -> {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = translationTestState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }

          when (toneTestState) {
            AiToneTestState.Idle -> {}
            is AiToneTestState.Loading -> {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Text(
                    text = strings.toneRewriting,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
            is AiToneTestState.Success -> {
              val toneLabel = when (toneTestState.style) {
                AiToneStyle.FORMAL -> strings.toneFormal
                AiToneStyle.FRIENDLY -> strings.toneFriendly
                AiToneStyle.CONCISE -> strings.toneConcise
                AiToneStyle.EXPANDED -> strings.toneExpanded
              }
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "${strings.imeToneBtn}: $toneLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = toneTestState.rewrittenText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                  ) {
                    Button(
                      onClick = {
                        testText = toneTestState.rewrittenText
                        onClearToneState()
                      },
                      modifier = Modifier.testTag("apply_tone_test_button"),
                    ) {
                      Text(strings.applyTone)
                    }
                  }
                }
              }
            }
            is AiToneTestState.Error -> {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = toneTestState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (testText.isNotEmpty()) {
              FilledTonalButton(onClick = {
                testText = ""
                onClearAiState()
                onClearTranslationState()
                onClearToneState()
              }) {
                Text(strings.clearText)
              }
            }
            if (translationEnabled) {
              FilledTonalButton(
                onClick = { onTranslateWithAi(testText, translationTargetLanguage) },
                enabled = testText.isNotBlank() && translationTestState !is AiTranslationTestState.Loading,
                modifier = Modifier.testTag("test_translate_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Translate,
                  contentDescription = null,
                  modifier = Modifier.padding(end = 6.dp).size(18.dp),
                )
                Text("${strings.translate} (${translationTargetLanguage.flag})")
              }
            }
            if (aiGrammarEnabled) {
              FilledTonalButton(
                onClick = { onCorrectWithAi(testText) },
                enabled = testText.isNotBlank() && aiTestState !is AiTestUiState.Loading,
                modifier = Modifier.testTag("test_ai_grammar_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.padding(end = 6.dp).size(18.dp),
                )
                Text(strings.fixWithAi)
              }
            }
            Button(
              onClick = {
                testFieldFocusRequester.requestFocus()
                keyboardController?.show()
              },
              modifier = Modifier.testTag("show_keyboard_test_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Keyboard,
                contentDescription = null,
                modifier = Modifier.padding(end = 6.dp).size(18.dp),
              )
              Text(strings.openKeyboard)
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ActivationStepCard(
  stepNumber: String,
  title: String,
  description: String,
  icon: ImageVector,
  isCompleted: Boolean,
  completedLabel: String,
  actionLabel: String,
  testTag: String,
  enabled: Boolean = true,
  onAction: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            if (isCompleted) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.primaryContainer
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isCompleted) Icons.Filled.CheckCircle else icon,
          contentDescription = null,
          tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$stepNumber. $title",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        if (isCompleted) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = completedLabel,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        } else {
          Button(
            onClick = onAction,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(testTag),
          ) {
            Text(actionLabel)
          }
        }
      }
    }
  }
}
