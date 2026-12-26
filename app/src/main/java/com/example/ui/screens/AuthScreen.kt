package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.local.NovaPreferences
import com.example.data.local.NovaSettingsState
import com.example.data.model.DeviceAccountRecord
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaAuthLocalization
import com.example.ui.components.NovaLanguagePickerBottomSheet
import com.example.ui.components.NovaLanguageSelectorPill
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.TelegramSky
import com.example.ui.theme.VkBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private enum class AuthTabMode(val labelRu: String) {
  GOOGLE("Google"),
  REGISTER("Регистрация"),
  ID_USER("ID-user"),
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onUnauthenticated()
    return
  }
  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
  scope.launch {
    try {
      val host = context.findActivity() ?: context
      val cred = withTimeoutOrNull(4_000L) {
        credentialManager.getCredential(host, request).credential
      }
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val hostActivity = context.findActivity()
  if (hostActivity == null) {
    onAuthError("Экран не готов для входа через Google")
    return
  }
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onAuthError("Конфигурация Google Sign-In не найдена")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(hostActivity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError("Неожиданный тип учётных данных")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "Ошибка входа через Google")
    }
  }
}

fun signOutUser(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        withTimeoutOrNull(800L) {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
  preferences: NovaPreferences,
  deviceAccounts: List<DeviceAccountRecord> = emptyList(),
  allowAutoSignIn: Boolean = false,
  onAuthSuccess: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onOpenFeatures: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  var selectedMode by remember { mutableStateOf(AuthTabMode.GOOGLE) }

  var regLogin by remember { mutableStateOf("") }
  var regPassword by remember { mutableStateOf("") }
  var regPasswordRepeat by remember { mutableStateOf("") }
  var showRegPassword by remember { mutableStateOf(false) }

  var idOrLoginInput by remember { mutableStateOf("") }
  var idPasswordInput by remember { mutableStateOf("") }
  var showIdPassword by remember { mutableStateOf(false) }

  var showPrivacyPolicySheet by remember { mutableStateOf(false) }
  var privacyPolicyAccepted by remember { mutableStateOf(false) }
  var showLanguageSheet by remember { mutableStateOf(false) }

  val settingsState by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = NovaSettingsState())
  val selectedLanguage = settingsState.appLanguage
  val authCopy = remember(selectedLanguage) { NovaAuthLocalization.forLanguage(selectedLanguage) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(allowAutoSignIn) {
    if (allowAutoSignIn) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = onAuthSuccess,
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  suspend fun clearFirebaseSessionForCleanSwitch() {
    withContext(NonCancellable) {
      if (Firebase.auth.currentUser != null) {
        Firebase.auth.signOut()
        withTimeoutOrNull(600L) {
          runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
          }
        }
      }
    }
  }

  fun launchGoogleAuthFlow() {
    isLoading = true
    errorMessage = null
    onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isLoading = false
        onAuthSuccess()
      },
      onAuthError = { msg ->
        isLoading = false
        errorMessage = msg
      },
      scope = scope,
      onAuthCancelled = { isLoading = false },
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        ),
      )
      .systemBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
          modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(listOf(VkBlue, TelegramSky)),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "Notechat",
            tint = Color.White,
            modifier = Modifier.size(38.dp),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Notechat",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = authCopy.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(12.dp))

        NovaLanguageSelectorPill(
          selectedLanguage = selectedLanguage,
          prefixLabel = authCopy.languageLabel,
          onClick = { showLanguageSheet = true },
          modifier = Modifier.testTag("auth_language_selector_button"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_mode_tabs"),
        ) {
          AuthTabMode.entries.forEachIndexed { index, mode ->
            val tabLabel = when (mode) {
              AuthTabMode.GOOGLE -> authCopy.googleTab
              AuthTabMode.REGISTER -> authCopy.registerTab
              AuthTabMode.ID_USER -> authCopy.idUserTab
            }
            SegmentedButton(
              selected = selectedMode == mode,
              onClick = {
                selectedMode = mode
                errorMessage = null
              },
              shape = SegmentedButtonDefaults.itemShape(index, AuthTabMode.entries.size),
              modifier = Modifier.testTag("auth_tab_${mode.name}"),
            ) {
              Text(
                text = tabLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          AnimatedContent(
            targetState = selectedMode,
            transitionSpec = {
              (fadeIn(tween(200, easing = NovaMotion.EmphasizedDecelerate)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = NovaMotion.EmphasizedDecelerate))) togetherWith
                fadeOut(tween(130, easing = NovaMotion.EmphasizedAccelerate))
            },
            label = "auth_card_content",
          ) { mode ->
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              when (mode) {
                AuthTabMode.GOOGLE -> {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = authCopy.googleHeading,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = authCopy.googleDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Button(
                    onClick = {
                      if (isLoading) return@Button
                      isLoading = true
                      errorMessage = null
                      scope.launch {
                        withContext(NonCancellable) {
                          preferences.markGoogleDirectAuthIntent()
                          clearFirebaseSessionForCleanSwitch()
                        }
                        launchGoogleAuthFlow()
                      }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(50.dp)
                      .testTag("google_sign_in_button"),
                  ) {
                    if (isLoading) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                      )
                    } else {
                      Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(authCopy.googleButton, style = MaterialTheme.typography.labelLarge)
                    }
                  }
                }

                AuthTabMode.REGISTER -> {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = authCopy.registerHeading,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = authCopy.registerDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedTextField(
                    value = regLogin,
                    onValueChange = {
                      regLogin = it.take(48)
                      errorMessage = null
                    },
                    label = { Text(authCopy.loginLabel) },
                    singleLine = true,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("auth_register_login_input"),
                  )
                  OutlinedTextField(
                    value = regPassword,
                    onValueChange = {
                      regPassword = it.take(64)
                      errorMessage = null
                    },
                    label = { Text(authCopy.passwordMinLabel) },
                    singleLine = true,
                    visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                      IconButton(onClick = { showRegPassword = !showRegPassword }) {
                        Icon(
                          imageVector = if (showRegPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                          contentDescription = "Показать пароль",
                        )
                      }
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("auth_register_password_input"),
                  )
                  OutlinedTextField(
                    value = regPasswordRepeat,
                    onValueChange = {
                      regPasswordRepeat = it.take(64)
                      errorMessage = null
                    },
                    label = { Text(authCopy.repeatPasswordLabel) },
                    singleLine = true,
                    visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("auth_register_password_repeat_input"),
                  )
                  Button(
                    onClick = {
                      if (isLoading) return@Button
                      val cleanLogin = regLogin.trim()
                      when {
                        cleanLogin.length < 3 -> errorMessage = "Логин должен содержать минимум 3 символа"
                        regPassword.length < 4 -> errorMessage = "Пароль должен содержать минимум 4 символа"
                        regPassword != regPasswordRepeat -> errorMessage = "Пароли не совпадают"
                        else -> {
                          isLoading = true
                          errorMessage = null
                          scope.launch {
                            runCatching {
                              withContext(NonCancellable) {
                                clearFirebaseSessionForCleanSwitch()
                                preferences.registerLocalAccount(cleanLogin, regPassword)
                              }
                            }.onSuccess {
                              isLoading = false
                              onAuthSuccess()
                            }.onFailure { err ->
                              isLoading = false
                              errorMessage = err.localizedMessage ?: "Не удалось создать аккаунт"
                            }
                          }
                        }
                      }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(50.dp)
                      .testTag("auth_register_submit_button"),
                  ) {
                    if (isLoading) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                      )
                    } else {
                      Text(authCopy.registerButton, style = MaterialTheme.typography.labelLarge)
                    }
                  }
                }

                AuthTabMode.ID_USER -> {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Badge, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = authCopy.idHeading,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = authCopy.idDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedTextField(
                    value = idOrLoginInput,
                    onValueChange = {
                      idOrLoginInput = it.take(48)
                      errorMessage = null
                    },
                    label = { Text(authCopy.idInputLabel) },
                    placeholder = { Text(authCopy.idInputPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("auth_id_user_input"),
                  )
                  OutlinedTextField(
                    value = idPasswordInput,
                    onValueChange = {
                      idPasswordInput = it.take(64)
                      errorMessage = null
                    },
                    label = { Text(authCopy.passwordLabel) },
                    singleLine = true,
                    visualTransformation = if (showIdPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                      IconButton(onClick = { showIdPassword = !showIdPassword }) {
                        Icon(
                          imageVector = if (showIdPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                          contentDescription = "Показать пароль",
                        )
                      }
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("auth_id_user_password_input"),
                  )
                  Button(
                    onClick = {
                      if (isLoading) return@Button
                      isLoading = true
                      errorMessage = null
                      scope.launch {
                        val matched = runCatching {
                          preferences.verifyIdUserCredentials(idOrLoginInput, idPasswordInput)
                        }.getOrNull()
                        when {
                          matched == null -> {
                            isLoading = false
                            errorMessage = "Неверный ID-user / логин или пароль для этого устройства"
                          }
                          !matched.googleEmailBound || matched.uid.startsWith("local_") -> {
                            withContext(NonCancellable) {
                              clearFirebaseSessionForCleanSwitch()
                              preferences.activateLocalAccount(matched.uid)
                            }
                            isLoading = false
                            onAuthSuccess()
                          }
                          Firebase.auth.currentUser?.uid == matched.uid -> {
                            preferences.clearActiveLocalUid()
                            isLoading = false
                            onAuthSuccess()
                          }
                          else -> {
                            withContext(NonCancellable) {
                              preferences.markGoogleDirectAuthIntent()
                              clearFirebaseSessionForCleanSwitch()
                            }
                            launchGoogleAuthFlow()
                          }
                        }
                      }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(50.dp)
                      .testTag("auth_id_user_submit_button"),
                  ) {
                    if (isLoading) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                      )
                    } else {
                      Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(authCopy.idSignInButton, style = MaterialTheme.typography.labelLarge)
                    }
                  }
                }
              }

              errorMessage?.let { msg ->
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            }
          }
        }

        if (deviceAccounts.isNotEmpty()) {
          Spacer(modifier = Modifier.height(14.dp))
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "${authCopy.savedAccountsTitlePrefix} (${deviceAccounts.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
              deviceAccounts.forEach { acc ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isLoading) {
                      if (acc.passwordHash.isNotBlank()) {
                        selectedMode = AuthTabMode.ID_USER
                        idOrLoginInput = acc.novaId.ifBlank { acc.login }
                        idPasswordInput = ""
                        errorMessage = null
                      } else if (!acc.googleEmailBound || acc.uid.startsWith("local_")) {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                          withContext(NonCancellable) {
                            clearFirebaseSessionForCleanSwitch()
                            preferences.activateLocalAccount(acc.uid)
                          }
                          isLoading = false
                          onAuthSuccess()
                        }
                      } else if (Firebase.auth.currentUser?.uid == acc.uid) {
                        scope.launch {
                          preferences.clearActiveLocalUid()
                          onAuthSuccess()
                        }
                      } else {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                          withContext(NonCancellable) {
                            preferences.markGoogleDirectAuthIntent()
                            clearFirebaseSessionForCleanSwitch()
                          }
                          launchGoogleAuthFlow()
                        }
                      }
                    }
                    .testTag("saved_device_account_${acc.uid}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = acc.displayName.ifBlank { acc.login.ifBlank { acc.novaId } },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = buildString {
                          if (acc.novaId.isNotBlank()) append(acc.novaId)
                          if (acc.login.isNotBlank()) append(" • @${acc.login}")
                          if (acc.googleEmail.isNotBlank()) append(" • ${acc.googleEmail}")
                        }.ifBlank { acc.uid.take(10) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (acc.googleEmailBound) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Google привязан",
                        tint = NovaCyan,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
          onClick = { showPrivacyPolicySheet = true },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_privacy_policy_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PrivacyTip,
            contentDescription = null,
            tint = if (privacyPolicyAccepted) NovaCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (privacyPolicyAccepted) {
              "${authCopy.privacyPolicyLabel} ✓"
            } else {
              authCopy.privacyPolicyLabel
            },
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
      }
  }

  if (showLanguageSheet) {
    NovaLanguagePickerBottomSheet(
      title = authCopy.languagePickerTitle,
      subtitle = "Выбранный язык сохранится для входа, перевода сообщений и расшифровки голоса",
      selectedLanguage = selectedLanguage,
      onSelectLanguage = { lang ->
        scope.launch {
          preferences.setAppLanguage(lang, syncTranslationAndVoice = true)
        }
      },
      onDismiss = { showLanguageSheet = false },
    )
  }

  if (showPrivacyPolicySheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showPrivacyPolicySheet = false },
      sheetState = sheetState,
      modifier = Modifier.testTag("privacy_policy_sheet"),
    ) {
      NovaPrivacyPolicySheetContent(
        onAccept = {
          privacyPolicyAccepted = true
          showPrivacyPolicySheet = false
        },
        onClose = { showPrivacyPolicySheet = false },
      )
    }
  }
}

@Composable
private fun NovaPrivacyPolicySheetContent(
  onAccept: () -> Unit,
  onClose: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 8.dp),
  ) {
    Text(
      text = "ПОЛИТИКА КОНФИДЕНЦИАЛЬНОСТИ",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "мессенджера «Notechat» (далее — «Сервис»)\nООО «ЗАВКОНГРУП» (ZAVQONGroup), ОГРН/ИНН указываются при регистрации, далее — «Компания».\nРедакция от 3 декабря 2026 года.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(10.dp))
    HorizontalDivider()
    Column(
      modifier = Modifier
        .weight(1f, fill = false)
        .height(380.dp)
        .verticalScroll(rememberScrollState())
        .padding(vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      NOVA_PRIVACY_POLICY_SECTIONS.forEach { (heading, body) ->
        Text(
          text = heading,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
    HorizontalDivider()
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onClose,
        modifier = Modifier
          .weight(0.42f)
          .height(48.dp),
      ) {
        Text("Закрыть")
      }
      Button(
        onClick = onAccept,
        modifier = Modifier
          .weight(0.58f)
          .height(48.dp)
          .testTag("privacy_policy_accept_button"),
      ) {
        Text("Принять")
      }
    }
  }
}

private val NOVA_PRIVACY_POLICY_SECTIONS = listOf(
  "1. Общие положения" to
    "1.1. Настоящая Политика определяет порядок обработки и защиты персональных данных пользователей мессенджера «Notechat» (приложения для Android и iOS, веб-версии, клиентские программы) в соответствии с Федеральным законом от 27.07.2006 № 152-ФЗ «О персональных данных» и иными нормативными актами Российской Федерации.\n" +
    "1.2. Оператором персональных данных является компания: ZAVQONGroup (ООО «ЗАВКОНГРУП»), юридический адрес — уточняется при регистрации.\n" +
    "1.3. Использование Сервиса означает согласие пользователя с настоящей Политикой. Если пользователь не согласен с её условиями, он обязан прекратить использование Сервиса и удалить учётную запись.\n" +
    "1.4. Договор с пользователем, включая настоящую Политику, вступает в силу с момента регистрации учётной записи и действует бессрочно.",
  "2. Какие данные обрабатываются" to
    "2.1. Данные, которые вы предоставляете при регистрации:\n" +
    "• номер телефона;\n" +
    "• имя и фамилия, никнейм (по желанию);\n" +
    "• фотография профиля, статус, дата рождения (по желанию);\n" +
    "• электронная почта (для восстановления доступа — по желанию).\n\n" +
    "2.2. Данные о том, что происходит при использовании Сервиса:\n" +
    "• содержание переписки (текстовые сообщения, файлы, голосовые сообщения, стикеры);\n" +
    "• данные аудио- и видеозвонков;\n" +
    "• метаданные: время отправки и доставки сообщений, статус «прочитано», список контактов, участники групповых чатов;\n" +
    "• технические данные: IP-адрес, идентификаторы устройства (IDFA, рекламный идентификатор, IMEI, уникальный идентификатор приложения), тип устройства и версия ОС, модель устройства, язык;\n" +
    "• данные об использовании: время сеансов, действия в интерфейсе, сведения об ошибках и сбоях (логи).\n\n" +
    "2.3. Данные из телефонной книги. Сервис может запросить доступ к контактам для поиска знакомых. Обработка осуществляется только после отдельного согласия пользователя. Данные передаются в хешированном (обезличенном) виде и используются исключительно для сопоставления с учётными записями пользователей Сервиса. Отказ от доступа не ограничивает базовые функции мессенджера.\n" +
    "2.4. Использование платёжных систем. При оплате платных функций Сервис не получает и не хранит реквизиты банковских карт: обработка выполняется платёжными провайдерами, Компании передаётся только результат платежа (успешно/неуспешно) и идентификатор пользователя.\n" +
    "2.5. Компания не обрабатывает биометрические персональные данные и специальные категории личных данных (сведения о расовой и национальной принадлежности, политических взглядах, убеждениях, состоянии здоровья), если пользователь добровольно не передаёт такие данные в открытый доступ.",
  "3. Цели обработки" to
    "Компания обрабатывает персональные данные для:\n" +
    "• регистрации, аутентификации и управления учётной записью пользователя;\n" +
    "• доставки сообщений, звонков и уведомлений;\n" +
    "• обеспечения безопасности: борьбы со спамом, мошенничеством, рассылкой запрещённого контента, автоматизированным анализом попыток несанкционированного взлома;\n" +
    "• исполнения договора с пользователем (оказания услуг Сервиса);\n" +
    "• ответов на обращения в службу поддержки;\n" +
    "• улучшения работы Сервиса, статистики и аналитики (по агрегированным и обезличенным данным);\n" +
    "• информирования об изменениях Сервиса и, при отдельном согласии, о новых функциях и акциях.",
  "4. Правовые основания обработки" to
    "4.1. Обработка осуществляется на основании:\n" +
    "• согласия пользователя (п. 1 ч. 1 ст. 6 152-ФЗ), полученного при регистрации и при подключении отдельных функций (доступ к контактам, уведомлениям, геолокации);\n" +
    "• исполнения договора, стороной которого является пользователь (п. 5 ч. 1 ст. 6 152-ФЗ);\n" +
    "• законных интересов Компании (п. 7 ч. 1 ст. 6 152-ФЗ) — обеспечения безопасности Сервиса и защиты от мошенничества;\n" +
    "• требований законодательства РФ (в том числе ФЗ «О связи», ФЗ «Об информации, информационных технологиях и о защите информации»).",
  "5. Сроки и условия хранения данных" to
    "5.1. Данные учётной записи хранятся до момента удаления учётной записи пользователем.\n" +
    "5.2. Содержимое переписки хранится в зашифрованном виде на серверах в объёме и сроках, заданных настройками пользователя (для обычных чатов), либо до самостоятельного удаления пользователем. Секретные чаты (если функция предусмотрена) не остаются на серверах после доставки и удаления.\n" +
    "5.3. Метаданные сообщений и логи хранятся не более 12 месяцев, если иной срок не установлен законом или не требуется для целей безопасности и расследования инцидентов.\n" +
    "5.4. После удаления учётной записи персональные данные удаляются или обезличиваются в течение 30 календарных дней, за исключением данных, срок хранения которых установлен законодательством РФ.",
  "6. Шифрование и защита переписки" to
    "6.1. Содержимое переписки, файлы и звонки передаются по каналам связи в зашифрованном виде (TLS не ниже 1.2) и сохраняются на серверах в зашифрованном виде.\n" +
    "6.2. Компания не предоставляет третьим лицам доступ к содержанию переписки, за исключением случаев, предусмотренных законом (например, по мотивированному запросу уполномоченных государственных органов в порядке, установленном законодательством РФ).\n" +
    "6.3. Компания не создаёт дубликаты переписок в открытом виде и не использует их содержание для показа рекламы.",
  "7. Передача данных третьим лицам" to
    "7.1. Компания не предоставляет и не передаёт персональные данные третьим лицам в маркетинговых целях.\n" +
    "7.2. Компания передаёт данные исключительно:\n" +
    "• подрядчикам (обработчикам) — провайдерам хостинга, дата-центров, платёжным системам, аналитическим сервисам — строго в объёме, необходимом для работы Сервиса, на основании договоров, обязывающих их соблюдать конфиденциальность;\n" +
    "• государственным органам — в случаях и порядке, прямо предусмотренных законодательством РФ;\n" +
    "• иным пользователям — только те данные, которые вы сами добавили в открытый профиль, а также данные, необходимые для доставки сообщений (например, имя отправителя).\n" +
    "7.3. При трансграничной передаче данных (если применимо) Компания обеспечивает надлежащую защиту в стране получателя в соответствии со ст. 12 152-ФЗ.",
  "8. Cookie и аналитика" to
    "8.1. Веб-версия Сервиса использует cookie-файлы для аутентификации сеансов и технической статистики.\n" +
    "8.2. Аналитические системы (например, встроенная статистика сбоев) работают на обезличенных данных. Пользователь может отключить передачу аналитических данных в настройках Сервиса.",
  "9. Права пользователя" to
    "Пользователь имеет право:\n" +
    "• получать информацию об обработке своих персональных данных;\n" +
    "• требовать уточнения, блокировки или уничтожения данных, если они неполны, устарели, неточны или получены неправомерно;\n" +
    "• отозвать согласие на обработку (включая доступ к контактам и рассылки) в любой момент через настройки Сервиса или по адресу поддержки;\n" +
    "• удалить учётную запись вместе со всеми персональными данными через настройки профиля;\n" +
    "• обжаловать действия оператора в Роскомнадзоре или в судебном порядке.\n\n" +
    "9.1. Запросы направляются по адресу поддержки или по юридическому адресу Компании. Срок ответа — не более 10 рабочих дней.",
  "10. Обработка данных несовершеннолетних" to
    "10.1. Сервис не предназначен для самостоятельного использования лицами младше 14 лет. Регистрация пользователей младше 14 лет осуществляется с участием родителей или иных законных представителей.\n" +
    "10.2. Если Компания узнает, что персональные данные ребёнка младше 14 лет получены без согласия законного представителя, такие данные незамедлительно удаляются.",
  "11. Изменения политики" to
    "11.1. Компания вправе вносить изменения в настоящую Политику. Новая редакция публикуется в приложении и на сайте не позднее чем за 7 дней до вступления изменений в силу.\n" +
    "11.2. Существенные изменения (новые цели обработки, новые категории данных) дополнительно доводятся до пользователей через Сервис. Продолжение использования Сервиса после вступления изменений в силу означает согласие с новой редакцией.",
  "12. Реквизиты и контакты" to
    "Оператор персональных данных: ZAVQONGroup (ООО «ЗАВКОНГРУП»).\n" +
    "Адрес: г. Волгоград, РФ.\n" +
    "Email: artemyon2@gmail.com.",
)
