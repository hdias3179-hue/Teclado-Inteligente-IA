package com.example.ui.companion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSoundStyle
import com.example.data.OneHandedMode
import com.example.ui.i18n.LocalAppStrings

@Composable
fun SettingsScreen(
  settings: KeyboardSettings,
  clipboardCount: Int,
  onToggleSetting: (String, Boolean) -> Unit,
  onSelectAppLanguage: (AppLanguage) -> Unit,
  onSelectOneHandedMode: (OneHandedMode) -> Unit,
  onSelectSoundStyle: (KeyboardSoundStyle) -> Unit,
  onClearLearnedWords: () -> Unit,
  onClearClipboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var showLanguageDialog by remember { mutableStateOf(false) }

  if (showLanguageDialog) {
    LanguagePickerDialog(
      selectedLanguage = settings.appLanguage,
      onSelectLanguage = onSelectAppLanguage,
      onDismiss = { showLanguageDialog = false },
    )
  }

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
      SectionHeader(icon = Icons.Filled.Language, title = strings.appLanguageSection)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { showLanguageDialog = true }
          .testTag("settings_app_language_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = settings.appLanguage.flag,
            fontSize = 26.sp,
          )
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.appLanguageTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = strings.appLanguageSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = settings.appLanguage.nativeName,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = strings.chooseLanguageDialogTitle,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      SectionHeader(icon = Icons.Filled.Spellcheck, title = strings.intelligenceSection)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
          SettingSwitchRow(
            title = strings.autoSpellTitle,
            subtitle = strings.autoSpellSubtitle,
            checked = settings.autoSpellCheck,
            testTag = "switch_auto_spell",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_AUTO_SPELL, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.autoGrammarTitle,
            subtitle = strings.autoGrammarSubtitle,
            checked = settings.autoGrammarCheck,
            testTag = "switch_auto_grammar",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_AUTO_GRAMMAR, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.aiGrammarTitle,
            subtitle = strings.aiGrammarSubtitle,
            checked = settings.aiGrammarEnabled,
            testTag = "switch_ai_grammar",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_AI_GRAMMAR, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.aiToneTitle,
            subtitle = strings.aiToneSubtitle,
            checked = settings.aiToneRewriteEnabled,
            testTag = "switch_ai_tone_rewrite",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_AI_TONE_REWRITE, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.aiTranslateTitle,
            subtitle = strings.aiTranslateSubtitle,
            checked = settings.translationEnabled,
            testTag = "switch_ai_translate",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_TRANSLATION_ENABLED, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.wordSuggestionsTitle,
            subtitle = strings.wordSuggestionsSubtitle,
            checked = settings.wordSuggestions,
            testTag = "switch_word_suggestions",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_WORD_SUGGESTIONS, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.learnWordsTitle,
            subtitle = strings.learnWordsSubtitle,
            checked = settings.learnTypedWords,
            testTag = "switch_learn_words",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_LEARN_WORDS, it) },
          )
        }
      }

      SectionHeader(icon = Icons.Filled.AutoFixHigh, title = strings.typingSection)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
          SettingSwitchRow(
            title = strings.clipboardEnabledTitle,
            subtitle = strings.clipboardEnabledSubtitle,
            checked = settings.clipboardEnabled,
            testTag = "switch_clipboard_history",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_CLIPBOARD_ENABLED, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.spaceCursorTitle,
            subtitle = strings.spaceCursorSubtitle,
            checked = settings.spaceCursorControlEnabled,
            testTag = "switch_space_cursor_control",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_SPACE_CURSOR_CONTROL, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.autoCapTitle,
            subtitle = strings.autoCapSubtitle,
            checked = settings.autoCapitalize,
            testTag = "switch_auto_capitalize",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_AUTO_CAPITALIZE, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = strings.oneHandedTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = strings.oneHandedSubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_one_handed_chips"),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OneHandedMode.entries.forEach { mode ->
                val label = when (mode) {
                  OneHandedMode.OFF -> strings.oneHandedOff
                  OneHandedMode.LEFT -> strings.oneHandedLeft
                  OneHandedMode.RIGHT -> strings.oneHandedRight
                }
                FilterChip(
                  selected = settings.oneHandedMode == mode,
                  onClick = { onSelectOneHandedMode(mode) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("settings_one_handed_${mode.storageKey}"),
                )
              }
            }
          }
        }
      }

      SectionHeader(icon = Icons.Filled.Mic, title = strings.voiceSoundSection)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
          SettingSwitchRow(
            title = strings.voiceTypingTitle,
            subtitle = strings.voiceTypingSubtitle,
            checked = settings.voiceTypingEnabled,
            testTag = "switch_voice_typing",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_VOICE_TYPING, it) },
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.soundTitle,
            subtitle = strings.soundSubtitle,
            checked = settings.soundFeedback,
            testTag = "switch_sound",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_SOUND, it) },
          )
          if (settings.soundFeedback) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.soundStyleLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .testTag("settings_sound_style_chips"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                KeyboardSoundStyle.entries.forEach { style ->
                  val label = when (style) {
                    KeyboardSoundStyle.CLASSIC -> strings.soundStyleClassic
                    KeyboardSoundStyle.MECHANICAL -> strings.soundStyleMechanical
                    KeyboardSoundStyle.MODERN -> strings.soundStyleModern
                    KeyboardSoundStyle.WOOD -> strings.soundStyleWood
                    KeyboardSoundStyle.BUBBLE -> strings.soundStyleBubble
                  }
                  FilterChip(
                    selected = settings.soundStyle == style,
                    onClick = { onSelectSoundStyle(style) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("sound_style_chip_${style.storageKey}"),
                  )
                }
              }
            }
          }
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingSwitchRow(
            title = strings.hapticTitle,
            subtitle = strings.hapticSubtitle,
            checked = settings.hapticFeedback,
            testTag = "switch_haptic",
            onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_HAPTIC, it) },
          )
        }
      }

      SectionHeader(icon = Icons.Filled.TextFields, title = strings.personalDictSection)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.learnedWordsCount(settings.learnedWords.size),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = strings.personalDictSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
              onClick = onClearLearnedWords,
              enabled = settings.learnedWords.isNotEmpty(),
              modifier = Modifier.testTag("clear_learned_words_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.padding(end = 6.dp),
              )
              Text(strings.clearDict)
            }
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${strings.clipboardTitle} ($clipboardCount)",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = strings.clipboardEnabledSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
              onClick = onClearClipboard,
              enabled = clipboardCount > 0,
              modifier = Modifier.testTag("settings_clear_clipboard_button"),
            ) {
              Text(strings.clipboardClearUnpinned)
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
