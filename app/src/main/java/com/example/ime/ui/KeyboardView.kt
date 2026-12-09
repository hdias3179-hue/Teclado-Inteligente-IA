package com.example.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiToneStyle
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.KeyboardBackgroundType
import com.example.data.KeyboardSettings
import com.example.data.OneHandedMode
import com.example.ime.EnterActionType
import com.example.ime.KeyboardLayouts
import com.example.ime.KeyboardMode
import com.example.ime.KeyboardUiState
import com.example.ime.ShiftState
import com.example.ime.nlp.SuggestionItem
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.KeyboardThemes

interface KeyboardCallbacks {
  fun onCharacterTap(char: String)
  fun onBackspace()
  fun onBackspaceWordSwipe()
  fun onSpaceTap()
  fun onSpaceLongPress()
  fun onCursorStep(deltaSteps: Int)
  fun onCursorDragChanged(dragging: Boolean)
  fun onEnterTap()
  fun onShiftTap()
  fun onShiftDoubleTap()
  fun onModeChange(mode: KeyboardMode)
  fun onEmojiTap(emoji: String)
  fun onSuggestionTap(item: SuggestionItem)
  fun onApplyGrammar()
  fun onDismissGrammar()
  fun onAiFixTap()
  fun onApplyAiCorrection()
  fun onDismissAiCorrection()
  fun onToneTap()
  fun onSelectToneStyle(style: AiToneStyle)
  fun onApplyToneRewrite()
  fun onDismissToneRewrite()
  fun onTranslateTap()
  fun onSelectTranslationTarget(language: AppLanguage)
  fun onApplyTranslation()
  fun onDismissTranslation()
  fun onClipboardTap()
  fun onClipboardItemTap(entry: ClipboardEntry)
  fun onClipboardPinToggle(id: String)
  fun onClipboardDelete(id: String)
  fun onClipboardClearUnpinned()
  fun onOneHandedToggleTap()
  fun onOneHandedFlipTap()
  fun onOneHandedCloseTap()
  fun onUndoAutoCorrect()
  fun onMicTap()
  fun onStopVoiceTap()
  fun onCancelVoiceTap()
  fun onGrantMicPermissionTap()
  fun onDismissVoiceError()
  fun onOpenSettingsTap()
  fun onSwitchKeyboardTap()
}

@Composable
fun SmartKeyboardView(
  uiState: KeyboardUiState,
  settings: KeyboardSettings,
  callbacks: KeyboardCallbacks,
  applyNavBarPadding: Boolean = true,
) {
  val hasCustomMedia = settings.backgroundType != KeyboardBackgroundType.NONE &&
    !settings.backgroundMediaPath.isNullOrBlank()
  val palette = remember(settings.themeId, hasCustomMedia) {
    KeyboardThemes.paletteForSurface(settings.themeId, hasCustomMedia)
  }
  val strings = remember(settings.appLanguage) { stringsFor(settings.appLanguage) }
  val keyHeight = settings.heightMode.keyHeightDp.dp
  val isUppercase = uiState.shiftState != ShiftState.LOWERCASE
  var activeAccentOptions by remember { mutableStateOf<List<String>?>(null) }

  val numRows = if (settings.showNumberRow && uiState.mode == KeyboardMode.LETTERS) 5 else 4
  val gridTotalHeight = keyHeight * numRows + 16.dp

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (hasCustomMedia) Modifier.background(Color.Black)
        else Modifier.background(palette.boardGradient)
      )
      .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
      .testTag("smart_keyboard_root"),
  ) {
    if (hasCustomMedia) {
      KeyboardBackgroundLayer(
        backgroundType = settings.backgroundType,
        mediaPath = settings.backgroundMediaPath,
        dimAlpha = settings.backgroundDimAlpha,
        modifier = Modifier.matchParentSize(),
      )
    }

    val boardContent: @Composable (Modifier) -> Unit = { contentModifier ->
      Column(modifier = contentModifier) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.toolbarDivider)
        )
        IntelligenceToolbar(
          uiState = uiState,
          palette = palette,
          voiceEnabled = settings.voiceTypingEnabled,
          aiGrammarEnabled = settings.aiGrammarEnabled,
          aiToneRewriteEnabled = settings.aiToneRewriteEnabled,
          translationEnabled = settings.translationEnabled,
          clipboardEnabled = settings.clipboardEnabled,
          oneHandedMode = settings.oneHandedMode,
          translationTargetLanguage = settings.translationTargetLanguage,
          appLanguage = settings.appLanguage,
          wordSuggestionsEnabled = settings.wordSuggestions,
          onSuggestionTap = callbacks::onSuggestionTap,
          onApplyGrammar = callbacks::onApplyGrammar,
          onDismissGrammar = callbacks::onDismissGrammar,
          onAiFixTap = callbacks::onAiFixTap,
          onApplyAiCorrection = callbacks::onApplyAiCorrection,
          onDismissAiCorrection = callbacks::onDismissAiCorrection,
          onToneTap = callbacks::onToneTap,
          onSelectToneStyle = callbacks::onSelectToneStyle,
          onApplyToneRewrite = callbacks::onApplyToneRewrite,
          onDismissToneRewrite = callbacks::onDismissToneRewrite,
          onTranslateTap = callbacks::onTranslateTap,
          onSelectTranslationTarget = callbacks::onSelectTranslationTarget,
          onApplyTranslation = callbacks::onApplyTranslation,
          onDismissTranslation = callbacks::onDismissTranslation,
          onClipboardTap = callbacks::onClipboardTap,
          onToggleOneHandedTap = callbacks::onOneHandedToggleTap,
          onUndoAutoCorrect = callbacks::onUndoAutoCorrect,
          onMicTap = callbacks::onMicTap,
          onStopVoiceTap = callbacks::onStopVoiceTap,
          onCancelVoiceTap = callbacks::onCancelVoiceTap,
          onGrantMicPermissionTap = callbacks::onGrantMicPermissionTap,
          onDismissVoiceError = callbacks::onDismissVoiceError,
          onOpenSettingsTap = callbacks::onOpenSettingsTap,
          onSwitchKeyboardTap = callbacks::onSwitchKeyboardTap,
        )

        when (uiState.mode) {
          KeyboardMode.EMOJI -> {
            EmojiPickerPanel(
              recentEmojis = settings.recentEmojis,
              palette = palette,
              totalHeight = gridTotalHeight,
              onEmojiTap = callbacks::onEmojiTap,
              onBackspace = callbacks::onBackspace,
              onReturnToLetters = { callbacks.onModeChange(KeyboardMode.LETTERS) },
            )
          }

          KeyboardMode.CLIPBOARD -> {
            ClipboardHistoryPanel(
              entries = uiState.clipboardEntries,
              clipboardEnabled = settings.clipboardEnabled,
              palette = palette,
              strings = strings,
              totalHeight = gridTotalHeight,
              onPasteEntry = callbacks::onClipboardItemTap,
              onTogglePin = callbacks::onClipboardPinToggle,
              onDeleteEntry = callbacks::onClipboardDelete,
              onClearUnpinned = callbacks::onClipboardClearUnpinned,
              onBackspace = callbacks::onBackspace,
              onReturnToLetters = { callbacks.onModeChange(KeyboardMode.LETTERS) },
            )
          }

          KeyboardMode.LETTERS -> {
            LettersGrid(
              isUppercase = isUppercase,
              shiftState = uiState.shiftState,
              showNumberRow = settings.showNumberRow,
              enterAction = uiState.enterAction,
              palette = palette,
              keyHeight = keyHeight,
              showBorders = settings.showKeyBorders,
              spaceLabel = strings.imeSpaceLabel,
              cursorControlHint = strings.spaceCursorActiveHint,
              cursorControlEnabled = settings.spaceCursorControlEnabled,
              onShowAccents = { activeAccentOptions = it },
              callbacks = callbacks,
            )
          }

          KeyboardMode.SYMBOLS_PRIMARY, KeyboardMode.SYMBOLS_SECONDARY -> {
            SymbolsGrid(
              isSecondary = uiState.mode == KeyboardMode.SYMBOLS_SECONDARY,
              enterAction = uiState.enterAction,
              palette = palette,
              keyHeight = keyHeight,
              showBorders = settings.showKeyBorders,
              spaceLabel = strings.imeSpaceLabel,
              cursorControlHint = strings.spaceCursorActiveHint,
              cursorControlEnabled = settings.spaceCursorControlEnabled,
              onShowAccents = { activeAccentOptions = it },
              callbacks = callbacks,
            )
          }
        }
      }
    }

    when (settings.oneHandedMode) {
      OneHandedMode.OFF -> {
        boardContent(Modifier.fillMaxWidth())
      }
      OneHandedMode.LEFT -> {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        ) {
          boardContent(Modifier.weight(0.84f))
          OneHandedSideDock(
            mode = OneHandedMode.LEFT,
            palette = palette,
            onFlipSide = callbacks::onOneHandedFlipTap,
            onExpandFull = callbacks::onOneHandedCloseTap,
            modifier = Modifier
              .weight(0.16f)
              .fillMaxHeight(),
          )
        }
      }
      OneHandedMode.RIGHT -> {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        ) {
          OneHandedSideDock(
            mode = OneHandedMode.RIGHT,
            palette = palette,
            onFlipSide = callbacks::onOneHandedFlipTap,
            onExpandFull = callbacks::onOneHandedCloseTap,
            modifier = Modifier
              .weight(0.16f)
              .fillMaxHeight(),
          )
          boardContent(Modifier.weight(0.84f))
        }
      }
    }

    val accents = activeAccentOptions
    if (accents != null) {
      AccentPopupOverlay(
        options = accents,
        uppercase = isUppercase,
        palette = palette,
        onSelect = { selected ->
          activeAccentOptions = null
          callbacks.onCharacterTap(selected)
        },
        onDismiss = { activeAccentOptions = null },
        modifier = Modifier.matchParentSize(),
      )
    }
  }
}

@Composable
private fun OneHandedSideDock(
  mode: OneHandedMode,
  palette: KeyboardThemePalette,
  onFlipSide: () -> Unit,
  onExpandFull: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .background(palette.toolbarBackground.copy(alpha = 0.85f))
      .padding(vertical = 12.dp, horizontal = 4.dp)
      .testTag("one_handed_side_dock"),
    verticalArrangement = Arrangement.SpaceEvenly,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(palette.specialKeyBackground)
        .border(0.75.dp, palette.keyBorder, CircleShape)
        .clickable(onClick = onExpandFull)
        .testTag("one_handed_expand_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.OpenInFull,
        contentDescription = "Expandir teclado",
        tint = palette.keyText,
        modifier = Modifier.size(20.dp),
      )
    }

    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(palette.suggestionHighlightBg)
        .border(0.75.dp, palette.accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        .clickable(onClick = onFlipSide)
        .testTag("one_handed_flip_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (mode == OneHandedMode.LEFT) {
          Icons.AutoMirrored.Filled.ArrowForward
        } else {
          Icons.AutoMirrored.Filled.ArrowBack
        },
        contentDescription = "Alternar lado do modo de uma mão",
        tint = palette.accentColor,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun LettersGrid(
  isUppercase: Boolean,
  shiftState: ShiftState,
  showNumberRow: Boolean,
  enterAction: EnterActionType,
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  spaceLabel: String,
  cursorControlHint: String,
  cursorControlEnabled: Boolean,
  onShowAccents: (List<String>) -> Unit,
  callbacks: KeyboardCallbacks,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 6.dp)
  ) {
    if (showNumberRow) {
      Row(modifier = Modifier.fillMaxWidth()) {
        KeyboardLayouts.numberRow.forEach { digit ->
          LetterKey(
            label = digit,
            hint = null,
            hasAccents = false,
            palette = palette,
            keyHeight = (keyHeight.value - 4f).dp,
            showBorders = showBorders,
            onTap = { callbacks.onCharacterTap(digit) },
          )
        }
      }
    }

    // Row 1: Q W E R T Y U I O P
    Row(modifier = Modifier.fillMaxWidth()) {
      KeyboardLayouts.ptBrRow1.forEach { base ->
        val label = if (isUppercase) base.uppercase() else base
        val accents = KeyboardLayouts.accentsMap[base]
        val digitHint = if (!showNumberRow) KeyboardLayouts.row1DigitHints[base] else null
        LetterKey(
          label = label,
          hint = digitHint,
          hasAccents = accents != null,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(label) },
          onLongPress = if (accents != null) {
            { onShowAccents(accents) }
          } else if (digitHint != null) {
            { callbacks.onCharacterTap(digitHint) }
          } else null,
        )
      }
    }

    // Row 2: A S D F G H J K L Ç
    Row(modifier = Modifier.fillMaxWidth()) {
      KeyboardLayouts.ptBrRow2.forEach { base ->
        val label = if (isUppercase) base.uppercase() else base
        val accents = KeyboardLayouts.accentsMap[base]
        LetterKey(
          label = label,
          hint = null,
          hasAccents = accents != null,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(label) },
          onLongPress = accents?.let { { onShowAccents(it) } },
        )
      }
    }

    // Row 3: Shift + Z X C V B N M + Backspace
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      var lastShiftTap by remember { mutableStateOf(0L) }
      ActionKey(
        palette = palette,
        keyHeight = keyHeight,
        showBorders = showBorders,
        weight = 1.45f,
        isHighlighted = shiftState != ShiftState.LOWERCASE,
        testTag = "key_shift",
        onClick = {
          val now = System.currentTimeMillis()
          if (now - lastShiftTap < 350L && shiftState == ShiftState.SHIFT_ONCE) {
            callbacks.onShiftDoubleTap()
          } else {
            callbacks.onShiftTap()
          }
          lastShiftTap = now
        },
        onLongClick = callbacks::onShiftDoubleTap,
      ) {
        Icon(
          imageVector = if (shiftState == ShiftState.CAPS_LOCK) Icons.Filled.KeyboardCapslock else Icons.Filled.North,
          contentDescription = "Maiúsculas",
          tint = if (shiftState != ShiftState.LOWERCASE) palette.accentColor else palette.keyText,
          modifier = Modifier.size(20.dp),
        )
      }

      KeyboardLayouts.ptBrRow3.forEach { base ->
        val label = if (isUppercase) base.uppercase() else base
        val accents = KeyboardLayouts.accentsMap[base]
        LetterKey(
          label = label,
          hint = null,
          hasAccents = accents != null,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(label) },
          onLongPress = accents?.let { { onShowAccents(it) } },
        )
      }

      RepeatableBackspaceKey(
        palette = palette,
        keyHeight = keyHeight,
        showBorders = showBorders,
        weight = 1.45f,
        onBackspace = callbacks::onBackspace,
        onSwipeDeleteWord = callbacks::onBackspaceWordSwipe,
      )
    }

    // Row 4: ?123 | Emoji | , | Space | . | Enter
    BottomControlRow(
      modeButtonText = "?123",
      onModeButtonTap = { callbacks.onModeChange(KeyboardMode.SYMBOLS_PRIMARY) },
      enterAction = enterAction,
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      spaceLabel = spaceLabel,
      cursorControlHint = cursorControlHint,
      cursorControlEnabled = cursorControlEnabled,
      onShowAccents = onShowAccents,
      callbacks = callbacks,
    )
  }
}

@Composable
private fun SymbolsGrid(
  isSecondary: Boolean,
  enterAction: EnterActionType,
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  spaceLabel: String,
  cursorControlHint: String,
  cursorControlEnabled: Boolean,
  onShowAccents: (List<String>) -> Unit,
  callbacks: KeyboardCallbacks,
) {
  val row1 = if (isSecondary) KeyboardLayouts.symbolsSecondaryRow1 else KeyboardLayouts.symbolsPrimaryRow1
  val row2 = if (isSecondary) KeyboardLayouts.symbolsSecondaryRow2 else KeyboardLayouts.symbolsPrimaryRow2
  val row3 = if (isSecondary) KeyboardLayouts.symbolsSecondaryRow3 else KeyboardLayouts.symbolsPrimaryRow3

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 6.dp)
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      row1.forEach { symbol ->
        LetterKey(
          label = symbol,
          hint = null,
          hasAccents = false,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(symbol) },
        )
      }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
      row2.forEach { symbol ->
        LetterKey(
          label = symbol,
          hint = null,
          hasAccents = false,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(symbol) },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ActionKey(
        palette = palette,
        keyHeight = keyHeight,
        showBorders = showBorders,
        weight = 1.45f,
        testTag = "key_symbols_page",
        onClick = {
          callbacks.onModeChange(
            if (isSecondary) KeyboardMode.SYMBOLS_PRIMARY else KeyboardMode.SYMBOLS_SECONDARY
          )
        },
      ) {
        Text(
          text = if (isSecondary) "?123" else "=\\<",
          color = palette.keyText,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }

      row3.forEach { symbol ->
        LetterKey(
          label = symbol,
          hint = null,
          hasAccents = false,
          palette = palette,
          keyHeight = keyHeight,
          showBorders = showBorders,
          onTap = { callbacks.onCharacterTap(symbol) },
        )
      }

      RepeatableBackspaceKey(
        palette = palette,
        keyHeight = keyHeight,
        showBorders = showBorders,
        weight = 1.45f,
        onBackspace = callbacks::onBackspace,
        onSwipeDeleteWord = callbacks::onBackspaceWordSwipe,
      )
    }

    BottomControlRow(
      modeButtonText = "ABC",
      onModeButtonTap = { callbacks.onModeChange(KeyboardMode.LETTERS) },
      enterAction = enterAction,
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      spaceLabel = spaceLabel,
      cursorControlHint = cursorControlHint,
      cursorControlEnabled = cursorControlEnabled,
      onShowAccents = onShowAccents,
      callbacks = callbacks,
    )
  }
}

@Composable
private fun BottomControlRow(
  modeButtonText: String,
  onModeButtonTap: () -> Unit,
  enterAction: EnterActionType,
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  spaceLabel: String,
  cursorControlHint: String,
  cursorControlEnabled: Boolean,
  onShowAccents: (List<String>) -> Unit,
  callbacks: KeyboardCallbacks,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ActionKey(
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 1.45f,
      testTag = "key_mode_switch",
      onClick = onModeButtonTap,
    ) {
      Text(
        text = modeButtonText,
        color = palette.keyText,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = BodyFontFamily,
      )
    }

    ActionKey(
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 1.0f,
      testTag = "key_emoji",
      onClick = { callbacks.onModeChange(KeyboardMode.EMOJI) },
    ) {
      Icon(
        imageVector = Icons.Outlined.EmojiEmotions,
        contentDescription = "Emojis",
        tint = palette.keyText,
        modifier = Modifier.size(20.dp),
      )
    }

    LetterKey(
      label = ",",
      hint = null,
      hasAccents = false,
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 0.9f,
      onTap = { callbacks.onCharacterTap(",") },
    )

    // Spacebar with horizontal swipe cursor control
    SpacebarKey(
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 4.2f,
      spaceLabel = spaceLabel,
      cursorControlHint = cursorControlHint,
      cursorControlEnabled = cursorControlEnabled,
      onTap = callbacks::onSpaceTap,
      onLongClick = callbacks::onSpaceLongPress,
      onCursorStep = callbacks::onCursorStep,
      onCursorDragChanged = callbacks::onCursorDragChanged,
    )

    LetterKey(
      label = ".",
      hint = null,
      hasAccents = true,
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 0.9f,
      onTap = { callbacks.onCharacterTap(".") },
      onLongPress = { onShowAccents(KeyboardLayouts.accentsMap["."].orEmpty()) },
    )

    ActionKey(
      palette = palette,
      keyHeight = keyHeight,
      showBorders = showBorders,
      weight = 1.55f,
      useAccentFill = true,
      testTag = "key_enter",
      onClick = callbacks::onEnterTap,
    ) {
      val icon = when (enterAction) {
        EnterActionType.SEND -> Icons.AutoMirrored.Filled.Send
        EnterActionType.SEARCH -> Icons.Filled.Search
        EnterActionType.NEXT, EnterActionType.GO -> Icons.AutoMirrored.Filled.ArrowForward
        EnterActionType.DONE -> Icons.Filled.Done
        EnterActionType.RETURN -> Icons.AutoMirrored.Filled.KeyboardReturn
      }
      Icon(
        imageVector = icon,
        contentDescription = "Confirmar",
        tint = palette.onAccentColor,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
