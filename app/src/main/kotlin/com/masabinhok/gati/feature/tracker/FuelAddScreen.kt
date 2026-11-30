package com.masabinhok.gati.feature.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masabinhok.gati.R
import com.masabinhok.gati.core.designsystem.component.GatiCard
import com.masabinhok.gati.core.designsystem.component.ListRow
import com.masabinhok.gati.core.designsystem.component.GatiScaffold
import com.masabinhok.gati.core.designsystem.component.BottomActionBar
import com.masabinhok.gati.core.designsystem.component.PrimaryButton
import com.masabinhok.gati.core.designsystem.component.RowDivider
import com.masabinhok.gati.core.designsystem.component.RowGroup
import com.masabinhok.gati.core.designsystem.component.rememberListPadding
import com.masabinhok.gati.core.designsystem.rememberHaptics
import com.masabinhok.gati.core.designsystem.theme.StatNumberStyle
import com.masabinhok.gati.ui.common.DualDatePickerDialog
import com.masabinhok.gati.ui.common.LocalDateFormatter
import com.masabinhok.gati.ui.common.km
import com.masabinhok.gati.ui.common.litres
import com.masabinhok.gati.ui.common.money

/**
 * Log a fill-up in 3 taps: type the rupees, type the odometer, Save.
 * The price per litre and "full tank" are remembered from last time.
 */
@Composable
fun FuelAddScreen(
    onBack: () -> Unit,
    viewModel: FuelAddViewModel = hiltViewModel(),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val formatter = LocalDateFormatter.current
    val haptics = rememberHaptics()
    val amountFocus = remember { FocusRequester() }
    var pickDate by remember { mutableStateOf(false) }
    val result = form.result

    LaunchedEffect(viewModel.isNew) { if (viewModel.isNew) amountFocus.requestFocus() }

    GatiScaffold(
        title = stringResource(if (viewModel.isNew) R.string.fuel_add_title else R.string.fuel_edit_title),
        subtitle = formatter.dual(form.date),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
            PrimaryButton(
                text = stringResource(R.string.action_save),
                icon = Icons.Rounded.Check,
                enabled = result != null,
                                onClick = {
                    haptics.confirm()
                    viewModel.save(onSaved = onBack)
                },
            )
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = rememberListPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "main") {
                GatiCard {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        FuelInputMode.entries.forEachIndexed { i, mode ->
                            SegmentedButton(
                                selected = form.mode == mode,
                                onClick = { haptics.tick(); viewModel.setMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, FuelInputMode.entries.size),
                            ) { Text(stringResource(if (mode == FuelInputMode.RUPEES) R.string.fuel_by_rupees else R.string.fuel_by_litres)) }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    NumberField(
                        value = form.valueText,
                        onValueChange = viewModel::setValue,
                        label = stringResource(if (form.mode == FuelInputMode.RUPEES) R.string.fuel_amount_rs else R.string.fuel_litres),
                        modifier = Modifier.focusRequester(amountFocus),
                    )
                    Spacer(Modifier.height(12.dp))
                    NumberField(
                        value = form.odometerText,
                        onValueChange = viewModel::setOdometer,
                        label = stringResource(R.string.fuel_odometer),
                        supporting = form.lastOdometer?.let { stringResource(R.string.fuel_last_odometer, formatter.km(it)) },
                        isError = form.odometerBelowLast,
                    )
                    Spacer(Modifier.height(12.dp))
                    // Prefilled with last time's price, so usually you skip this.
                    NumberField(
                        value = form.priceText,
                        onValueChange = viewModel::setPrice,
                        label = stringResource(R.string.fuel_price_per_litre),
                        leadingIcon = Icons.Rounded.Speed,
                    )
                    Spacer(Modifier.height(16.dp))
                    // Live result: what the other value works out to.
                    Text(
                        text = result?.let {
                            if (form.mode == FuelInputMode.RUPEES) formatter.litres(it.litres) else formatter.money(it.totalPaisa)
                        } ?: "—",
                        style = StatNumberStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(if (form.mode == FuelInputMode.RUPEES) R.string.fuel_you_got else R.string.fuel_you_paid),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "more") {
                RowGroup {
                    ListRow(
                        title = stringResource(R.string.fuel_full_tank),
                        value = stringResource(R.string.fuel_full_tank_hint),
                        icon = Icons.Rounded.LocalGasStation,
                        onClick = { viewModel.setFullTank(!form.fullTank); haptics.toggle(!form.fullTank) },
                        trailing = { Switch(checked = form.fullTank, onCheckedChange = null) },
                    )
                    RowDivider()
                    ListRow(
                        title = stringResource(R.string.fuel_date),
                        value = formatter.dual(form.date),
                        icon = Icons.Rounded.Event,
                        onClick = { pickDate = true },
                    )
                    RowDivider()
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        OutlinedTextField(
                            value = form.station,
                            onValueChange = viewModel::setStation,
                            label = { Text(stringResource(R.string.fuel_station)) },
                            leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Storefront, null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (pickDate) {
        DualDatePickerDialog(
            initial = form.date,
            onDismiss = { pickDate = false },
            onPicked = { viewModel.setDate(it); pickDate = false },
        )
    }
}

/** A big numeric text field. */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    isError: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supporting?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge,
        leadingIcon = leadingIcon?.let { { androidx.compose.material3.Icon(it, null) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    )
}
