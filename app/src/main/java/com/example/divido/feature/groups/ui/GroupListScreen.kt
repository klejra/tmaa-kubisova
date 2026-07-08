package com.example.divido.feature.groups.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.divido.DividoApplication
import com.example.divido.R
import com.example.divido.core.cloud.CloudSyncRepository
import com.example.divido.core.cloud.RestoreResult
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.repository.GroupRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupListScreen(
    onGroupClick: (Long) -> Unit,
    onAddGroupClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as DividoApplication
    val repository = GroupRepository(application.database.groupDao())
    val cloudSyncRepository = CloudSyncRepository(
        application.database.groupDao(),
        application.database.expenseDao()
    )
    val viewModel: GroupViewModel = viewModel(
        factory = GroupViewModel.Factory(repository, cloudSyncRepository)
    )

    val groups by viewModel.groups.collectAsState()
    val restoreResult by viewModel.restoreResult.collectAsState()
    val isRestoring by viewModel.isRestoring.collectAsState()

    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreCode by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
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
                            text = { Text(stringResource(R.string.restore_from_cloud)) },
                            leadingIcon = {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                showRestoreDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings)) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onSettingsClick()
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddGroupClick,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_group)
                )
            }
        }
    ) { innerPadding ->
        if (groups.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Text(
                    text = stringResource(R.string.no_groups_yet),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = stringResource(R.string.tap_to_create_group),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    vertical = 16.dp
                )
            ) {
                items(groups) { group ->
                    GroupItem(
                        group = group,
                        onClick = { onGroupClick(group.id) },
                        onDelete = { viewModel.deleteGroup(group) }
                    )
                }
            }
        }
    }

    // Dialog: textove okno pre zdielaci kod na obnovu skupiny z cloudu.
    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            confirmButton = {
                TextButton(
                    enabled = restoreCode.isNotBlank() && !isRestoring,
                    onClick = {
                        viewModel.restoreFromCloud(restoreCode)
                        showRestoreDialog = false
                        restoreCode = ""
                    }
                ) { Text(stringResource(R.string.restore)) }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
            title = { Text(stringResource(R.string.restore_from_cloud)) },
            text = {
                Column {
                    Text(stringResource(R.string.restore_code_prompt))
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    OutlinedTextField(
                        value = restoreCode,
                        onValueChange = { restoreCode = it.uppercase() },
                        label = { Text(stringResource(R.string.share_code)) },
                        singleLine = true
                    )
                }
            }
        )
    }

    // Dialog: zobrazi priebeh/vysledok obnovy.
    if (isRestoring || restoreResult != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestoreResult() },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissRestoreResult() }) { Text(stringResource(R.string.ok)) }
            },
            title = { Text(stringResource(R.string.restore_from_cloud)) },
            text = {
                when (val result = restoreResult) {
                    null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.width(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.downloading_group))
                    }
                    is RestoreResult.Success ->
                        Text(stringResource(R.string.restore_success, result.groupName))
                    is RestoreResult.Error ->
                        Text(stringResource(R.string.restore_failed, result.message))
                }
            }
        )
    }
}

@Composable
fun GroupItem(
    group: GroupEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (group.description.isNotBlank()) {
                        Text(
                            text = group.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_group),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}