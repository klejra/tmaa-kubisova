package com.example.divido.feature.expenses.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import com.example.divido.DividoApplication
import com.example.divido.R
import com.example.divido.core.Currency
import com.example.divido.core.cloud.CloudSyncRepository
import com.example.divido.core.cloud.UploadResult
import com.example.divido.core.formatAmount
import com.example.divido.core.network.CurrencyRepository
import com.example.divido.feature.expenses.data.local.ExpenseEntity
import com.example.divido.feature.expenses.data.local.ExpenseMemberEntity
import com.example.divido.feature.expenses.data.repository.ExpenseRepository
import com.example.divido.feature.groups.data.repository.GroupRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    groupId: Long,
    onAddExpenseClick: () -> Unit,
    onEditExpenseClick: (Long) -> Unit,
    onEditGroupClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as DividoApplication
    val expenseRepository = ExpenseRepository(application.database.expenseDao())
    val groupRepository = GroupRepository(application.database.groupDao())
    val cloudSyncRepository = CloudSyncRepository(
        application.database.groupDao(),
        application.database.expenseDao()
    )
    val currencyRepository = CurrencyRepository()
    val viewModel: ExpenseViewModel = viewModel(
        factory = ExpenseViewModel.Factory(
            expenseRepository,
            groupRepository,
            cloudSyncRepository,
            currencyRepository,
            groupId
        )
    )

    val expenses by viewModel.expenses.collectAsState()
    val group by viewModel.group.collectAsState()
    val members by viewModel.members.collectAsState()
    val expenseMembers by viewModel.allExpenseMembers.collectAsState()
    val currency = Currency.fromCode(group?.currency)

    val uploadResult by viewModel.uploadResult.collectAsState()
    val isUploading by viewModel.isUploading.collectAsState()

    var menuExpanded by remember { mutableStateOf(false) }

    // O povolenie notifikacii poziada raz.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* na vysledku nezalezi, vydavok sa ulozi tak ci tak */ }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = group?.name ?: stringResource(R.string.expenses_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more_options)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_group)) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onEditGroupClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.back_up_to_cloud)) },
                            leadingIcon = {
                                Icon(Icons.Default.CloudUpload, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                viewModel.backUpToCloud()
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpenseClick,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_expense)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (members.isNotEmpty() && expenses.isNotEmpty()) {
                BalanceSummaryCard(
                    members = members.map { it.id to it.name }.toMap(),
                    expenses = expenses,
                    expenseMembers = expenseMembers,
                    currency = currency,
                    groupMembers = members
                )
            }

            if (expenses.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_expenses_yet),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = stringResource(R.string.tap_to_add_expense),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        vertical = 16.dp
                    )
                ) {
                    items(expenses) { expense ->
                        ExpenseItem(
                            expense = expense,
                            payerName = members.find { it.id == expense.paidByMemberId }?.name
                                ?: stringResource(R.string.unknown),
                            splitRows = expenseMembers.filter { it.expenseId == expense.id },
                            currency = currency,
                            onEdit = { onEditExpenseClick(expense.id) },
                            onDelete = { viewModel.deleteExpense(expense) }
                        )
                    }
                }
            }
        }
    }

    // Dialog s vysledkom zalohy do cloudu

    if (isUploading || uploadResult != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUploadResult() },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissUploadResult() }) { Text(stringResource(R.string.ok)) }
            },
            title = { Text(stringResource(R.string.cloud_backup)) },
            text = {
                when (val result = uploadResult) {
                    null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.width(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.uploading_to_cloud))
                    }
                    is UploadResult.Success -> Text(
                        stringResource(R.string.backup_success, result.shareCode)
                    )
                    is UploadResult.Error ->
                        Text(stringResource(R.string.backup_failed, result.message))
                }
            }
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceSummaryCard(
    members: Map<Long, String>,
    expenses: List<ExpenseEntity>,
    expenseMembers: List<ExpenseMemberEntity>,
    currency: Currency,
    groupMembers: List<com.example.divido.feature.groups.data.local.GroupMemberEntity>
) {
    val balances = remember(expenses, expenseMembers, groupMembers) {
        ExpenseViewModel.computeBalances(groupMembers, expenses, expenseMembers)
    }
    val transfers = remember(balances) {
        ExpenseViewModel.computeTransfers(balances)
    }

    // false = zobrazit, kto dlhuje, true = zobrazit, komu sa dlhuje
    var showOwedView by remember { mutableStateOf(false) }
    var expandedMemberId by remember { mutableStateOf<Long?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.balances),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showOwedView,
                    onClick = { showOwedView = false; expandedMemberId = null },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(stringResource(R.string.owes)) }
                SegmentedButton(
                    selected = showOwedView,
                    onClick = { showOwedView = true; expandedMemberId = null },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(stringResource(R.string.is_owed)) }
            }

            Spacer(modifier = Modifier.height(12.dp))

            balances.sortedByDescending {
                if (showOwedView) it.net else -it.net
            }.forEach { balance ->
                // V "Owes", relevantna suma je 'kolko dlhuju' (-net ak je zaporna).
                // v "Is owed", relevantna suma je 'kolko maju dostat' (net ak je kladna).
                val amountToShow = if (showOwedView) {
                    if (balance.net > 0) balance.net else 0.0
                } else {
                    if (balance.net < 0) -balance.net else 0.0
                }

                // Relevantne platby kazdej osobe priradi podla toho, ci je zvoleny "Owes" alebo "Is owed"
                val relevant = if (showOwedView) {
                    transfers.filter { it.toId == balance.memberId }
                } else {
                    transfers.filter { it.fromId == balance.memberId }
                }

                val isExpandable = relevant.isNotEmpty()
                val isExpanded = expandedMemberId == balance.memberId

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isExpandable) {
                            expandedMemberId = if (isExpanded) null else balance.memberId
                        }
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = balance.memberName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (isExpandable) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess
                                    else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = formatAmount(amountToShow, currency),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (amountToShow > 0.0) {
                                if (showOwedView) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            } else MaterialTheme.colorScheme.outline
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                            relevant.forEach { t ->
                                val otherId = if (showOwedView) t.fromId else t.toId
                                val otherName = members[otherId] ?: stringResource(R.string.unknown)
                                val line = if (showOwedView) {
                                    stringResource(
                                        R.string.gets_from,
                                        formatAmount(t.amount, currency),
                                        otherName
                                    )
                                } else {
                                    stringResource(
                                        R.string.pays_to,
                                        formatAmount(t.amount, currency),
                                        otherName
                                    )
                                }
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseItem(
    expense: ExpenseEntity,
    payerName: String,
    splitRows: List<ExpenseMemberEntity>,
    currency: Currency,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = expense.description,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.paid_by_named, payerName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = if (expense.splitType == "EQUAL")
                                stringResource(R.string.split_equally)
                            else stringResource(R.string.split_unequally),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatAmount(expense.totalAmount, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess
                        else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) stringResource(R.string.collapse) else stringResource(R.string.expand)
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_expense),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                    Text(
                        text = stringResource(R.string.split_between),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (splitRows.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_split_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        splitRows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = row.memberName,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = formatAmount(row.amountOwed, currency),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.width(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.edit_this_expense))
                    }
                }
            }
        }
    }
}
