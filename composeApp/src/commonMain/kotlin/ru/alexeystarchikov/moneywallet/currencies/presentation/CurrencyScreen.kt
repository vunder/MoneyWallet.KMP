package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_exchange_rate
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.baseline_refresh_24
import moneywallet.composeapp.generated.resources.baseline_save_24
import moneywallet.composeapp.generated.resources.currency_create_title
import moneywallet.composeapp.generated.resources.currency_digits
import moneywallet.composeapp.generated.resources.currency_digits_values
import moneywallet.composeapp.generated.resources.currency_iso_code
import moneywallet.composeapp.generated.resources.currency_name
import moneywallet.composeapp.generated.resources.currency_save_error_empty_iso_code
import moneywallet.composeapp.generated.resources.currency_save_error_empty_name
import moneywallet.composeapp.generated.resources.currency_save_error_empty_suffix
import moneywallet.composeapp.generated.resources.currency_save_error_parse_rate
import moneywallet.composeapp.generated.resources.currency_suffix_or_prefix
import moneywallet.composeapp.generated.resources.currency_use_prefix
import moneywallet.composeapp.generated.resources.currency_use_suffix
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfo
import ru.alexeystarchikov.moneywallet.presentation.AutoCompleteTextField
import kotlin.math.max

@Composable
fun CurrencyScreen(
    modifier: Modifier = Modifier,
    currencies: State<ImmutableList<CurrencyInfo>>,
    name: State<String>,
    onNameChange: (String) -> Unit,
    isoCode: State<String>,
    onIsoCodeChange: (String) -> Unit,
    suffix: State<String>,
    onSuffixChange: (String) -> Unit,
    prefixOrSuffix: State<Boolean>,
    onPrefixOrSuffixChange: (Boolean) -> Unit,
    digits: State<Int>,
    onDigitsChange: (Int) -> Unit,
    rate: State<Double>,
    onRateChange: (Double) -> Unit,
    onRateRefresh: () -> Unit,
    onSave: () -> Unit
) {
    var emptyNameError by remember { mutableStateOf(false) }
    var emptyIsoCodeError by remember { mutableStateOf(false) }
    var emptySuffixError by remember { mutableStateOf(false) }
    var hasRateError by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                emptyNameError = name.value.isBlank()
                emptyIsoCodeError = isoCode.value.isBlank()
                emptySuffixError = suffix.value.isBlank()
                if (!emptyNameError && !emptyIsoCodeError && !emptySuffixError && !hasRateError)
                    onSave()
            }) {
                Icon(
                    painterResource(Res.drawable.baseline_save_24),
                    stringResource(Res.string.currency_create_title)
                )
            }
        }
    ) { innerPaddings ->
        var digitsMenuExpanded by remember { mutableStateOf(false) }
        var selectedDigitIndex by remember {
            mutableIntStateOf(
                max(
                    0, when (digits.value) {
                        6 -> 3
                        8 -> 4
                        else -> digits.value - 1
                    }
                )
            )
        }
        var exchangeRateText by remember(rate.value) { mutableStateOf(rate.value.toString()) }
        val selectCurrencyItem = { info: CurrencyInfo ->
            emptyNameError = info.name.isBlank()
            emptyIsoCodeError = info.code.isBlank()
            onNameChange(info.name)
            onIsoCodeChange(info.code)
            if (info.suffix.isNotBlank()) {
                emptySuffixError = info.suffix.isBlank()
                onSuffixChange(info.suffix)
            } else {
                emptySuffixError = suffix.value.isBlank()
            }
        }

        Column(modifier = Modifier.padding(innerPaddings)) {
            AutoCompleteTextField(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.currency_name),
                value = name,
                onValueChange = {
                    emptyNameError = it.isBlank()
                    onNameChange(it)
                },
                suggestions = currencies.value,
                onQuery = { it.name.contains(name.value, ignoreCase = true) },
                onItemClick = selectCurrencyItem,
                itemContent = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(text = it.name.highlight(name.value))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = it.code,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = it.suffix)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                hasError = emptyNameError,
                errorText = stringResource(Res.string.currency_save_error_empty_name)
            )

            AutoCompleteTextField(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.currency_iso_code),
                value = isoCode,
                onValueChange = {
                    emptyIsoCodeError = it.isBlank()
                    onIsoCodeChange(it.uppercase())
                },
                suggestions = currencies.value,
                onQuery = { it.code.contains(isoCode.value, ignoreCase = true) },
                onItemClick = selectCurrencyItem,
                itemContent = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(text = it.name)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = it.code.highlight(template = isoCode.value),
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = it.suffix)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next
                ),
                hasError = emptyIsoCodeError,
                errorText = stringResource(Res.string.currency_save_error_empty_iso_code)
            )

            TextField(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(Res.string.currency_use_suffix)) },
                value = suffix.value,
                onValueChange = {
                    emptySuffixError = it.isBlank()
                    onSuffixChange(it)
                },
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                isError = emptySuffixError,
                supportingText = {
                    if (emptySuffixError)
                        Text(stringResource(Res.string.currency_save_error_empty_suffix))
                }
            )

            Spacer(modifier = Modifier.padding(8.dp))
            Text(
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                text = stringResource(Res.string.currency_suffix_or_prefix)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = prefixOrSuffix.value,
                        onClick = { onPrefixOrSuffixChange(!prefixOrSuffix.value) },
                        role = Role.Switch
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    style = MaterialTheme.typography.bodyMedium,
                    text = stringResource(
                        if (prefixOrSuffix.value)
                            Res.string.currency_use_prefix
                        else
                            Res.string.currency_use_suffix
                    )
                )
                Switch(
                    checked = prefixOrSuffix.value,
                    onCheckedChange = null
                )
            }

            val digitStrings = stringArrayResource(Res.array.currency_digits_values)

            Spacer(modifier = Modifier.padding(8.dp))
            Text(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = stringResource(Res.string.currency_digits),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { digitsMenuExpanded = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = digitStrings[selectedDigitIndex]
                )
                Icon(painterResource(Res.drawable.baseline_arrow_drop_down_24), null)
            }
            DropdownMenu(
                expanded = digitsMenuExpanded,
                onDismissRequest = { digitsMenuExpanded = false }
            ) {
                digitStrings.forEachIndexed { index, digitString ->
                    DropdownMenuItem(
                        text = { Text(text = digitString) },
                        onClick = {
                            selectedDigitIndex = index
                            onDigitsChange(
                                when (index) {
                                    0 -> 0
                                    1 -> 2
                                    2 -> 3
                                    3 -> 6
                                    4 -> 8
                                    else -> 0
                                }
                            )
                            digitsMenuExpanded = false
                        }
                    )
                }
            }

            TextField(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(Res.string.account_details_exchange_rate)) },
                isError = hasRateError,
                supportingText = {
                    if (hasRateError)
                        Text(
                            stringResource(
                                Res.string.currency_save_error_parse_rate,
                                exchangeRateText
                            )
                        )
                },
                value = exchangeRateText,
                onValueChange = {
                    exchangeRateText = it
                    if (it.isNotBlank())
                        try {
                            val value = it.toDouble()
                            hasRateError = value <= 0
                            onRateChange(value)
                        } catch (_: NumberFormatException) {
                            hasRateError = true
                        }
                    else
                        hasRateError = true
                },
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = onRateRefresh, enabled = isoCode.value.isNotBlank()) {
                        Icon(
                            painterResource(Res.drawable.baseline_refresh_24),
                            contentDescription = null,
                        )
                    }
                }
            )
        }
    }
}
