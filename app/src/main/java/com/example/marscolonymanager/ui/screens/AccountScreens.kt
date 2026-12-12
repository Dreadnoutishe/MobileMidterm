package com.example.marscolonymanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.marscolonymanager.ui.components.ColonyPanel
import com.example.marscolonymanager.ui.components.SectionLabel
import com.example.marscolonymanager.ui.theme.CriticalColor
import com.example.marscolonymanager.ui.theme.FoodColor
import com.example.marscolonymanager.ui.theme.TextSecondary
import com.example.marscolonymanager.viewmodel.AccountFormState
import com.example.marscolonymanager.viewmodel.AccountProfileState
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun AccountFormScreen(
    state: AccountFormState,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSubmit: () -> Unit,
    onSwitch: () -> Unit,
    onGuest: () -> Unit
) {
    AccountContent {
        ColonyPanel(Modifier.fillMaxWidth()) {
            Text(
                if (state.creating) "Create your account" else "Sign in",
                style = MaterialTheme.typography.headlineMedium
            )
            Text("Save panoramas and field notes for your next mission.",
                style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (state.creating) {
                OutlinedTextField(
                    value = state.name, onValueChange = onName, label = { Text("Call sign") },
                    enabled = !state.submitting, isError = state.nameError != null,
                    supportingText = state.nameError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = state.email, onValueChange = onEmail, label = { Text("Email") },
                enabled = !state.submitting, isError = state.emailError != null,
                supportingText = state.emailError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.password, onValueChange = onPassword, label = { Text("Password") },
                enabled = !state.submitting, isError = state.passwordError != null,
                supportingText = state.passwordError?.let { { Text(it) } }
                    ?: if (state.creating) { { Text("At least 8 characters") } } else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            state.requestError?.let { Text(it, color = CriticalColor) }
            state.notice?.let { Text(it, color = FoodColor) }
            if (state.submitting) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(onClick = onSubmit, enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) {
                Text(when {
                    state.submitting -> if (state.creating) "Creating account…" else "Signing in…"
                    state.creating -> "Create account"
                    else -> "Sign in"
                })
            }
            TextButton(onClick = onSwitch, enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.creating) "I already have an account" else "Create an account")
            }
        }
        OutlinedButton(onClick = onGuest, enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) {
            Text("Continue as guest")
        }
    }
}

@Composable
internal fun AccountProfileScreen(
    state: AccountProfileState,
    onReload: () -> Unit,
    onNotebook: () -> Unit,
    onSignOut: () -> Unit
) {
    AccountContent {
        ColonyPanel(Modifier.fillMaxWidth()) {
            SectionLabel("Signed in", FoodColor)
            state.profile?.let { profile ->
                Text(profile.callSign, style = MaterialTheme.typography.headlineSmall)
                Text(profile.email, color = TextSecondary)
                val joined = profile.joinedAt.atZone(ZoneId.systemDefault()).toLocalDate()
                Text("Member since ${joined.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}",
                    style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            if (state.loading) {
                Text("Loading your profile…")
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            state.error?.let {
                Text(it, color = CriticalColor)
                OutlinedButton(onClick = onReload, enabled = !state.signingOut) { Text("Try again") }
            }
        }
        Button(onClick = onNotebook, enabled = !state.signingOut, modifier = Modifier.fillMaxWidth()) {
            Text("Open Field Notebook")
        }
        OutlinedButton(onClick = onSignOut, enabled = !state.signingOut, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.signingOut) "Signing out…" else "Sign out")
        }
    }
}

@Composable
internal fun AccountLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun AccountContent(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}
