package com.jarvis.assistant.core.database

import android.content.Context
import com.jarvis.assistant.core.database.repository.*
import com.jarvis.assistant.core.domain.interfaces.*
import kotlinx.coroutines.flow.Flow

/**
 * Encapsulates Room database internals so :app depends only on :core:domain repository interfaces.
 */
class JarvisDataModule(
    context: Context,
    selectedOfflineModelIdFlow: Flow<String?>
) {
    private val database: JarvisDatabase = JarvisDatabase.build(context)

    val conversationRepository: ConversationRepository =
        RoomConversationRepository(database.conversationDao())

    val memoryRepository: MemoryRepository =
        RoomMemoryRepository(database.memoryDao())

    val noteRepository: NoteRepository =
        RoomNoteRepository(database.noteDao())

    val reminderRepository: ReminderRepository =
        RoomReminderRepository(database.reminderDao())

    val auditRepository: AuditRepository =
        RoomAuditRepository(database.toolAuditDao())

    val modelCatalogRepository =
        RoomModelCatalogRepository(database.localModelDao(), selectedOfflineModelIdFlow)
}
