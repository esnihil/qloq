package io.github.esnihil.qloq.qloq.voice

import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.Uuid

/**
 * Thread-safe tracker for pending voice-dictated user turns per conversation.
 *
 * When a user submits a message created via voice dictation, [markVoiceTurn] records
 * that conversation ID so `TTSAutoPlay` can auto-read the assistant's reply once
 * generation finishes—without affecting subsequent typed turns.
 */
class VoiceAutoReadTracker {
    private val pendingConversations = ConcurrentHashMap.newKeySet<Uuid>()

    fun markVoiceTurn(conversationId: Uuid) {
        pendingConversations.add(conversationId)
    }

    fun clearTurn(conversationId: Uuid) {
        pendingConversations.remove(conversationId)
    }

    /**
     * Atomically checks and clears whether [conversationId] has a pending voice turn.
     */
    fun consumeVoiceTurn(conversationId: Uuid): Boolean = pendingConversations.remove(conversationId)
}
