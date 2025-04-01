package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_credit_card_grace_period
import moneywallet.composeapp.generated.resources.account_credit_card_grace_period_day
import moneywallet.composeapp.generated.resources.account_credit_card_grace_period_day_wrong_value
import moneywallet.composeapp.generated.resources.account_credit_card_grace_period_wrong_value
import moneywallet.composeapp.generated.resources.account_credit_card_wrong_numeric_value
import moneywallet.composeapp.generated.resources.account_deposit_start_date
import moneywallet.composeapp.generated.resources.account_details_credit_limit
import moneywallet.composeapp.generated.resources.account_details_debit_card_overdraft
import moneywallet.composeapp.generated.resources.account_details_deposit_end_date
import moneywallet.composeapp.generated.resources.account_details_description
import moneywallet.composeapp.generated.resources.account_details_interest_rate
import moneywallet.composeapp.generated.resources.account_details_interest_rate_tax
import moneywallet.composeapp.generated.resources.account_edit_clear_image
import moneywallet.composeapp.generated.resources.account_edit_initial_balance
import moneywallet.composeapp.generated.resources.account_edit_name
import moneywallet.composeapp.generated.resources.account_edit_state
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.domain.ByteArrayWrapper
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditContent(
    modifier: Modifier = Modifier,
    isNew: Boolean,
    image: ByteArrayWrapper,
    onImageClick: () -> Unit,
    onClearImage: () -> Unit,
    type: AccountType,
    onTypeChange: (AccountType) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    currency: CurrencyUiModel,
    currencies: ImmutableList<CurrencyUiModel>,
    onCurrencyChange: (CurrencyUiModel) -> Unit,
    balance: String,
    onBalanceClick: () -> Unit,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    consider: Boolean,
    onConsiderChange: (Boolean) -> Unit,

    interestRate: String,
    onInterestRateClick: () -> Unit,
    incomeTax: String,
    onIncomeTaxClick: () -> Unit,
    gracePeriod: Int,
    onGracePeriodChange: (Int) -> Unit,
    gracePeriodDay: Int,
    onGracePeriodDayChange: (Int) -> Unit,

    creditLimit: String,
    onCreditLimitClick: () -> Unit,

    overdraft: String,
    onOverdraftClick: () -> Unit,

    startDate: FormattedDate,
    onStartDateChange: (LocalDate) -> Unit,
    endDate: FormattedDate,
    onEndDateChange: (LocalDate) -> Unit,

    description: String,
    onDescriptionChange: (String) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box {
            if (image.hasData()) {
                val bitmap = decodeSampledBitmapFromResource(image.data, 100, 100)
                if (bitmap != null) {
                    Image(
                        modifier = Modifier
                            .size(132.dp)
                            .clickable { onImageClick() }
                            .padding(16.dp),
                        bitmap = bitmap,
                        contentScale = ContentScale.Fit,
                        contentDescription = null
                    )
                } else {
                    Image(
                        modifier = Modifier
                            .size(100.dp)
                            .clickable { onImageClick() },
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = "Account's image cannot be displayed",
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.error)
                    )
                }

                FilledTonalIconButton(
                    modifier = Modifier.align(Alignment.TopEnd),
                    onClick = onClearImage
                ) {
                    Icon(
                        Icons.Default.Clear,
                        stringResource(Res.string.account_edit_clear_image)
                    )
                }
            } else {
                DrawableResource(
                    modifier = Modifier
                        .size(100.dp)
                        .clickable { onImageClick() },
                    drawableRes = type.getImageResource()
                )
            }
        }

        if (isNew) {
            Spacer(Modifier.size(8.dp))

            AccountTypeSelector(
                value = type,
                onValueChange = onTypeChange
            )
        }

        Spacer(Modifier.size(16.dp))

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(Res.string.account_edit_name)) },
            singleLine = true
        )

        Spacer(Modifier.size(16.dp))

        CurrencySelector(
            modifier = Modifier.fillMaxWidth(),
            value = currency,
            items = currencies,
            onChanged = onCurrencyChange
        )

        if (balance.isNotEmpty()) {
            Spacer(Modifier.size(16.dp))

            Text(
                text = stringResource(Res.string.account_edit_initial_balance),
                color = MaterialTheme.colorScheme.onSurface
            )
            ElevatedButton(onClick = onBalanceClick) {
                Text(
                    text = balance,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.size(16.dp))

        Text(
            text = stringResource(Res.string.account_edit_state),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!isNew) {
            AccountOpenComponent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                value = isOpen,
                onValueChange = onOpenChange
            )
        }
        AccountConsiderComponent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            value = consider,
            onValueChange = onConsiderChange
        )

        // Account-specific UI
        AnimatedVisibility(visible = type == AccountType.BankAccount) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.size(16.dp))

                Text(
                    text = stringResource(Res.string.account_details_interest_rate),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ElevatedButton(onClick = onInterestRateClick) {
                    Text(
                        text = interestRate,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = stringResource(Res.string.account_details_interest_rate_tax),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ElevatedButton(onClick = onIncomeTaxClick) {
                    Text(
                        text = incomeTax,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        AnimatedVisibility(visible = type == AccountType.CreditCard) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.size(16.dp))

                Text(
                    text = stringResource(Res.string.account_details_credit_limit),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ElevatedButton(onClick = onCreditLimitClick) {
                    Text(
                        text = creditLimit,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                var gracePeriodText by remember { mutableStateOf(gracePeriod.toString()) }
                var gracePeriodError by remember { mutableStateOf("") }
                val coroutineScope = rememberCoroutineScope()

                Spacer(Modifier.size(8.dp))
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = gracePeriodText,
                    onValueChange = {
                        gracePeriodText = it
                        coroutineScope.launch {
                            it.toIntOrNull()?.let { value ->
                                if (value < 0) {
                                    gracePeriodError =
                                        getString(Res.string.account_credit_card_grace_period_wrong_value)
                                } else {
                                    gracePeriodError = ""
                                    onGracePeriodChange(value)
                                }
                            } ?: run {
                                gracePeriodError =
                                    getString(Res.string.account_credit_card_wrong_numeric_value)
                            }
                        }
                    },
                    isError = gracePeriodError.isNotEmpty(),
                    supportingText = { Text(gracePeriodError) },
                    label = { Text(stringResource(Res.string.account_credit_card_grace_period)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number)
                )

                var gracePeriodDayText by remember { mutableStateOf(gracePeriodDay.toString()) }
                var gracePeriodDayError by remember { mutableStateOf("") }
                Spacer(Modifier.size(8.dp))
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = gracePeriodDayText,
                    onValueChange = {
                        gracePeriodDayText = it
                        coroutineScope.launch {
                            it.toIntOrNull()?.let { value ->
                                if (value < 1 || value > 31) {
                                    gracePeriodDayError =
                                        getString(Res.string.account_credit_card_grace_period_day_wrong_value)
                                } else {
                                    gracePeriodDayError = ""
                                    onGracePeriodDayChange(value)
                                }
                            } ?: run {
                                gracePeriodDayError =
                                    getString(Res.string.account_credit_card_wrong_numeric_value)
                            }
                        }
                    },
                    isError = gracePeriodDayError.isNotEmpty(),
                    supportingText = { Text(gracePeriodDayError) },
                    label = { Text(stringResource(Res.string.account_credit_card_grace_period_day)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number)
                )
            }
        }

        AnimatedVisibility(visible = type == AccountType.DebitCard) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.size(16.dp))

                Text(
                    text = stringResource(Res.string.account_details_debit_card_overdraft),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ElevatedButton(onClick = onOverdraftClick) {
                    Text(
                        text = overdraft,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
//                    val overdraft =
//                        AccountHelper.getValue(info, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
//                    binding.accountOverdraft.text = viewModel.currency?.amountToText(overdraft)

//            ).collect { viewModel.setAdditionalValue(Account.OVERDRAFT_INFO, it.abs()) }
            }
        }

        AnimatedVisibility(visible = type == AccountType.Deposit) {
            var requestStartDate by remember { mutableStateOf(false) }
            var requestEndDate by remember { mutableStateOf(false) }

            if (requestStartDate) {
                val dateState =
                    rememberDatePickerState(
                        initialSelectedDateMillis = startDate.date.toInstant(
                            TimeZone.currentSystemDefault()
                        ).toEpochMilliseconds()
                    )
                DatePickerDialog(
                    onDismissRequest = { requestStartDate = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                requestStartDate = false
                                onStartDateChange(
                                    LocalDate.fromEpochMilliseconds(
                                        dateState.selectedDateMillis ?: 0
                                    )
                                )
                            },
                            enabled = dateState.selectedDateMillis != null
                        ) {
                            Text(stringResource(Res.string.dialog_ok))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { requestStartDate = false }) {
                            Text(stringResource(Res.string.dialog_cancel))
                        }
                    }
                ) {
                    DatePicker(state = dateState)
                }
            }
            if (requestEndDate) {
                val dateState =
                    rememberDatePickerState(
                        initialSelectedDateMillis = endDate.date.toInstant(
                            TimeZone.currentSystemDefault()
                        ).toEpochMilliseconds()
                    )
                DatePickerDialog(
                    onDismissRequest = { requestEndDate = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                requestEndDate = false
                                onEndDateChange(
                                    LocalDate.fromEpochMilliseconds(
                                        dateState.selectedDateMillis ?: 0
                                    )
                                )
                            },
                            enabled = dateState.selectedDateMillis != null
                        ) {
                            Text(stringResource(Res.string.dialog_ok))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { requestEndDate = false }) {
                            Text(stringResource(Res.string.dialog_cancel))
                        }
                    }
                ) {
                    DatePicker(state = dateState)
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.size(16.dp))

                Text(
                    text = stringResource(Res.string.account_details_interest_rate),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ElevatedButton(onClick = onInterestRateClick) {
                    Text(
                        text = interestRate,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.size(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { requestStartDate = true }
                ) {
                    Text(
                        text = stringResource(Res.string.account_deposit_start_date),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Text(
                            text = startDate.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.size(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { requestEndDate = true }
                ) {
                    Text(
                        text = stringResource(Res.string.account_details_deposit_end_date),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Text(
                            text = endDate.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.size(16.dp))

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text(stringResource(Res.string.account_details_description)) },
            keyboardOptions = KeyboardOptions.Default.copy(
                capitalization = KeyboardCapitalization.Sentences,
                keyboardType = KeyboardType.Text
            )
        )
    }
}

@Preview
@Composable
private fun PreviewDebitCardEditContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountEditContent(
            type = AccountType.DebitCard,
            isNew = true,
            image = ByteArrayWrapper(null),
            onImageClick = {},
            onClearImage = {},
            onTypeChange = {},
            name = "My account",
            onNameChange = {},
            currency = CurrencyUiModel(Uuid.new(), "US Dollar", "USD", "$", 2),
            currencies = persistentListOf(),
            onCurrencyChange = {},
            balance = "$123 456.789",
            onBalanceClick = {},
            isOpen = true,
            onOpenChange = {},
            consider = true,
            onConsiderChange = {},

            interestRate = "",
            onInterestRateClick = {},
            incomeTax = "15%",
            onIncomeTaxClick = {},

            creditLimit = "",
            onCreditLimitClick = {},
            gracePeriod = 1,
            onGracePeriodChange = {},
            gracePeriodDay = 1,
            onGracePeriodDayChange = {},

            overdraft = "",
            onOverdraftClick = {},

            startDate = FormattedDate(currentLocalDateTime(), ""),
            onStartDateChange = {},
            endDate = FormattedDate(currentLocalDateTime(), ""),
            onEndDateChange = {},

            description = "",
            onDescriptionChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBankAccountEditContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountEditContent(
            type = AccountType.BankAccount,
            isNew = true,
            image = ByteArrayWrapper(null),
            onImageClick = {},
            onClearImage = {},
            onTypeChange = {},
            name = "My account",
            onNameChange = {},
            currency = CurrencyUiModel(Uuid.new(), "US Dollar", "USD", "$", 2),
            currencies = persistentListOf(),
            onCurrencyChange = {},
            balance = "$123 456.789",
            onBalanceClick = {},
            isOpen = true,
            onOpenChange = {},
            consider = true,
            onConsiderChange = {},

            interestRate = "4.2%",
            onInterestRateClick = {},
            incomeTax = "15%",
            onIncomeTaxClick = {},

            creditLimit = "",
            onCreditLimitClick = {},
            gracePeriod = 1,
            onGracePeriodChange = {},
            gracePeriodDay = 1,
            onGracePeriodDayChange = {},

            overdraft = "",
            onOverdraftClick = {},

            startDate = FormattedDate(currentLocalDateTime(), ""),
            onStartDateChange = {},
            endDate = FormattedDate(currentLocalDateTime(), ""),
            onEndDateChange = {},

            description = "",
            onDescriptionChange = {}
        )
    }
}
