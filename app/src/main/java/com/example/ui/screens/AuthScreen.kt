package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ActionOrangeButton
import com.example.ui.components.ActionSkyButton
import com.example.ui.components.PrimaryGreenButton
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings

@Composable
fun AuthScreen(
    needsFirstAdminSetup: Boolean,
    lang: AppLanguage,
    onToggleLanguage: () -> Unit,
    onRegisterFirstAdmin: (name: String, email: String, phone: String, password: String) -> Unit,
    onLogin: (email: String, password: String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Language Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ActionSkyButton(
                text = if (lang == AppLanguage.BN) "English" else "বাংলা",
                icon = Icons.Default.Language,
                onClick = onToggleLanguage,
                testTag = "auth_lang_toggle"
            )
        }

        // Hero Card with Building Artwork
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BrandDarkGreen),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Box {
                Image(
                    painter = painterResource(id = R.drawable.img_building_hero),
                    contentDescription = AppStrings.t("সাতটি তারার তিমির ভবন", "Satti Tarar Timir Building", lang),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    BrandDarkGreen.copy(alpha = 0.15f),
                                    BrandDarkGreen.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "সাতটি তারার তিমির",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrandWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppStrings.t(
                            "স্মার্ট ভবন ব্যবস্থাপনা ও হিসাবরক্ষণ সিস্টেম",
                            "Satti Tarar Timir — Smart Building Management",
                            lang
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrandLightGreen
                    )
                }
            }
        }

        // Auth Form Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (needsFirstAdminSetup) {
                        AppStrings.t("প্রাথমিক সুপার অ্যাডমিন সেটআপ", "Initial Super Admin Setup", lang)
                    } else {
                        AppStrings.t("নিরাপদ লগইন", "Secure Sign In", lang)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandDarkGreen
                )
                Text(
                    text = if (needsFirstAdminSetup) {
                        AppStrings.t(
                            "ভবনের মালিক/সুপার অ্যাডমিন হিসেবে আপনার প্রথম অ্যাকাউন্ট তৈরি করুন। পরবর্তীতে ম্যানেজার, হিসাবরক্ষক, প্রহরী ও বাসিন্দাদের অ্যাকাউন্ট যোগ করতে পারবেন।",
                            "Create the initial Building Owner / Super Admin account. You can later add Manager, Accountant, Guard, and Resident accounts.",
                            lang
                        )
                    } else {
                        AppStrings.t(
                            "আপনার অনুমোদিত ইমেইল এবং পাসওয়ার্ড দিয়ে প্রবেশ করুন।",
                            "Sign in with your authorized email and password.",
                            lang
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (needsFirstAdminSetup) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(AppStrings.t("পূর্ণ নাম", "Full Name", lang)) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(AppStrings.t("মোবাইল নম্বর", "Phone Number", lang)) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_phone_input")
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(AppStrings.t("ইমেইল / ইউজার আইডি", "Email / Username", lang)) },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(AppStrings.t("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর ও সংখ্যা)", "Password (min 6 chars, letter + number)", lang)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                )

                Spacer(Modifier.height(4.dp))
                if (needsFirstAdminSetup) {
                    PrimaryGreenButton(
                        text = AppStrings.t("সুপার অ্যাডমিন অ্যাকাউন্ট তৈরি করুন", "Create Super Admin Account", lang),
                        icon = Icons.Default.VerifiedUser,
                        onClick = { onRegisterFirstAdmin(fullName, email, phone, password) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "register_admin_btn"
                    )
                } else {
                    ActionOrangeButton(
                        text = AppStrings.t("লগইন করুন", "Sign In", lang),
                        icon = Icons.Default.Login,
                        onClick = { onLogin(email, password) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "login_submit_btn"
                    )
                }

                Surface(
                    color = BrandLightGreen,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = BrandGreen)
                        Text(
                            text = "বাসা: ০৯, রোড: ১০৩, সেক্টর: ০১, ইউনাইটেড সিটি, মাদানি এভিনিউ, ভাটারা, ঢাকা।",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandDarkGreen
                        )
                    }
                }
            }
        }
    }
}
