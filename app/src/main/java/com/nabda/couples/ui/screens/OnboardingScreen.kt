package com.nabda.couples.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaLogoBadge
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.BlushTint
import com.nabda.couples.ui.theme.InkPrimary
import com.nabda.couples.ui.theme.InkSecondary
import com.nabda.couples.ui.theme.OfflineCoral
import com.nabda.couples.ui.theme.PureCard
import com.nabda.couples.ui.theme.RoseBorder
import com.nabda.couples.ui.theme.RosePrimary

/**
 * 3-Step Onboarding Wizard matching Image 1 of 7:
 * Step 0: Language & Dialect vertical radio list
 * Step 1: Identity (Avatar/Emoji + First Name + Nickname)
 * Step 2: Mandatory 6-Digit Pairing (Create room OR enter partner's 6-digit code)
 */
@Composable
fun OnboardingScreen(
    selectedLanguage: AppLanguage,
    pairCode: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveIdentity: (firstName: String, nickname: String, avatarEmoji: String, lang: AppLanguage) -> Unit,
    onPairAndFinish: (code: String, isCreating: Boolean, onDone: (Result<String>) -> Unit) -> Unit,
    onCopiedToast: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var step by remember { mutableIntStateOf(0) }
    var firstName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf("😊") }
    var showIdentityErrors by remember { mutableStateOf(false) }

    var partnerCode by remember { mutableStateOf("") }
    var isPairing by remember { mutableStateOf(false) }
    var pairError by remember { mutableStateOf<String?>(null) }

    val avatars = listOf("😊", "🥰", "👨", "👩", "🧑", "🌹")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlushBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Brand Header (consistent on all 3 steps)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0) {
                IconButton(
                    onClick = { if (!isPairing) step -= 1 },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = InkPrimary
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(44.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                NabdaLogoBadge(size = 30)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (s.lang.isRtl) "${s.appName} • Nabda" else "Nabda",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = RosePrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = Modifier.size(44.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Step Progress Dots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (idx == step) 28.dp else 10.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (idx <= step) RosePrimary else RoseBorder)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
            when (currentStep) {
                // STEP 1: Language & Dialect
                0 -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = s.welcomeTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.pickLanguageTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val active = selectedLanguage == lang
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectLanguage(lang) },
                                shape = RoundedCornerShape(16.dp),
                                color = PureCard,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) RosePrimary else RoseBorder
                                ),
                                shadowElevation = if (active) 2.dp else 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = InkPrimary
                                            )
                                        )
                                        Text(
                                            text = lang.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkSecondary
                                        )
                                    }
                                    RadioButton(
                                        selected = active,
                                        onClick = { onSelectLanguage(lang) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = RosePrimary,
                                            unselectedColor = InkSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = { step = 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                    ) {
                        Text(s.startAppBtn, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                // STEP 2: Identity (Avatar + First Name + Nickname)
                1 -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when (s.lang) {
                            AppLanguage.EN -> "Who are you?"
                            AppLanguage.ID -> "Siapa kamu?"
                            else -> "من أنت؟"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.privacyNote,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // Avatar / Emoji Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        avatars.forEach { emoji ->
                            val active = selectedAvatar == emoji
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(if (active) BlushTint else PureCard)
                                    .border(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) RosePrimary else RoseBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedAvatar = emoji },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 24.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    NabdaCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = { Text(s.firstNameLabel) },
                                placeholder = { Text(s.firstNamePlaceholder) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = RosePrimary)
                                },
                                isError = showIdentityErrors && firstName.isBlank(),
                                supportingText = {
                                    if (showIdentityErrors && firstName.isBlank()) Text(s.nameRequiredError)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RosePrimary,
                                    unfocusedBorderColor = RoseBorder,
                                    focusedContainerColor = BlushBackground,
                                    unfocusedContainerColor = BlushBackground
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it },
                                label = { Text(s.nicknameLabel) },
                                placeholder = { Text(s.nicknamePlaceholder) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RosePrimary)
                                },
                                isError = showIdentityErrors && nickname.isBlank(),
                                supportingText = {
                                    if (showIdentityErrors && nickname.isBlank()) Text(s.nicknameRequiredError)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RosePrimary,
                                    unfocusedBorderColor = RoseBorder,
                                    focusedContainerColor = BlushBackground,
                                    unfocusedContainerColor = BlushBackground
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            if (firstName.isBlank() || nickname.isBlank()) {
                                showIdentityErrors = true
                            } else {
                                onSaveIdentity(firstName, nickname, selectedAvatar, selectedLanguage)
                                step = 2
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                    ) {
                        Text(
                            text = when (s.lang) {
                                AppLanguage.EN -> "Next"
                                AppLanguage.ID -> "Lanjut"
                                else -> "التالي"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                // STEP 3: Mandatory 6-Digit Pairing
                else -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when (s.lang) {
                            AppLanguage.EN -> "Pair with your partner"
                            AppLanguage.ID -> "Sambung sama pasangan"
                            else -> "اربط مع شريكك"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.notPairedSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // Card A: Your 6-digit code to share
                    NabdaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = s.pairCodeTitle,
                                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val spaced = if (pairCode.length == 6) {
                                    "${pairCode.substring(0, 3)} ${pairCode.substring(3, 6)}"
                                } else pairCode
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "\u2066$spaced\u2069",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            letterSpacing = 4.sp,
                                            color = InkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Nabda Code", pairCode))
                                        onCopiedToast(pairCode)
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(BlushTint)
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = RosePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                enabled = !isPairing,
                                onClick = {
                                    isPairing = true
                                    pairError = null
                                    onPairAndFinish(pairCode, true) { res ->
                                        isPairing = false
                                        if (res.isFailure) {
                                            pairError = res.exceptionOrNull()?.message
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RosePrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(s.createRoomBtn, color = RosePrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = RoseBorder)
                        Text(
                            text = when (s.lang) {
                                AppLanguage.EN -> "  OR  "
                                AppLanguage.ID -> "  ATAU  "
                                else -> "  أو  "
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = RoseBorder)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    // Card B: Enter Partner's 6-digit code
                    NabdaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = s.joinCodeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            // Visual 6-digit box display ALWAYS left-to-right!
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    repeat(6) { idx ->
                                        val ch = partnerCode.getOrNull(idx)?.toString() ?: ""
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(BlushBackground)
                                                .border(
                                                    1.5.dp,
                                                    if (ch.isNotEmpty()) RosePrimary else RoseBorder,
                                                    RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ch,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = partnerCode,
                                onValueChange = {
                                    if (it.length <= 6) partnerCode = it.filter(Char::isDigit)
                                },
                                placeholder = { Text("123456") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (pairError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = pairError!!,
                            color = OfflineCoral,
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        enabled = !isPairing && partnerCode.length == 6,
                        onClick = {
                            isPairing = true
                            pairError = null
                            onPairAndFinish(partnerCode, false) { res ->
                                isPairing = false
                                if (res.isFailure) {
                                    pairError = res.exceptionOrNull()?.message
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        if (isPairing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (s.lang) {
                                    AppLanguage.EN -> "Confirm & Pair"
                                    AppLanguage.ID -> "Konfirmasi & Sambung"
                                    else -> "تأكيد والربط"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
