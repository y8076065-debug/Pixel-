package com.example.data.repository

import com.example.data.local.BreakRecordDao
import com.example.data.local.DailyJournalDao
import com.example.data.local.HabitCheckInDao
import com.example.data.local.HabitDao
import com.example.data.local.JournalEntryDao
import com.example.data.local.ManualMemoryDao
import com.example.data.local.MoodEnergyDao
import com.example.data.local.QuoteDao
import com.example.data.local.TaskDao
import com.example.data.local.TimelineEntryDao
import com.example.data.local.TimerSessionDao
import com.example.data.local.entity.DailyJournalEntity
import com.example.data.local.entity.HabitCheckInEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.JournalEntryEntity
import com.example.data.local.entity.ManualMemoryEntity
import com.example.data.local.entity.MoodEnergyEntryEntity
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TimelineEntryEntity
import com.example.data.local.entity.TimerSessionEntity
import com.example.domain.analytics.WrappedCalculator
import com.example.domain.analytics.WrappedPeriodSummary
import com.example.domain.model.HabitCheckInStatus
import com.example.domain.model.MemoryType
import com.example.domain.model.MoodType
import com.example.domain.model.SessionStatus
import com.example.domain.model.TimelineStatus
import java.security.MessageDigest
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class UnifiedMemoryItem(
  val uniqueId: String,
  val dateEpochDay: Long,
  val title: String,
  val subtitle: String,
  val memoryType: MemoryType,
  val photoUri: String? = null,
  val isPrivate: Boolean = false,
  val colorHex: String = "#BDA8E8",
)

@Singleton
class MemoriesRepository
@Inject
constructor(
  private val journalEntryDao: JournalEntryDao,
  private val legacyJournalDao: DailyJournalDao,
  private val manualMemoryDao: ManualMemoryDao,
  private val taskDao: TaskDao,
  private val habitDao: HabitDao,
  private val habitCheckInDao: HabitCheckInDao,
  private val timerSessionDao: TimerSessionDao,
  private val timelineEntryDao: TimelineEntryDao,
  private val breakRecordDao: BreakRecordDao,
  private val moodEnergyDao: MoodEnergyDao,
  private val quoteDao: QuoteDao,
) {

  val reflectionPrompts: List<String> =
    listOf(
      "What made today feel gentle or meaningful?",
      "One small thing I learned about my energy today:",
      "What deserves appreciation before I rest?",
      "One quiet intention I want to carry into tomorrow:",
      "What drained me today, and what restored me?",
    )

  fun observeJournalEntriesForDate(epochDay: Long): Flow<List<JournalEntryEntity>> =
    journalEntryDao.observeForDate(epochDay)

  fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>> = journalEntryDao.observeAll()

  suspend fun saveJournalEntry(entry: JournalEntryEntity): Long {
    val now = System.currentTimeMillis()
    val cleaned =
      entry.copy(
        title = entry.title.trim(),
        bodyText = entry.bodyText.trim(),
        accomplishedText = entry.accomplishedText.trim(),
        learnedText = entry.learnedText.trim(),
        feelingText = entry.feelingText.trim(),
        tomorrowNotesText = entry.tomorrowNotesText.trim(),
        updatedAtMillis = now,
      )
    val id = journalEntryDao.insert(cleaned)
    // Keep legacy single-entry daily journal mirrored for calendar badges compatibility
    legacyJournalDao.upsert(
      DailyJournalEntity(
        dateEpochDay = cleaned.dateEpochDay,
        accomplishedText = cleaned.accomplishedText.ifBlank { cleaned.bodyText },
        learnedText = cleaned.learnedText,
        feelingText = cleaned.feelingText,
        tomorrowNotesText = cleaned.tomorrowNotesText,
        mood = cleaned.mood,
        updatedAtMillis = now,
      )
    )
    return id
  }

  suspend fun deleteJournalEntry(id: Long) {
    journalEntryDao.deleteById(id)
  }

  fun hashPin(pin: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest("little_days_pin_${pin.trim()}".toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(pin: String, storedHash: String?): Boolean {
    if (storedHash.isNullOrBlank()) return true
    return hashPin(pin) == storedHash
  }

  // Manual Memories + Unified Memory Lane (F11)
  fun observeManualMemories(): Flow<List<ManualMemoryEntity>> = manualMemoryDao.observeAll()

  suspend fun addManualMemory(
    dateEpochDay: Long,
    title: String,
    caption: String,
    photoUri: String?,
    isPrivate: Boolean,
    tagsCsv: String,
    colorHex: String,
  ): Long {
    return manualMemoryDao.insert(
      ManualMemoryEntity(
        dateEpochDay = dateEpochDay,
        title = title.trim(),
        caption = caption.trim(),
        memoryType = MemoryType.MANUAL,
        photoUri = photoUri,
        isPrivate = isPrivate,
        tagsCsv = tagsCsv.trim(),
        colorHex = colorHex,
      )
    )
  }

  suspend fun deleteManualMemory(id: Long) {
    manualMemoryDao.deleteById(id)
  }

  fun observeUnifiedMemories(includePrivate: Boolean): Flow<List<UnifiedMemoryItem>> {
    return combine(
      journalEntryDao.observeAll(),
      manualMemoryDao.observeAll(),
      timerSessionDao.observeAllCompleted(),
      timelineEntryDao.observeAll(),
      habitDao.observeAll(),
      habitCheckInDao.observeAll(),
    ) { arr ->
      @Suppress("UNCHECKED_CAST")
      val journals = arr[0] as List<JournalEntryEntity>
      @Suppress("UNCHECKED_CAST")
      val manuals = arr[1] as List<ManualMemoryEntity>
      @Suppress("UNCHECKED_CAST")
      val sessions = arr[2] as List<TimerSessionEntity>
      @Suppress("UNCHECKED_CAST")
      val timelines = arr[3] as List<TimelineEntryEntity>
      @Suppress("UNCHECKED_CAST")
      val habits = arr[4] as List<HabitEntity>
      @Suppress("UNCHECKED_CAST")
      val checkIns = arr[5] as List<HabitCheckInEntity>

      val list = mutableListOf<UnifiedMemoryItem>()

      journals
        .filter { includePrivate || !it.isPrivate }
        .forEach { j ->
          list.add(
            UnifiedMemoryItem(
              uniqueId = "j_${j.id}",
              dateEpochDay = j.dateEpochDay,
              title = j.title.ifBlank { j.mood?.let { "${it.emoji} ${it.label} Journal" } ?: "Journal Reflection" },
              subtitle = listOf(j.bodyText, j.accomplishedText, j.learnedText).firstOrNull { it.isNotBlank() }.orEmpty(),
              memoryType = MemoryType.JOURNAL,
              photoUri = j.photoUri,
              isPrivate = j.isPrivate,
              colorHex = "#F0BFD2",
            )
          )
        }

      manuals
        .filter { includePrivate || !it.isPrivate }
        .forEach { m ->
          list.add(
            UnifiedMemoryItem(
              uniqueId = "m_${m.id}",
              dateEpochDay = m.dateEpochDay,
              title = m.title,
              subtitle = m.caption,
              memoryType = MemoryType.MANUAL,
              photoUri = m.photoUri,
              isPrivate = m.isPrivate,
              colorHex = m.colorHex,
            )
          )
        }

      sessions
        .filter { it.status == SessionStatus.COMPLETED && (it.actualActiveSeconds >= 1200L || it.notes.isNotBlank()) }
        .take(60)
        .forEach { s ->
          list.add(
            UnifiedMemoryItem(
              uniqueId = "s_${s.id}",
              dateEpochDay = s.dateEpochDay,
              title = s.activityNameSnapshot,
              subtitle = s.notes.ifBlank { "${s.actualActiveSeconds / 60}m ${s.categoryNameSnapshot}" },
              memoryType = MemoryType.FOCUS,
              colorHex = s.colorHex,
            )
          )
        }

      timelines
        .filter { it.status == TimelineStatus.COMPLETED && it.description.isNotBlank() }
        .take(40)
        .forEach { t ->
          list.add(
            UnifiedMemoryItem(
              uniqueId = "t_${t.id}",
              dateEpochDay = t.dateEpochDay,
              title = t.title,
              subtitle = t.description,
              memoryType = MemoryType.TIMELINE,
              colorHex = t.colorHex,
            )
          )
        }

      val habitTitleById = habits.associateBy { it.id }
      checkIns
        .filter { it.status == HabitCheckInStatus.COMPLETED && it.note.isNotBlank() }
        .take(40)
        .forEach { c ->
          list.add(
            UnifiedMemoryItem(
              uniqueId = "h_${c.id}",
              dateEpochDay = c.dateEpochDay,
              title = habitTitleById[c.habitId]?.title ?: "Habit Check-in",
              subtitle = c.note,
              memoryType = MemoryType.HABIT,
              colorHex = habitTitleById[c.habitId]?.colorHex ?: "#BDA8E8",
            )
          )
        }

      list.sortedByDescending { it.dateEpochDay }
    }
  }

  fun filterOnThisDay(items: List<UnifiedMemoryItem>, today: LocalDate = LocalDate.now()): List<UnifiedMemoryItem> {
    return items.filter { item ->
      val d = LocalDate.ofEpochDay(item.dateEpochDay)
      d.year < today.year && d.month == today.month && d.dayOfMonth == today.dayOfMonth
    }
  }

  // Wrapped (F12)
  suspend fun computeWrapped(year: Int, monthOrNull: Int?): WrappedPeriodSummary {
    val sessions = timerSessionDao.getAllSessions()
    val timelines = timelineEntryDao.getAll()
    val breaks = breakRecordDao.getAll()
    val habits = habitDao.getAll()
    val checkIns = habitCheckInDao.getAll()
    val moods = moodEnergyDao.getAll()
    return if (monthOrNull != null) {
      WrappedCalculator.computeMonthlyWrapped(year, monthOrNull, sessions, timelines, breaks, habits, checkIns, moods)
    } else {
      WrappedCalculator.computeYearlyWrapped(year, sessions, timelines, breaks, habits, checkIns, moods)
    }
  }

  // Inspiration (F14)
  fun observeQuotes(): Flow<List<QuoteEntity>> = quoteDao.observeAll()

  suspend fun ensureQuotesSeeded() {
    if (quoteDao.count() > 0) return
    val starter =
      listOf(
        QuoteEntity(text = "Little days add up into a gentle, meaningful life.", author = "Little Days", category = "Calm"),
        QuoteEntity(text = "Start where your breath is steady, not where perfection demands.", author = "Little Days", category = "Presence"),
        QuoteEntity(text = "Rest is part of the rhythm, never an interruption to it.", author = "Little Days", category = "Rest"),
        QuoteEntity(text = "One honest twenty-minute block beats an hour of rushing.", author = "Little Days", category = "Focus"),
        QuoteEntity(text = "Notice the quiet wins you usually walk past.", author = "Little Days", category = "Gratitude"),
        QuoteEntity(text = "Your pace today does not need permission from yesterday.", author = "Little Days", category = "Kindness"),
        QuoteEntity(text = "Make room for both ambition and stillness.", author = "Little Days", category = "Balance"),
        QuoteEntity(text = "Small consistent steps change seasons softly.", author = "Little Days", category = "Habits"),
        QuoteEntity(text = "When overwhelmed, shrink the next step until it feels kind.", author = "Little Days", category = "Clarity"),
        QuoteEntity(text = "Joy is easier to spot when your schedule leaves margin.", author = "Little Days", category = "Margin"),
        QuoteEntity(text = "You do not have to finish everything to have had a good day.", author = "Little Days", category = "Acceptance"),
        QuoteEntity(text = "Attention is your warmest gift to whatever you touch next.", author = "Little Days", category = "Mindfulness"),
      )
    quoteDao.insertAll(starter)
  }

  suspend fun addCustomQuote(text: String, author: String, category: String): Long {
    return quoteDao.insert(
      QuoteEntity(
        text = text.trim(),
        author = author.trim().ifBlank { "My Note" },
        category = category.trim().ifBlank { "Personal" },
        isFavorite = true,
        isCustom = true,
      )
    )
  }

  suspend fun toggleQuoteFavorite(quote: QuoteEntity) {
    quoteDao.update(quote.copy(isFavorite = !quote.isFavorite))
  }

  suspend fun deleteQuote(quote: QuoteEntity) {
    if (quote.isCustom) quoteDao.deleteById(quote.id)
  }

  fun pickDailyQuote(quotes: List<QuoteEntity>, pinnedId: Long?, today: LocalDate = LocalDate.now()): QuoteEntity? {
    if (quotes.isEmpty()) return null
    if (pinnedId != null) {
      quotes.firstOrNull { it.id == pinnedId }?.let { return it }
    }
    val idx = ((today.toEpochDay() % quotes.size).toInt() + quotes.size) % quotes.size
    return quotes[idx]
  }
}
