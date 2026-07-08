package com.example.divido.feature.groups.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.stringResource
import com.example.divido.DividoApplication
import com.example.divido.R
import com.example.divido.core.Currency
import com.example.divido.feature.groups.data.local.GroupMemberEntity
import com.example.divido.feature.groups.data.repository.GroupRepository

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditGroupScreen(
    groupId: Long,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as DividoApplication
    val repository = GroupRepository(
        application.database.groupDao(),
        application.database.expenseDao()
    )
    val viewModel: EditGroupViewModel = viewModel(
        factory = EditGroupViewModel.Factory(repository, groupId)
    )

    val group by viewModel.group.collectAsState()
    val members by viewModel.members.collectAsState()
    val isChangingCurrency by viewModel.isChangingCurrency.collectAsState()
    val message by viewModel.message.collectAsState()

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var newMemberName by remember { mutableStateOf("") }
    var memberToRemove by remember { mutableStateOf<GroupMemberEntity?>(null) }

    // Predvyplni textove polia ked sa skupina nacita.
    LaunchedEffect(group?.id) {
        group?.let {
            name = it.name
            description = it.description
        }
    }

    val currency = Currency.fromCode(group?.currency)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_group_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Nazov a popis ---
            Text(
                text = stringResource(R.string.group_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.group_name_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.description_optional)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            HorizontalDivider()

            // --- Clenovia ---
            Text(
                text = stringResource(R.string.members),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            members.forEach { member ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(member.name, style = MaterialTheme.typography.bodyLarge)
                    IconButton(onClick = { memberToRemove = member }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.remove_member_title, member.name),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newMemberName,
                    onValueChange = { newMemberName = it },
                    label = { Text(stringResource(R.string.add_a_person)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        viewModel.addMember(newMemberName)
                        newMemberName = ""
                    },
                    enabled = newMemberName.isNotBlank()
                ) { Text(stringResource(R.string.add)) }
            }

            HorizontalDivider()

            // --- Mena ---
            Text(
                text = stringResource(R.string.currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.currency_switch_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Currency.entries.forEach { c ->
                    FilterChip(
                        selected = currency == c,
                        onClick = {
                            if (currency != c) viewModel.changeCurrency(c)
                        },
                        label = { Text(c.label) },
                        enabled = !isChangingCurrency
                    )
                }
            }
            if (isChangingCurrency) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.converting_amounts))
                }
            }

            HorizontalDivider()

            // Ulozi nazov/popis a vrati sa spat do skupiny.
            Button(
                onClick = {
                    viewModel.saveDetails(name, description)
                    onBackClick()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(stringResource(R.string.save_and_exit), style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Potvrdenie odstranenie clena.
    memberToRemove?.let { member ->
        AlertDialog(
            onDismissRequest = { memberToRemove = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeMember(member)
                    memberToRemove = null
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = {
                TextButton(onClick = { memberToRemove = null }) { Text(stringResource(R.string.cancel)) }
            },
            title = { Text(stringResource(R.string.remove_member_title, member.name)) },
            text = {
                Text(stringResource(R.string.remove_member_message, member.name))
            }
        )
    }

    // Vysledna sprava po zmene meny.
    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissMessage() },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissMessage() }) { Text(stringResource(R.string.ok)) }
            },
            title = { Text(stringResource(R.string.currency_changed_title)) },
            text = { Text(msg) }
        )
    }
}
