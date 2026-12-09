package com.example.ui.companion

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiToneStyle
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.KeyboardBackgroundType
import com.example.data.KeyboardHeightMode
import com.example.data.KeyboardPreferencesRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeId
import com.example.data.OneHandedMode
import com.example.ime.EnterActionType
import com.example.ime.KeyboardMode
import com.example.ime.KeyboardUiState
import com.example.ime.ShiftState
import com.example.ime.nlp.SuggestionItem
import com.example.ime.ui.KeyboardCallbacks
import com.example.ime.ui.SmartKeyboardView
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KeyboardThemes

@Composable
fun ThemesScreen(
  settings: KeyboardSettings,
  onSelectTheme: (KeyboardThemeId) -> Unit,
  onSelectHeightMode: (KeyboardHeightMode) -> Unit,
  onSelectOneHandedMode: (OneHandedMode) -> Unit,
  onToggleSetting: (String, Boolean) -> Unit,
  onPickBackgroundMedia: (Uri, KeyboardBackgroundType) -> Unit,
  onBackgroundDimChange: (Float) -> Unit,
  onClearBackgroundMedia: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPickBackgroundMedia(uri, KeyboardBackgroundType.IMAGE)
    }
  }

  val videoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPickBackgroundMedia(uri, KeyboardBackgroundType.VIDEO)
    }
  }

  val previewState = KeyboardUiState(
    mode = KeyboardMode.LETTERS,
    shiftState = ShiftState.LOWERCASE,
    suggestions = listOf(
      SuggestionItem("você", isCorrection = true),
      SuggestionItem("vamos", isCorrection = false),
      SuggestionItem("amanhã", isCorrection = false),
    ),
    enterAction = EnterActionType.SEND,
  )

  val noOpCallbacks = object : KeyboardCallbacks {
    override fun onCharacterTap(char: String) {}
    override fun onBackspace() {}
    override fun onBackspaceWordSwipe() {}
    override fun onSpaceTap() {}
    override fun onSpaceLongPress() {}
    override fun onCursorStep(deltaSteps: Int) {}
    override fun onCursorDragChanged(dragging: Boolean) {}
    override fun onEnterTap() {}
    override fun onShiftTap() {}
    override fun onShiftDoubleTap() {}
    override fun onModeChange(mode: KeyboardMode) {}
    override fun onEmojiTap(emoji: String) {}
    override fun onSuggestionTap(item: SuggestionItem) {}
    override fun onApplyGrammar() {}
    override fun onDismissGrammar() {}
    override fun onAiFixTap() {}
    override fun onApplyAiCorrection() {}
    override fun onDismissAiCorrection() {}
    override fun onToneTap() {}
    override fun onSelectToneStyle(style: AiToneStyle) {}
    override fun onApplyToneRewrite() {}
    override fun onDismissToneRewrite() {}
    override fun onTranslateTap() {}
    override fun onSelectTranslationTarget(language: AppLanguage) {}
    override fun onApplyTranslation() {}
    override fun onDismissTranslation() {}
    override fun onClipboardTap() {}
    override fun onClipboardItemTap(entry: ClipboardEntry) {}
    override fun onClipboardPinToggle(id: String) {}
    override fun onClipboardDelete(id: String) {}
    override fun onClipboardClearUnpinned() {}
    override fun onOneHandedToggleTap() {}
    override fun onOneHandedFlipTap() {}
    override fun onOneHandedCloseTap() {}
    override fun onUndoAutoCorrect() {}
    override fun onMicTap() {}
    override fun onStopVoiceTap() {}
    override fun onCancelVoiceTap() {}
    override fun onGrantMicPermissionTap() {}
    override fun onDismissVoiceError() {}
    override fun onOpenSettingsTap() {}
    override fun onSwitchKeyboardTap() {}
  }

  val hasCustomMedia = settings.backgroundType != KeyboardBackgroundType.NONE &&
    !settings.backgroundMediaPath.isNullOrBlank()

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
      Text(
        text = strings.themePreviewTitle,
        style = MaterialTheme.typography.titleLarge,
      )

      Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
            RoundedCornerShape(20.dp),
          ),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        ) {
          SmartKeyboardView(
            uiState = previewState,
            settings = settings,
            callbacks = noOpCallbacks,
            applyNavBarPadding = false,
          )
        }
      }

      // Custom Photo / Video Background Card
      Text(
        text = strings.customBackgroundTitle,
        style = MaterialTheme.typography.titleLarge,
      )

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = if (hasCustomMedia) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = when (settings.backgroundType) {
                      KeyboardBackgroundType.IMAGE -> Icons.Filled.Image
                      KeyboardBackgroundType.VIDEO -> Icons.Filled.Videocam
                      KeyboardBackgroundType.NONE -> Icons.Filled.Palette
                    },
                    contentDescription = null,
                    tint = if (hasCustomMedia) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Text(
                text = when (settings.backgroundType) {
                  KeyboardBackgroundType.IMAGE -> strings.backgroundActivePhoto
                  KeyboardBackgroundType.VIDEO -> strings.backgroundActiveVideo
                  KeyboardBackgroundType.NONE -> strings.backgroundNone
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (hasCustomMedia) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (hasCustomMedia) {
              TextButton(
                onClick = onClearBackgroundMedia,
                colors = ButtonDefaults.textButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier.testTag("remove_bg_media_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(strings.removeBackgroundBtn)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("pick_bg_photo_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = strings.pickPhotoBtn,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            FilledTonalButton(
              onClick = {
                videoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("pick_bg_video_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = strings.pickVideoBtn,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (hasCustomMedia) {
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.backgroundDimLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${(settings.backgroundDimAlpha * 100).toInt()}%",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Slider(
                value = settings.backgroundDimAlpha,
                onValueChange = onBackgroundDimChange,
                valueRange = 0.15f..0.85f,
                modifier = Modifier.testTag("bg_dim_slider"),
              )
            }
          }
        }
      }

      // Themes Catalog (6 Pro Themes in clean 2-column grid)
      Text(
        text = strings.themesCatalogTitle,
        style = MaterialTheme.typography.titleLarge,
      )

      val themeRows = KeyboardThemeId.entries.chunked(2)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        themeRows.forEach { rowThemes ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            rowThemes.forEach { themeId ->
              ThemeOptionCard(
                themeId = themeId,
                selected = settings.themeId == themeId,
                activeBadgeLabel = strings.activeBadge,
                onClick = { onSelectTheme(themeId) },
                modifier = Modifier.weight(1f),
              )
            }
            if (rowThemes.size == 1) {
              Spacer(Modifier.weight(1f))
            }
          }
        }
      }

      // Layout & Sound Controls
      Text(
        text = strings.layoutAndSoundTitle,
        style = MaterialTheme.typography.titleLarge,
      )

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = strings.keyHeightLabel,
            style = MaterialTheme.typography.titleMedium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            KeyboardHeightMode.entries.forEach { mode ->
              val modeLabel = when (mode) {
                KeyboardHeightMode.COMPACT -> strings.heightCompact
                KeyboardHeightMode.STANDARD -> strings.heightStandard
                KeyboardHeightMode.TALL -> strings.heightTall
              }
              FilterChip(
                selected = settings.heightMode == mode,
                onClick = { onSelectHeightMode(mode) },
                label = { Text(modeLabel) },
                modifier = Modifier.testTag("height_chip_${mode.storageKey}"),
              )
            }
          }

          HorizontalDivider()

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.oneHandedTitle,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = strings.oneHandedSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OneHandedMode.entries.forEach { mode ->
                val modeLabel = when (mode) {
                  OneHandedMode.OFF -> strings.oneHandedOff
                  OneHandedMode.LEFT -> strings.oneHandedLeft
                  OneHandedMode.RIGHT -> strings.oneHandedRight
                }
                FilterChip(
                  selected = settings.oneHandedMode == mode,
                  onClick = { onSelectOneHandedMode(mode) },
                  label = { Text(modeLabel) },
                  modifier = Modifier.testTag("one_handed_chip_${mode.storageKey}"),
                )
              }
            }
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(strings.soundTitle, style = MaterialTheme.typography.titleMedium)
              Text(
                strings.soundSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.soundFeedback,
              onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_SOUND, it) },
              modifier = Modifier.testTag("switch_theme_sound"),
            )
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(strings.numberRowTitle, style = MaterialTheme.typography.titleMedium)
              Text(
                strings.numberRowSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.showNumberRow,
              onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_SHOW_NUMBER_ROW, it) },
              modifier = Modifier.testTag("switch_number_row"),
            )
          }

          HorizontalDivider()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(strings.keyBordersTitle, style = MaterialTheme.typography.titleMedium)
              Text(
                strings.keyBordersSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.showKeyBorders,
              onCheckedChange = { onToggleSetting(KeyboardPreferencesRepository.KEY_KEY_BORDERS, it) },
              modifier = Modifier.testTag("switch_key_borders"),
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ThemeOptionCard(
  themeId: KeyboardThemeId,
  selected: Boolean,
  activeBadgeLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = KeyboardThemes.paletteFor(themeId)
  val cardShape = RoundedCornerShape(16.dp)
  val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

  Card(
    shape = cardShape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = modifier
      .clip(cardShape)
      .border(if (selected) 2.dp else 1.dp, borderColor, cardShape)
      .clickable(onClick = onClick)
      .testTag("theme_option_${themeId.storageKey}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Mini keycap color swatch preview
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(palette.boardGradient)
          .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(3) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(18.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(palette.keyBackground)
              .border(0.8.dp, palette.keyBorder, RoundedCornerShape(4.dp)),
          )
        }
        Box(
          modifier = Modifier
            .width(24.dp)
            .height(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(palette.accentColor),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = themeId.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = themeId.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (selected) {
          Spacer(Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .size(22.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = activeBadgeLabel,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }
  }
}
