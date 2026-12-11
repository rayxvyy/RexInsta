package com.rexinsta.android.core.dm

import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs

/**
 * Wave C: DM Inbox Filter Chips (Unread, Waiting on You, Groups, Muted)
 * and Hidden Chats store (keeps chosen thread IDs out of inbox, search & badges).
 */
object InboxFilterManager {
    enum class ChatFilter { ALL, UNREAD, WAITING_ON_YOU, GROUPS, MUTED }

    data class ThreadSummary(
        val threadId: String,
        val isUnread: Boolean,
        val lastMessageFromOther: Boolean,
        val isGroup: Boolean,
        val isMuted: Boolean
    )

    private const val KEY_HIDDEN_CHATS = "rex_hidden_chat_ids"

    @Volatile
    var activeFilter: ChatFilter = ChatFilter.ALL

    fun getHiddenThreadIds(): Set<String> =
        RexPrefs.getString(KEY_HIDDEN_CHATS, "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun setChatHidden(context: Context, threadId: String, hidden: Boolean) {
        val set = getHiddenThreadIds().toMutableSet()
        if (hidden) set.add(threadId) else set.remove(threadId)
        RexPrefs.modulePrefs(context).edit().putString(KEY_HIDDEN_CHATS, set.joinToString(",")).apply()
    }

    fun shouldShowThread(t: ThreadSummary, includeHidden: Boolean = false): Boolean {
        if (!includeHidden && t.threadId in getHiddenThreadIds()) return false
        return when (activeFilter) {
            ChatFilter.ALL -> true
            ChatFilter.UNREAD -> t.isUnread
            ChatFilter.WAITING_ON_YOU -> t.lastMessageFromOther
            ChatFilter.GROUPS -> t.isGroup
            ChatFilter.MUTED -> t.isMuted
        }
    }
}
