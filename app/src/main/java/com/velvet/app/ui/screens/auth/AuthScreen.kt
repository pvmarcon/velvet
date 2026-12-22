package com.velvet.app.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.data.local.ServerAccountEntity
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetTextField
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class AuthStep { SERVER, LOGIN, QUICK_CONNECT }

@Composable
fun AuthScreen(
    jellyfinRepository: JellyfinRepository,
    onAuthenticated: () -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val savedAccounts by jellyfinRepository.savedAccountsFlow.collectAsState(initial = emptyList())

    var step by remember { mutableStateOf(AuthStep.SERVER) }
    var serverUrl by remember { mutableStateOf("") }
    var serverName by remember { mutableStateOf("") }
    var serverVersion by remember { mutableStateOf("") }
    var quickConnectAvailable by remember { mutableStateOf(false) }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var quickConnectCode by remember { mutableStateOf("") }
    var quickConnectJob by remember { mutableStateOf<Job?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { quickConnectJob?.cancel() }
    }

    fun connectServer() {
        scope.launch {
            isLoading = true
            errorMessage = null
            jellyfinRepository.pingServer(serverUrl)
                .onSuccess { (normalized, info) ->
                    serverUrl = normalized
                    serverName = info.serverName
                    serverVersion = info.version
                    quickConnectAvailable = jellyfinRepository.isQuickConnectEnabled(normalized)
                    step = AuthStep.LOGIN
                }
                .onFailure {
                    errorMessage = it.message ?: "Não foi possível conectar ao servidor Jellyfin"
                }
            isLoading = false
        }
    }

    fun performLogin() {
        scope.launch {
            isLoading = true
            errorMessage = null
            jellyfinRepository.login(serverUrl, serverName, username, password)
                .onSuccess { onAuthenticated() }
                .onFailure {
                    errorMessage = "Usuário ou senha inválidos (${it.message ?: "erro de conexão"})"
                }
            isLoading = false
        }
    }

    fun startQuickConnect() {
        quickConnectJob?.cancel()
        scope.launch {
            isLoading = true
            errorMessage = null
            jellyfinRepository.initiateQuickConnect(serverUrl)
                .onSuccess { result ->
                    quickConnectCode = result.code
                    step = AuthStep.QUICK_CONNECT
                    quickConnectJob = scope.launch {
                        while (isActive) {
                            delay(2800)
                            val poll = jellyfinRepository.pollQuickConnect(serverUrl, result.secret).getOrNull()
                            if (poll?.authenticated == true) {
                                jellyfinRepository.completeQuickConnect(serverUrl, serverName, result.secret)
                                    .onSuccess { onAuthenticated() }
                                    .onFailure { errorMessage = it.message }
                                break
                            }
                        }
                    }
                }
                .onFailure {
                    errorMessage = "Quick Connect indisponível neste servidor"
                }
            isLoading = false
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.08f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                VelvetWordmark(emblemSize = 36.dp, fontSize = 24.sp, animatedGlow = false)

                Text(
                    text = when (step) {
                        AuthStep.SERVER -> "Conecte seu servidor Jellyfin"
                        AuthStep.LOGIN -> "Entrar em $serverName"
                        AuthStep.QUICK_CONNECT -> "Quick Connect"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    strong = true,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "authStep",
                    ) { currentStep ->
                        when (currentStep) {
                            AuthStep.SERVER -> {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "Compatível com Jellyfin 10.9, 10.10 e 10.11+ via HTTP local ou HTTPS.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                    VelvetTextField(
                                        value = serverUrl,
                                        onValueChange = { serverUrl = it },
                                        label = "Endereço do Servidor",
                                        placeholder = "https://jellyfin.seudominio.com ou 192.168.1.10:8096",
                                        leadingIcon = Icons.Rounded.Dns,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Uri,
                                            imeAction = ImeAction.Go,
                                        ),
                                        keyboardActions = KeyboardActions(onGo = { connectServer() }),
                                    )
                                    if (errorMessage != null) {
                                        Text(
                                            text = errorMessage!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.badgeError,
                                        )
                                    }
                                    VelvetPrimaryButton(
                                        text = if (isLoading) "Conectando..." else "Continuar",
                                        onClick = { connectServer() },
                                        enabled = !isLoading && serverUrl.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            AuthStep.LOGIN -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        IconButton(onClick = {
                                            errorMessage = null
                                            step = AuthStep.SERVER
                                        }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Voltar",
                                                tint = palette.textPrimary,
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = serverName.ifBlank { "Jellyfin" },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(serverUrl)
                                                    if (serverVersion.isNotBlank()) append(" • v$serverVersion")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }

                                    VelvetTextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = "Usuário",
                                        leadingIcon = Icons.Rounded.Person,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    )
                                    VelvetTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = "Senha",
                                        leadingIcon = Icons.Rounded.Lock,
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(
                                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Alternar senha",
                                                    tint = palette.textSecondary,
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done,
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { performLogin() }),
                                    )

                                    if (errorMessage != null) {
                                        Text(
                                            text = errorMessage!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.badgeError,
                                        )
                                    }

                                    VelvetPrimaryButton(
                                        text = if (isLoading) "Entrando..." else "Entrar",
                                        icon = Icons.Rounded.Key,
                                        onClick = { performLogin() },
                                        enabled = !isLoading && username.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    if (quickConnectAvailable) {
                                        VelvetGlassButton(
                                            text = "Entrar com Quick Connect",
                                            icon = Icons.Rounded.QrCode2,
                                            onClick = { startQuickConnect() },
                                            accentTint = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            AuthStep.QUICK_CONNECT -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Text(
                                        text = "Abra o Jellyfin em outro dispositivo autenticado e insira o código abaixo em Quick Connect:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF121216))
                                            .border(0.75.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 24.dp, vertical = 14.dp),
                                    ) {
                                        Text(
                                            text = quickConnectCode.chunked(3).joinToString(" "),
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 6.sp,
                                            color = palette.textPrimary,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.accentSoft,
                                        )
                                        Text(
                                            text = "Aguardando aprovação...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    VelvetGlassButton(
                                        text = "Cancelar",
                                        onClick = {
                                            quickConnectJob?.cancel()
                                            step = AuthStep.LOGIN
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                if (savedAccounts.isNotEmpty() && step == AuthStep.SERVER) {
                    SavedAccountsSection(
                        accounts = savedAccounts,
                        onSelect = { account ->
                            scope.launch {
                                jellyfinRepository.switchAccount(account)
                                onAuthenticated()
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SavedAccountsSection(
    accounts: List<ServerAccountEntity>,
    onSelect: (ServerAccountEntity) -> Unit,
) {
    val palette = VelvetColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "CONTAS SALVAS",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
        )
        accounts.forEach { account ->
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusable()
                    .clickable { onSelect(account) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "${account.username} • ${account.serverName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = account.serverUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                    Text(
                        text = "Entrar",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentSoft,
                    )
                }
            }
        }
    }
}
