package com.example.marscolonymanager.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.marscolonymanager.model.AccountAccess
import com.example.marscolonymanager.viewmodel.AccountViewModel
import com.example.marscolonymanager.viewmodel.MarsArchiveViewModel
import com.example.marscolonymanager.viewmodel.NotebookViewModel

@Composable
internal fun AccountRoute(
    model: AccountViewModel,
    access: AccountAccess,
    onNotebook: () -> Unit,
    onGuest: () -> Unit
) {
    when (access) {
        AccountAccess.Restoring -> AccountLoading()
        AccountAccess.Guest -> {
            val form by model.form.collectAsStateWithLifecycle()
            val focus = LocalFocusManager.current
            AccountFormScreen(
                state = form,
                onName = model::setName,
                onEmail = model::setEmail,
                onPassword = model::setPassword,
                onSubmit = { focus.clearFocus(); model.submit() },
                onSwitch = { model.changeMode(!form.creating) },
                onGuest = onGuest
            )
        }
        is AccountAccess.SignedIn -> {
            val profile by model.profile.collectAsStateWithLifecycle()
            LaunchedEffect(access.userId) { model.loadProfile() }
            AccountProfileScreen(
                state = if (profile.profile?.id == null || profile.profile?.id == access.userId) profile
                    else profile.copy(profile = null, loading = true),
                onReload = model::loadProfile,
                onNotebook = onNotebook,
                onSignOut = model::signOut
            )
        }
    }
}

@Composable
internal fun MarsArchiveRoute(
    model: MarsArchiveViewModel,
    notebook: NotebookViewModel,
    access: AccountAccess,
    onOpenPhoto: (String) -> Unit,
    onNotebook: () -> Unit
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val notes by notebook.uiState.collectAsStateWithLifecycle()
    val busy by notebook.busy.collectAsStateWithLifecycle()
    val userId = (access as? AccountAccess.SignedIn)?.userId
    val savedIds = if (userId != null && notes.notebook.userId == userId) {
        notes.notebook.notes.map { it.photo.id }.toSet()
    } else emptySet()

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { model.refresh() }
    MarsArchiveScreen(
        state = state,
        signedIn = userId != null,
        savedPhotoIds = savedIds,
        notebookBusy = busy,
        onRefresh = {
            val prefs = context.getSharedPreferences("archive_alerts", Context.MODE_PRIVATE)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("requested", false)
            ) {
                prefs.edit().putBoolean("requested", true).apply()
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                model.refresh()
            }
        },
        onOpenPhoto = onOpenPhoto,
        onNotebook = onNotebook,
        onSave = notebook::save
    )
}

@Composable
internal fun FieldNotebookRoute(
    model: NotebookViewModel,
    access: AccountAccess,
    onAccount: () -> Unit,
    onArchive: () -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    when (access) {
        AccountAccess.Restoring -> AccountLoading()
        AccountAccess.Guest -> Box(Modifier.padding(20.dp)) { NotebookSignInRequired(onAccount) }
        is AccountAccess.SignedIn -> {
            val state by model.uiState.collectAsStateWithLifecycle()
            val busy by model.busy.collectAsStateWithLifecycle()
            FieldNotebookScreen(
                userId = access.userId,
                state = state,
                busy = busy,
                onArchive = onArchive,
                onOpenPhoto = onOpenPhoto,
                onRetry = model::retry,
                onUpdate = model::update,
                onRemove = model::remove
            )
        }
    }
}
