package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.BuildingSettingsEntity
import com.example.data.local.entity.UserRole
import com.example.ui.components.ActionOrangeButton
import com.example.ui.components.ActionSkyButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.QrCodeGenerator

@Composable
fun BuildingInfoScreen(
    settings: BuildingSettingsEntity,
    currentRole: UserRole,
    lang: AppLanguage
) {
    val context = LocalContext.current
    val qrBitmap = remember(settings.mapsUrl) {
        QrCodeGenerator.generateQrBitmap(settings.mapsUrl, 512)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                if (settings.customLogoUri.isNotBlank()) {
                    AsyncImage(
                        model = settings.customLogoUri,
                        contentDescription = settings.buildingNameBn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_building_hero),
                        contentDescription = settings.buildingNameBn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = settings.buildingNameBn,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandDarkGreen
                    )
                    Text(
                        text = settings.buildingNameEn,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandGreen
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = DividerSubtle)
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = BrandGreen)
                        Column {
                            Text(
                                text = AppStrings.t("ভবনের ঠিকানা", "Building Address", lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = settings.address,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    ActionOrangeButton(
                        text = AppStrings.t("Google Maps-এ লোকেশন দেখুন", "Open in Google Maps", lang),
                        icon = Icons.Default.Map,
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(settings.mapsUrl))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_maps_btn"
                    )
                }
            }
        }

        // Scannable Location QR Code Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = AppStrings.t("ভবন লোকেশন QR কোড", "Building Location QR Code", lang),
                    subtitle = AppStrings.t("স্ক্যান করলে সরাসরি Google Maps-এ লোকেশন খুলবে", "Scan to open exact Google Maps location", lang)
                )

                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(BrandWhite)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (settings.customQrImageUri.isNotBlank()) {
                        AsyncImage(
                            model = settings.customQrImageUri,
                            contentDescription = "Building Location QR Code",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Scannable QR Code for ${settings.mapsUrl}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Text(
                    text = settings.mapsUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandGreen
                )

                ActionSkyButton(
                    text = AppStrings.t("লিঙ্ক ব্রাউজারে খুলুন", "Launch Maps Link", lang),
                    icon = Icons.Default.QrCodeScanner,
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.mapsUrl)))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "qr_maps_link_btn"
                )
            }
        }

        // Role Access Summary & Bangla User Manual
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = AppStrings.t("ব্যবহার নির্দেশিকা (বাংলা)", "User Manual & Role Guide", lang),
                    subtitle = AppStrings.t("সক্রিয় রোল: ${currentRole.label(lang)}", "Active Role: ${currentRole.label(lang)}", lang)
                )
                val steps = listOf(
                    AppStrings.t(
                        "১. ফ্লোর ও ফ্ল্যাট: 'ফ্লোর ও ফ্ল্যাট' মেনু থেকে ভবনের আসল ফ্লোর, ফ্ল্যাট নম্বর, ভাড়াটিয়ার তথ্য, গ্যাস ও ডেসকো মিটার নম্বর যোগ করুন।",
                        "1. Floors & Apartments: Add real building floors, apartment numbers, tenant info, Gas and DESCO meter numbers.",
                        lang
                    ),
                    AppStrings.t(
                        "২. গ্যাস ও ডেসকো: প্রতি মাসের ১ তারিখ থেকে শেষ দিন পর্যন্ত মিটার রিডিং লিখুন; পূর্ববর্তী মাসের রেকর্ড কখনো মুছে যাবে না।",
                        "2. Gas & DESCO: Enter monthly readings from 1st to last day of month; historical records are never overwritten.",
                        lang
                    ),
                    AppStrings.t(
                        "৩. সার্ভিস চার্জ ও হিসাব: ফ্ল্যাট অনুযায়ী সার্ভিস চার্জ জেনারেট করে আংশিক বা পূর্ণ পেমেন্ট গ্রহণ করুন। আয়-ব্যয় লেজার স্বয়ংক্রিয়ভাবে আপডেট হবে।",
                        "3. Service Charges & Accounts: Generate monthly service charges and record partial/full payments with auto ledger updates.",
                        lang
                    ),
                    AppStrings.t(
                        "৪. জেনারেটর ও লিফট: জ্বালানি ক্রয়, ব্যবহার (নেগেটিভ ব্যালেন্স সুরক্ষাসহ) এবং লিফট সার্ভিসিংয়ের তারিখ সংরক্ষণ করুন।",
                        "4. Generator & Lifts: Track diesel purchases, consumption (with negative balance guard), and lift servicing reminders.",
                        lang
                    ),
                    AppStrings.t(
                        "৫. ব্যাকআপ ও রিপোর্ট: 'রিপোর্ট' থেকে ১২ ধরনের রিপোর্ট CSV/PDF আকারে নিন এবং 'সেটিংস' থেকে JSON ব্যাকআপ সংরক্ষণ করুন।",
                        "5. Reports & Backup: Export 12 reports to CSV/PDF and save full JSON backups from Settings.",
                        lang
                    )
                )
                steps.forEach { line ->
                    Surface(
                        color = BrandLightGreen,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
