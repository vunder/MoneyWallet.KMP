package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, SavedStateHandleSaveableApi::class)
@HiltViewModel
class TransactionEditViewModel1 @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _id = savedStateHandle.getStateFlow("id", emptyGuid())
    private val _date = savedStateHandle.getStateFlow("date", LocalDateTime.now())
    private val _dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    private val _timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    private val _tags = savedStateHandle.getStateFlow("tags", emptyList<String>())

    val editMode = _id.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val date = _date
        .map {
            TransactionDate(
                year = null,
                dayMonth = it.toLocalDate(),
                dateText = _dateFormat.format(it),
                timeText = _timeFormat.format(it),
                value = Date.from(it.atZone(ZoneId.systemDefault()).toInstant())
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionDate.Unknown)
    var contactText by savedStateHandle.saveable { mutableStateOf("") }
    val tags = _tags.map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }

    fun setId(value: UUID) = savedStateHandle.set("id", value)

    fun setDate(value: LocalDate) {
        savedStateHandle["date"] = value.atTime(_date.value.toLocalTime())
    }

    fun setTime(value: LocalTime) {
        val date = _date.value
        savedStateHandle["date"] = date.toLocalDate().atTime(value.withSecond(date.second).withNano(date.nano))
    }

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
    }

    init {
        viewModelScope.launch {
            _id.collect { id ->
                val transaction =
                    if (id.isNotEmpty()) database.transactionDao.getFlow(id).first() else null

                savedStateHandle["date"] =
                    transaction?.date
                        ?.toInstant()
                        ?.atZone(ZoneId.systemDefault())
                        ?.toLocalDateTime()
                        ?: LocalDateTime.now()
                contactText = transaction?.contact ?: ""
                savedStateHandle["tags"] = database.tagDao.getTags(id)
            }
        }
    }
}