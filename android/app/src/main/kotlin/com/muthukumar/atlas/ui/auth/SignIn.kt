package com.muthukumar.atlas.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.muthukumar.atlas.Graph
import com.muthukumar.atlas.data.AuthError
import com.muthukumar.atlas.design.components.AtBanner
import com.muthukumar.atlas.design.components.AtBannerKind
import com.muthukumar.atlas.design.components.AtButton
import com.muthukumar.atlas.design.components.AtButtonKind
import com.muthukumar.atlas.design.components.AtIconButton
import com.muthukumar.atlas.design.components.AtTextField
import com.muthukumar.atlas.design.components.SurveyMark
import com.muthukumar.atlas.design.components.rememberAtHaptics
import com.muthukumar.atlas.design.icons.AtIcons
import com.muthukumar.atlas.design.theme.At
import kotlinx.coroutines.launch

private enum class AuthStep { SignIn, Create, Reset }

/** U1–U2: sign in (with create account and reset). Email + password only. */
@Composable
fun SignInScreen(model: Graph) {
    var step by remember { mutableStateOf(AuthStep.SignIn) }
    var email by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(At.colors.canvas).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(56.dp))
        SurveyMark(size = 44.dp)
        Spacer(Modifier.height(12.dp))
        Text("atlas", style = At.type.title2, color = At.colors.text)
        Text("A map of what you know.", style = At.type.callout, color = At.colors.textSecondary)
        Spacer(Modifier.height(40.dp))
        AnimatedContent(step, transitionSpec = {
            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
            (slideInHorizontally { it / 6 * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it / 6 * dir } + fadeOut())
        }, label = "auth", modifier = Modifier.widthIn(max = 420.dp)) { s ->
            when (s) {
                AuthStep.SignIn -> SignIn(model, email, { email = it }, { step = AuthStep.Create }, { step = AuthStep.Reset })
                AuthStep.Create -> Create(model, email, { email = it }) { step = AuthStep.SignIn }
                AuthStep.Reset -> Reset(model, email, { email = it }) { step = AuthStep.SignIn }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SignIn(model: Graph, email: String, onEmail: (String) -> Unit, onCreate: () -> Unit, onReset: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AuthError?>(null) }
    var show by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = rememberAtHaptics()
    val submit = {
        if (!busy) {
            busy = true; error = null
            scope.launch {
                try { model.auth.signIn(email, password) } catch (e: AuthError) { error = e; haptics.reject() } catch (e: Exception) { error = AuthError(e.message ?: "Couldn't sign in."); haptics.reject() }
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        error?.takeIf { it.field == AuthError.Field.None }?.let { AtBanner(it.message ?: "", kind = AtBannerKind.Danger, icon = AtIcons.TriangleAlert) }
        AtTextField(email, onEmail, label = "Email", placeholder = "you@example.com", keyboardType = KeyboardType.Email,
            error = error?.takeIf { it.field == AuthError.Field.Email }?.message)
        AtTextField(password, { password = it }, label = "Password", password = !show, imeAction = ImeAction.Go, onIme = submit,
            error = error?.takeIf { it.field == AuthError.Field.Password }?.message,
            trailing = { AtIconButton(if (show) AtIcons.EyeOff else AtIcons.Eye, if (show) "Hide password" else "Show password", { show = !show }) })
        AtButton("Sign in", submit, Modifier.fillMaxWidth(), loading = busy, enabled = email.isNotBlank() && password.isNotEmpty())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AtButton("Forgot password?", onReset, kind = AtButtonKind.Ghost, small = true)
            AtButton("Create account", onCreate, kind = AtButtonKind.Ghost, small = true)
        }
    }
}

@Composable
private fun Create(model: Graph, email: String, onEmail: (String) -> Unit, onBack: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AuthError?>(null) }
    val scope = rememberCoroutineScope()
    val haptics = rememberAtHaptics()
    val tooShort = password.isNotEmpty() && password.length < 8
    val submit = {
        if (!busy && password.length >= 8) {
            busy = true; error = null
            scope.launch {
                try { model.auth.createAccount(email, password) } catch (e: AuthError) { error = e; haptics.reject() } catch (e: Exception) { error = AuthError(e.message ?: "Couldn't create the account."); haptics.reject() }
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Create your account", style = At.type.title3, color = At.colors.text)
        error?.takeIf { it.field == AuthError.Field.None }?.let { AtBanner(it.message ?: "", kind = AtBannerKind.Danger, icon = AtIcons.TriangleAlert) }
        AtTextField(email, onEmail, label = "Email", placeholder = "you@example.com", keyboardType = KeyboardType.Email,
            error = error?.takeIf { it.field == AuthError.Field.Email }?.message)
        AtTextField(password, { password = it }, label = "Password", password = true, imeAction = ImeAction.Go, onIme = submit,
            help = "At least 8 characters", error = error?.takeIf { it.field == AuthError.Field.Password }?.message ?: if (tooShort) "At least 8 characters" else null)
        AtButton("Create account", submit, Modifier.fillMaxWidth(), loading = busy, enabled = email.isNotBlank() && password.length >= 8)
        AtButton("I already have an account", onBack, Modifier.fillMaxWidth(), kind = AtButtonKind.Ghost, small = true)
    }
}

@Composable
private fun Reset(model: Graph, email: String, onEmail: (String) -> Unit, onBack: () -> Unit) {
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Reset your password", style = At.type.title3, color = At.colors.text)
        Text("We'll email you a link to choose a new one.", style = At.type.callout, color = At.colors.textSecondary)
        if (sent) AtBanner("Check $email for the link. It can take a minute.", kind = AtBannerKind.Info, icon = AtIcons.Mail)
        AtTextField(email, onEmail, label = "Email", keyboardType = KeyboardType.Email, imeAction = ImeAction.Go, error = error)
        AtButton(if (sent) "Send again" else "Send link", {
            busy = true; error = null
            scope.launch {
                try { model.auth.sendReset(email); sent = true } catch (e: Exception) { error = e.message }
                busy = false
            }
        }, Modifier.fillMaxWidth(), loading = busy, enabled = email.isNotBlank())
        AtButton("Back to sign in", onBack, Modifier.fillMaxWidth(), kind = AtButtonKind.Ghost, small = true)
    }
}
