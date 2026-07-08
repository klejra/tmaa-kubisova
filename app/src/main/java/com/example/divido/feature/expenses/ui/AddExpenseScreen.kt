package com.example.divido.feature.expenses.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import com.example.divido.DividoApplication
import com.example.divido.R
import com.example.divido.core.Currency
import com.example.divido.feature.expenses.data.repository.ExpenseRepository
import com.example.divido.feature.groups.data.repository.GroupRepository
import androidx.compose.foundation.layout.width

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    groupId: Long,
    onExpenseAdded: () -> Unit,
    editExpenseId: Long? = null
) {
    val context = LocalContext.current
    val application = context.applicationContext as DividoApplication
    val expenseRepository = ExpenseRepository(application.database.expenseDao())
    val groupRepository = GroupRepository(application.database.groupDao())
    val cloudSyncRepository = com.example.divido.core.cloud.CloudSyncRepository(
        application.database.groupDao(),
        application.database.expenseDao()
    )
    val currencyRepository = com.example.divido.core.network.CurrencyRepository()
    val viewModel: ExpenseViewModel = viewModel(
        factory = ExpenseViewModel.Factory(
            expenseRepository,
            groupRepository,
            cloudSyncRepository,
            currencyRepository,
            groupId
        )
    )

    val members by viewModel.members.collectAsState()
    val group by viewModel.group.collectAsState()
    val currency = Currency.fromCode(group?.currency)

    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedPayerId by remember { mutableStateOf<Long?>(null) }
    var splitType by remember { mutableStateOf("EQUAL") }
    val selectedMembers = remember { mutableStateMapOf<Long, Boolean>() }
    val customAmounts = remember { mutableStateMapOf<Long, String>() }

    var descriptionError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    var payerError by remember { mutableStateOf(false) }
    var splitErrorMessage by remember { mutableStateOf<String?>(null) }

    val isEditing = editExpenseId != null
    var hasPrefilled by remember { mutableStateOf(false) }

    // Pri uprave raz nacita existujuci vydavok a vyplni formular.
    // Pocka, kym sa nacitaju clenovia aby sa spravne odznacili nezucastneni ludia.
    LaunchedEffect(editExpenseId, members) {
        if (editExpenseId != null && !hasPrefilled && members.isNotEmpty()) {
            viewModel.loadExpenseForEdit(editExpenseId)?.let { (expense, shares) ->
                description = expense.description
                amount = expense.totalAmount.toString()
                selectedPayerId = expense.paidByMemberId
                splitType = expense.splitType
                val involvedIds = shares.map { it.memberId }.toSet()
                shares.forEach { share ->
                    selectedMembers[share.memberId] = true
                    if (expense.splitType == "UNEQUAL") {
                        customAmounts[share.memberId] = share.amountOwed.toString()
                    }
                }
                members.forEach { m ->
                    if (m.id !in involvedIds) selectedMembers[m.id] = false
                }
                hasPrefilled = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) stringResource(R.string.edit_expense_title) else stringResource(R.string.add_expense_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onExpenseAdded) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.expense_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    descriptionError = false
                },
                label = { Text(stringResource(R.string.description_required_label)) },
                isError = descriptionError,
                supportingText = if (descriptionError) {
                    { Text(stringResource(R.string.description_is_required)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it
                    amountError = false
                    splitErrorMessage = null
                },
                label = { Text(stringResource(R.string.total_amount_label)) },
                isError = amountError,
                supportingText = if (amountError) {
                    { Text(stringResource(R.string.enter_valid_amount)) }
                } else null,
                suffix = { Text(currency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.paid_by),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (payerError) {
                Text(
                    text = stringResource(R.string.please_select_who_paid),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                members.forEach { member ->
                    FilterChip(
                        selected = selectedPayerId == member.id,
                        onClick = {
                            selectedPayerId = member.id
                            payerError = false
                        },
                        label = { Text(member.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.split_type),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = splitType == "EQUAL",
                    onClick = { splitType = "EQUAL" },
                    label = { Text(stringResource(R.string.equal)) }
                )
                FilterChip(
                    selected = splitType == "UNEQUAL",
                    onClick = { splitType = "UNEQUAL" },
                    label = { Text(stringResource(R.string.unequal)) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.split_between),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (splitType == "UNEQUAL") {
                Text(
                    text = stringResource(R.string.leave_blank_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            members.forEach { member ->
                val isSelected = selectedMembers[member.id] ?: true
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { selectedMembers[member.id] = it }
                        )
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    if (splitType == "UNEQUAL" && isSelected) {
                        OutlinedTextField(
                            value = customAmounts[member.id] ?: "",
                            onValueChange = {
                                customAmounts[member.id] = it
                                splitErrorMessage = null
                            },
                            label = { Text(stringResource(R.string.amount)) },
                            placeholder = { Text(stringResource(R.string.rest)) },
                            suffix = { Text(currency.symbol) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            ),
                            modifier = Modifier
                                .width(120.dp),
                            singleLine = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            splitErrorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    var valid = true
                    splitErrorMessage = null
                    if (description.isBlank()) { descriptionError = true; valid = false }
                    val parsedAmount = amount.toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0) {
                        amountError = true; valid = false
                    }
                    if (selectedPayerId == null) { payerError = true; valid = false }

                    val involvedMembers = members.filter {
                        selectedMembers[it.id] ?: true
                    }
                    if (involvedMembers.isEmpty()) { valid = false }

                    // Pri nerovnomernom rozdeleni sa sumy beru podla zadanej hodnoty a prazdne
                    // policka si rovnomerne rozdelia zvysok.
                    if (valid && splitType == "UNEQUAL" && parsedAmount != null) {
                        // null = ostane prazdne, cislo = zadane (zadana moze byt aj 0).
                        val typedValues = involvedMembers.map {
                            customAmounts[it.id]?.takeIf { s -> s.isNotBlank() }?.toDoubleOrNull()
                        }
                        val sumTyped = typedValues.filterNotNull().sum()
                        val blankCount = typedValues.count { it == null }

                        if (sumTyped - parsedAmount > 0.01) {
                            // Zadane sumy presahuju celkovu sumu.
                            splitErrorMessage = context.getString(
                                R.string.split_more_than_total,
                                "%.2f".format(sumTyped),
                                "%.2f".format(parsedAmount)
                            )
                            valid = false
                        } else if (blankCount == 0 && kotlin.math.abs(sumTyped - parsedAmount) > 0.01) {
                            // Ziadne prazdne policko pre zvysok sumy, sucet nesedi s celkovou sumou.
                            splitErrorMessage = if (sumTyped < parsedAmount) {
                                context.getString(
                                    R.string.split_less_than_total,
                                    "%.2f".format(sumTyped),
                                    "%.2f".format(parsedAmount)
                                )
                            } else {
                                context.getString(
                                    R.string.split_not_equal_total,
                                    "%.2f".format(sumTyped),
                                    "%.2f".format(parsedAmount)
                                )
                            }
                            valid = false
                        }
                    }

                    if (!valid) return@Button

                    val splits: Map<Long, Pair<String, Double>> = if (splitType == "EQUAL") {
                        val share = parsedAmount!! / involvedMembers.size
                        involvedMembers.associate { it.id to Pair(it.name, share) }
                    } else {
                        val typed = involvedMembers.associate { member ->
                            member.id to (customAmounts[member.id]
                                ?.takeIf { it.isNotBlank() }?.toDoubleOrNull())
                        }
                        val sumTyped = typed.values.filterNotNull().sum()
                        val blankIds = typed.filterValues { it == null }.keys
                        val leftover = (parsedAmount!! - sumTyped).coerceAtLeast(0.0)
                        val perBlank = if (blankIds.isNotEmpty()) leftover / blankIds.size else 0.0

                        involvedMembers.associate { member ->
                            val amountOwed = typed[member.id] ?: perBlank
                            member.id to Pair(member.name, amountOwed)
                        }
                    }

                    if (isEditing && editExpenseId != null) {
                        viewModel.updateExpense(
                            expenseId = editExpenseId,
                            description = description.trim(),
                            totalAmount = parsedAmount,
                            paidByMemberId = selectedPayerId!!,
                            splitType = splitType,
                            memberSplits = splits
                        )
                    } else {
                        viewModel.createExpense(
                            description = description.trim(),
                            totalAmount = parsedAmount,
                            paidByMemberId = selectedPayerId!!,
                            splitType = splitType,
                            memberSplits = splits
                        )

                        // Notifikacia na stavovy riadok vyskoci iba pri novom vydavku.
                        val payerName = members.find { it.id == selectedPayerId }?.name ?: "someone"
                        com.example.divido.core.notifications.ExpenseNotifier.notifyExpenseAdded(
                            context = context,
                            groupName = group?.name ?: "your group",
                            expenseDescription = description.trim(),
                            formattedAmount = com.example.divido.core.formatAmount(parsedAmount, currency),
                            payerName = payerName
                        )
                    }

                    onExpenseAdded()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isEditing) stringResource(R.string.save_changes) else stringResource(R.string.add_expense_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}