package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.fragment.app.activityViewModels
import androidx.preference.PreferenceManager
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.core.nextMonth
import com.kizitonwose.calendar.core.previousMonth
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.calendar.domain.IntCollection
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.systemPrimaryColor
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

@AndroidEntryPoint
class CalendarViewFragment : ComposableFragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private lateinit var _dateFormat: SimpleDateFormat
    private val _timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private var _showTime = false

    private val viewModel: CalendarViewModel by activityViewModels()
    private val addScheduledTransactionObserver =
        registerForActivityResult(ScheduleAddActivityContract(), ::transactionCallback)
    private val editScheduledTransactionObserver =
        registerForActivityResult(ScheduleEditActivityContract(), ::transactionCallback)
    private val addTransactionObserver =
        registerForActivityResult(TransactionAddActivityContract(), ::transactionCallback)
    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract(), ::transactionCallback)

    private var textColorPrimaryResId = 0
    private var textColorPrimaryInverseResId = 0
    private var primaryColorResId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        textColorPrimaryResId =
            requireContext().getColorFromAttrs(android.R.attr.textColorPrimary).resourceId
        textColorPrimaryInverseResId =
            requireContext().getColorFromAttrs(android.R.attr.textColorPrimaryInverse).resourceId
        primaryColorResId =
            requireContext().getColorFromAttrs(android.R.attr.colorPrimary).resourceId


        _dateFormat = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
        _showTime = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)

        viewModel.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        viewModel.onEvent(CalendarEvent.SelectDay(LocalDate.now()))
    }

    @Composable
    override fun ComposableContent() {
        val currentMonth = remember { YearMonth.now() }
        val startMonth = remember { currentMonth.minusMonths(100) } // Adjust as needed
        val endMonth = remember { currentMonth.plusMonths(100) } // Adjust as needed

        val calendarState = rememberCalendarState(
            startMonth = startMonth,
            endMonth = endMonth,
            firstVisibleMonth = currentMonth
        )

        var openAlertDialogState by remember { mutableStateOf(false) }
        var currentDate by remember { mutableStateOf(LocalDate.now()) }

        Box {
            Column {
                CalendarToolbar(calendarState = calendarState)
                DaysOfWeekTitle()
                Calendar(
                    calendarState = calendarState,
                    onSelectedDateChange = {
                        currentDate = it
                        viewModel.onEvent(CalendarEvent.SelectDay(it))
                    }
                )
                TransactionsForDay()
            }
            TransactionAddButton {
                if (!database.accountDao.hasItems()) {
                    openAlertDialogState = true
                    return@TransactionAddButton
                }

                val date = Date.from(
                    currentDate.atTime(LocalTime.now()).atZone(ZoneId.systemDefault()).toInstant()
                )
                addTransactionObserver.launch(date)
            }
        }

        if (openAlertDialogState)
            NoAccountsAlertDialog { openAlertDialogState = false }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun CalendarToolbar(calendarState: CalendarState) {
        val monthYearText by remember {
            derivedStateOf {
                calendarState.firstVisibleMonth.yearMonth.let {
                    "${it.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${it.year}"
                }
            }
        }
        val coroutineScope = rememberCoroutineScope()

        TopAppBar(
            title = {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    text = monthYearText
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(LocalContext.current.systemPrimaryColor)),
            navigationIcon = {
                IconButton(onClick = {
                    coroutineScope.launch {
                        calendarState.animateScrollToMonth(calendarState.firstVisibleMonth.yearMonth.previousMonth)
                    }
                }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null)
                }
            },
            actions = {
                IconButton(onClick = {
                    coroutineScope.launch {
                        calendarState.animateScrollToMonth(calendarState.firstVisibleMonth.yearMonth.nextMonth)
                    }
                }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null)
                }
            }
        )
    }

    @Composable
    fun BoxScope.TransactionAddButton(onClick: () -> Unit) {
        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            onClick = onClick
        ) {
            Icon(Icons.Filled.Add, "")
        }
    }

    @Composable
    fun NoAccountsAlertDialog(onDismiss: () -> Unit) {
        AlertDialog(
            icon = { Icon(imageVector = Icons.Default.Info, contentDescription = null) },
            title = { Text(stringResource(id = R.string.transaction_create_title)) },
            text = { Text(stringResource(id = R.string.transaction_cannot_create_without_accounts)) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        )
    }

    @Composable
    fun DaysOfWeekTitle() {
        val daysOfWeek = remember { daysOfWeek() }

        Row(modifier = Modifier.fillMaxWidth()) {
            for (dayOfWeek in daysOfWeek) {
                val weekDayText = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    .replaceFirstChar { it.uppercaseChar() }
                Text(
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    text = weekDayText,
                    fontSize = 12.sp
                )
            }
        }
    }

    @Composable
    fun Calendar(
        calendarState: CalendarState,
        onSelectedDateChange: (LocalDate) -> Unit
    ) {
        LaunchedEffect(calendarState.firstVisibleMonth.yearMonth) {
            Log.d(
                "calendar",
                "LaunchedEffect - calendarState.firstVisibleMonth.yearMonth (${calendarState.firstVisibleMonth.yearMonth})"
            )
            viewModel.onEvent(CalendarEvent.MonthScroll(calendarState.firstVisibleMonth.yearMonth))
        }

        val today = remember { LocalDate.now() }
        var selectedDate by remember { mutableStateOf(today) }

        val textColorActive = colorResource(textColorPrimaryResId)
        val textColorInactive = colorResource(textColorPrimaryInverseResId)
        val selectionColor = colorResource(primaryColorResId).copy(alpha = 0.2f)
        val todayColor = colorResource(textColorPrimaryResId)

        val infos by viewModel.infos.collectAsState(emptyMap())

        HorizontalCalendar(
            state = calendarState,
            dayContent = { day ->
                Day(
                    day,
                    isSelected = selectedDate == day.date,
                    selectedBackgroundColor = selectionColor,
                    isToday = today == day.date,
                    todayColor = todayColor,
                    dayTextColor = if (day.position == DayPosition.MonthDate) textColorActive else textColorInactive,
                    { infos[day.date] ?: IntCollection(emptyList()) }
                ) { clickedDay ->
                    if (selectedDate != clickedDay.date) {
                        selectedDate = clickedDay.date
                        onSelectedDateChange(clickedDay.date)
                    }
                }
            }
        )
    }

    @Composable
    fun Day(
        day: CalendarDay,
        isSelected: Boolean,
        selectedBackgroundColor: Color,
        isToday: Boolean,
        todayColor: Color,
        dayTextColor: Color,
        infoProvider: () -> IntCollection,
        onClick: (CalendarDay) -> Unit
    ) {
        val c0 = colorResource(id = R.color.colorAccentLight)// R.color.colorAccent
        val c1 = colorResource(id = R.color.amountTransfer)
        val c2 = colorResource(id = R.color.amountPositive)
        val c3 = colorResource(id = R.color.amountNegative)
        val c = colorResource(id = R.color.colorPrimary)

        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(color = if (isSelected) selectedBackgroundColor else Color.Transparent)
                .clickable(
                    enabled = day.position == DayPosition.MonthDate,
                    onClick = { onClick(day) }
                )
                .drawBehind {
                    val centers = listOf(10f, 30f, 50f)
                    val offsetX = (this.size.width - 60) / 2
                    val offsetY = this.size.height - 80

                    val dayInfo = infoProvider()
                    val count = min(9, dayInfo.items.size)
                    for (i in 0 until count) {
                        drawPath(
                            path = Path().apply {
                                addOval(
                                    Rect(
                                        center = Offset(
                                            x = centers[i % 3] + offsetX,
                                            y = centers[i / 3] + offsetY
                                        ),
                                        radius = 8f
                                    )
                                )
                            },
                            color = when (dayInfo.items[i]) {
                                0 -> c0
                                1 -> c1
                                2 -> c2
                                3 -> c3
                                else -> c
                            },
                            alpha = if (day.position == DayPosition.MonthDate) 1f else 0.2f
                        )
                    }

                    val radius = this.size.minDimension / 2 - 2
                    if (isToday)
                        drawCircle(
                            color = todayColor,
                            radius = radius,
                            style = Stroke(width = 1.dp.toPx())
                        )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                modifier = Modifier.offset(y = (-16).dp),
                text = day.date.dayOfMonth.toString(),
                color = dayTextColor
            )
        }
    }

    @Composable
    fun TransactionsForDay() {
        val collection by viewModel.listOfTransactionsCollections.collectAsState(
            TransactionsCollection()
        )
        val scheduledTransactions = collection.scheduleItems
        val transactions = collection.items
        val scrollState = rememberLazyListState()

        LaunchedEffect(scheduledTransactions, transactions) {
            scrollState.scrollToItem(0)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 8.dp),
            state = scrollState
        ) {
            items(
                count = scheduledTransactions.size,
                key = { index -> scheduledTransactions[index].transaction.id }
            ) { index ->
                ScheduledTransactionItem(item = scheduledTransactions[index]) {
                    editScheduledTransactionObserver.launch(scheduledTransactions[index].transaction.id)
                }
            }
            items(
                count = transactions.size,
                key = { index -> transactions[index].transaction.id }
            ) { index ->
                TransactionItem(item = transactions[index]) {
                    editTransactionObserver.launch(transactions[index].transaction.id)
                }
            }
        }
    }

    @Composable
    fun ScheduledTransactionItem(item: ScheduleDetails, onClick: () -> Unit) {
        val calendar = java.util.Calendar.getInstance(Locale.getDefault())
        calendar.time = item.transaction.nextPayDate
        calendar.resetTime()
        val highLightCalendar = java.util.Calendar.getInstance(Locale.getDefault())
        highLightCalendar.resetTime()
        val highlightColor = colorResource(
            id = if (calendar < highLightCalendar)
                R.color.amountNegative
            else if (calendar == highLightCalendar) {
                R.color.today
            } else {
                highLightCalendar.add(java.util.Calendar.DATE, 2)
                if (calendar <= highLightCalendar)
                    R.color.amountPositive
                else
                    R.color.transparent
            }
        )

        ConstraintLayout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clickable(onClick = onClick)
        ) {
            val (highlight, iconAndDateLayout, categoryLayout, amountLayout) = createRefs()

            Row(
                modifier = Modifier
                    .constrainAs(highlight) {
                        height = Dimension.fillToConstraints
                        top.linkTo(parent.top)
                        start.linkTo(parent.start)
                        bottom.linkTo(parent.bottom)
                    }
                    .width(10.dp)
                    .background(color = highlightColor)
            ) {}
            Row(
                modifier = Modifier
                    .constrainAs(iconAndDateLayout) {
                        height = Dimension.fillToConstraints
                        top.linkTo(parent.top)
                        start.linkTo(highlight.end)
                        bottom.linkTo(parent.bottom)
                    }
            ) {
                val once = item.transaction.type === ScheduleType.Once
                DrawableResource(
                    drawableResId = if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
                )
                Column {
                    //Year
                    val year = item.transaction.nextPayDate.getDateYear()
                    if (year != DateTimeHelper.year) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = year.toString(),
                            textAlign = TextAlign.End,
                            color = getColor(color = android.R.attr.textColorPrimary),
                            fontSize = 9.sp
                        )
                    }
                    //Date
                    Text(
                        text = _dateFormat.format(item.transaction.nextPayDate),
                        color = getColor(color = android.R.attr.textColorPrimary),
                        fontSize = 12.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .constrainAs(categoryLayout) {
                        width = Dimension.fillToConstraints
                        start.linkTo(iconAndDateLayout.end, margin = 8.dp)
                        end.linkTo(amountLayout.start, margin = 8.dp)
                        top.linkTo(parent.top)
                    }
            ) {
                //Category or transfer
                val categoryText = getScheduleCategoryString(item)
                if (categoryText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = categoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Receiver
                val receiverText = getScheduleReceiverString(item)
                if (receiverText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = receiverText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Project
                if (item.hasSplits || !item.projectName.isNullOrBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = if (item.hasSplits) stringResource(id = R.string.has_splits_text) else item.projectName!!,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Memo
                if (!item.transaction.memo.isNullOrBlank())
                    Text(
                        text = MemoTemplatesHelper.processTemplates(
                            LocalContext.current,
                            item.transaction.memo,
                            item.transaction.nextPayDate
                        ) ?: "",
                        fontSize = 10.sp,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
            }
            Column(
                modifier = Modifier
                    .constrainAs(amountLayout) {
                        end.linkTo(parent.end)
                        top.linkTo(parent.top)
                    },
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = item.currency.amountToText(item.transaction.amount),
                    color = colorResource(
                        id = when {
                            item.transaction.otherTransactionId != null -> R.color.amountTransfer
                            item.transaction.amount > BigDecimal.ZERO -> R.color.amountPositive
                            else -> R.color.amountNegative
                        }
                    )
                )
                Text(
                    text = item.accountName ?: "[unknown]",
                    fontSize = 11.sp
                )
            }
        }
    }

    @Composable
    fun TransactionItem(item: TransactionDetails, onClick: () -> Unit) {
        ConstraintLayout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clickable(onClick = onClick)
        ) {
            val (iconsLayout, dateAndNumberLayout, categoryLayout, amountLayout) = createRefs()

            ConstraintLayout(
                modifier = Modifier
                    .constrainAs(iconsLayout) {
                        top.linkTo(parent.top)
                        start.linkTo(parent.start)
                    }
                    .padding(top = 2.dp, end = 2.dp, start = 0.dp)
            ) {
                val (transactionIcon, locationIcon, imagesIcon, confirmationIcon) = createRefs()
                //Income or Expense
                DrawableResource(
                    modifier = Modifier
                        .size(14.dp)
                        .constrainAs(transactionIcon) {
                            bottom.linkTo(parent.bottom, margin = 10.dp)
                            end.linkTo(parent.end, margin = 4.dp)
                            start.linkTo(parent.start, margin = 4.dp)
                            top.linkTo(parent.top, margin = 10.dp)
                        },
                    drawableResId = when {
                        item.transaction.otherTransactionId != null -> R.drawable.ic_arrow_transfer_24dp
                        item.transaction.amount > BigDecimal.ZERO -> R.drawable.ic_arrow_income_24dp
                        else -> R.drawable.ic_arrow_expense_24dp
                    }
                )
                //Location
                DrawableResource(
                    modifier = Modifier
                        .size(if (item.hasLocation) 9.dp else 0.dp)
                        .constrainAs(locationIcon) {
                            bottom.linkTo(parent.bottom, margin = 5.dp)
                            start.linkTo(parent.start)
                        },
                    drawableResId = R.drawable.ic_my_location_black_24dp
                )
                //Images
                DrawableResource(
                    modifier = Modifier
                        .size(if (item.hasImages) 10.dp else 0.dp)
                        .constrainAs(imagesIcon) {
                            top.linkTo(parent.top, margin = 1.dp)
                            start.linkTo(parent.start)
                        },
                    drawableResId = R.drawable.ic_attach_file_black_24dp
                )
                //Confirmation
                if (item.transaction.isConfirmed)
                    DrawableResource(
                        modifier = Modifier
                            .size(10.dp)
                            .constrainAs(confirmationIcon) {
                                bottom.linkTo(parent.bottom, margin = 8.dp)
                                end.linkTo(parent.end)
                            },
                        drawableResId = R.drawable.ic_confirmed_black_24dp
                    )
            }

            Column(
                modifier = Modifier
                    .constrainAs(dateAndNumberLayout) {
                        start.linkTo(iconsLayout.end)
                        top.linkTo(parent.top)
                    }
            ) {
                //Year
                val year = item.transaction.date.getDateYear()
                if (year != DateTimeHelper.year) {
                    Text(
                        text = year.toString(),
                        textAlign = TextAlign.End,
                        color = getColor(color = android.R.attr.textColorPrimary),
                        fontSize = 9.sp
                    )
                }
                //Date
                Text(
                    text = _dateFormat.format(item.transaction.date),
                    color = getColor(color = android.R.attr.textColorPrimary),
                    fontSize = 12.sp
                )
                //Time
                if (_showTime)
                    Text(
                        text = _timeFormat.format(item.transaction.date),
                        color = getColor(color = android.R.attr.textColorPrimary),
                        fontSize = 9.sp
                    )
                //Number
                if (!item.transaction.number.isNullOrBlank())
                    Text(
                        text = item.transaction.number?.trim() ?: "",
                        fontSize = 8.sp
                    )
            }

            Column(
                modifier = Modifier
                    .constrainAs(categoryLayout) {
                        width = Dimension.fillToConstraints
                        start.linkTo(dateAndNumberLayout.end, margin = 8.dp)
                        end.linkTo(amountLayout.start, margin = 8.dp)
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                    }
            ) {
                //Category or transfer
                val paymentSourceText = getSourceString(item)
                if (paymentSourceText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = paymentSourceText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                val paymentDestText = getDestString(item)
                if (paymentDestText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = paymentDestText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Receiver
                if (!item.receiverName.isNullOrBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = item.receiverName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Project
                if (!item.projectName.isNullOrBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = item.projectName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
                //Memo
                val memoText = MemoTemplatesHelper.processTemplates(
                    LocalContext.current,
                    item.transaction.memo,
                    item.transaction.date
                ) ?: ""
                if (memoText.isNotBlank())
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = memoText,
                        fontSize = 10.sp,
                        color = getColor(color = android.R.attr.textColorPrimary)
                    )
            }
            Column(
                modifier = Modifier
                    .constrainAs(amountLayout) {
                        end.linkTo(parent.end)
                        top.linkTo(parent.top)
                    },
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = item.currency.amountToText(item.transaction.amount),
                    color = colorResource(
                        id = when {
                            item.transaction.otherTransactionId != null -> R.color.amountTransfer
                            item.transaction.amount > BigDecimal.ZERO -> R.color.amountPositive
                            else -> R.color.amountNegative
                        }
                    )
                )
                Text(
                    text = item.accountName ?: "[unknown]",
                    fontSize = 11.sp
                )
            }
        }
    }

    @Composable
    fun DrawableResource(drawableResId: Int, modifier: Modifier = Modifier) {
        val painter = painterResource(id = drawableResId)
        Image(
            painter = painter,
            contentDescription = "",
            modifier = modifier
        )
    }

    @Composable
    fun getColor(color: Int): Color {
        return colorResource(LocalContext.current.getColorFromAttrs(color).resourceId)
    }

    @Composable
    fun getSourceString(item: TransactionDetails): String {
        if (item.transaction.otherTransactionId != null) {
            if (item.accountType == AccountType.Loan)
                return stringResource(
                    id = if (item.transaction.amount > BigDecimal.ZERO)
                        R.string.transfer_from_debt_to_account_positive
                    else
                        R.string.transfer_from_debt_to_account_negative
                )
            else if (item.otherAccountType == AccountType.Loan)
                return stringResource(
                    id = if (item.transaction.amount > BigDecimal.ZERO)
                        R.string.transfer_from_account_to_debt_positive
                    else
                        R.string.transfer_from_account_to_debt_negative
                )
            else
                return stringResource(
                    id = if (item.transaction.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source,
                    item.otherAccountName ?: "<unknown>"
                )
        } else if (item.hasSplits)
            return stringResource(id = R.string.has_splits_text)
        else if (!item.categoryName.isNullOrBlank())
            return item.categoryName
        else
            return ""
    }

    @Composable
    fun getDestString(item: TransactionDetails): String {
        if (item.transaction.otherTransactionId != null) {
            return if (item.accountType == AccountType.Loan)
                "[${item.accountName ?: "<unknown>"}]"
            else if (item.otherAccountType == AccountType.Loan)
                "[${item.otherAccountName ?: "<unknown>"}]"
            else
                stringResource(
                    id = if (item.transaction.amount < BigDecimal.ZERO) R.string.transfer_source else R.string.transfer_dest,
                    item.accountName ?: "<unknown>"
                )
        }
        return ""
    }

    @Composable
    fun getScheduleCategoryString(item: ScheduleDetails): String {
        if (item.transaction.otherTransactionId != null) {
            return stringResource(
                id = R.string.schedule_transfer_source,
                if (item.transaction.amount < BigDecimal.ZERO)
                    item.accountName ?: "<unknown>"
                else
                    item.otherAccountName ?: "<unknown>",
            )
        }
        return item.categoryName ?: ""
    }

    @Composable
    fun getScheduleReceiverString(item: ScheduleDetails): String {
        if (item.transaction.otherTransactionId != null) {
            return stringResource(
                id = R.string.schedule_transfer_dest,
                if (item.transaction.amount < BigDecimal.ZERO)
                    item.otherAccountName ?: "<unknown>"
                else
                    item.accountName ?: "<unknown>",
            )
        }
        return item.receiverName ?: ""
    }

    private fun Context.getColorFromAttrs(attr: Int): TypedValue {
        return TypedValue().apply {
            theme.resolveAttribute(attr, this, true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        addTransactionObserver.unregister()
        editTransactionObserver.unregister()
        addScheduledTransactionObserver.unregister()
        editScheduledTransactionObserver.unregister()
    }

    private fun transactionCallback(changed: Boolean) {
        // Do not need to do anything
    }

    companion object {
        fun newInstance(): CalendarViewFragment =
            CalendarViewFragment().apply {
                arguments = Bundle()
            }
    }

    abstract class ActivityContract<T> : ActivityResultContract<T, Boolean>() {
        override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
            return intent?.getBooleanExtra("Changed", false) == true
        }
    }

    class ScheduleAddActivityContract : ActivityContract<Date>() {
        override fun createIntent(context: Context, input: Date): Intent =
            TransactionActivity.newScheduledIntent(context, input)
    }

    class ScheduleEditActivityContract : ActivityContract<UUID>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newScheduledIntent(context, input)
    }

    class TransactionAddActivityContract : ActivityContract<Date>() {
        override fun createIntent(context: Context, input: Date): Intent =
            TransactionActivity.newIntent(context, input, BigDecimal.ZERO, null)
    }

    class TransactionEditActivityContract : ActivityContract<UUID>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newIntent(context, input)
    }
}
