package io.github.esnihil.qloq.ui.pages.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.esnihil.qloq.ai.core.MessageRole
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.model.Conversation
import io.github.esnihil.qloq.ui.context.LocalTTSState
import io.github.esnihil.qloq.utils.extractQuotedContentAsText
import io.github.esnihil.qloq.utils.removeBracketedContent

@Composable
fun TTSAutoPlay(vm: ChatVM, setting: Settings, conversation: Conversation) {
    // Auto-play TTS after generation completes
    val tts = LocalTTSState.current
    val currentConversation by rememberUpdatedState(conversation)
    val updatedSetting by rememberUpdatedState(setting)
    LaunchedEffect(Unit) {
        vm.generationDoneFlow.collect { conversationId ->
            if (conversationId != currentConversation.id) return@collect
            val wasVoiceTurn = vm.consumeVoiceTurn(conversationId)
            val displaySetting = updatedSetting.displaySetting
            if (!vm.voiceSession.state.value.isActive &&
                (displaySetting.autoPlayTTSAfterGeneration || (displaySetting.autoReadVoiceReplies && wasVoiceTurn))
            ) {
                val lastMessage = currentConversation.currentMessages.lastOrNull()
                if (lastMessage != null && lastMessage.role == MessageRole.ASSISTANT) {
                    val text = lastMessage.toText()
                    var textToSpeak = text
                    if (displaySetting.ttsOnlyReadQuoted) {
                        textToSpeak = textToSpeak.extractQuotedContentAsText() ?: textToSpeak
                    }
                    if (displaySetting.ttsOnlyReadOutsideBrackets) {
                        textToSpeak = textToSpeak.removeBracketedContent() ?: textToSpeak
                    }
                    if (textToSpeak.isNotBlank()) {
                        tts.speak(textToSpeak, messageId = lastMessage.id)
                    }
                }
            }
        }
    }
}
