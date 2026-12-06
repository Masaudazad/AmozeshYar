package com.amozeshyar.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.amozeshyar.app.data.AppInfo
import com.amozeshyar.app.data.AppUpdates
import com.amozeshyar.app.util.toFa

private const val SUPPORT_PHONE = "09151595305"
private const val INSTAGRAM_HANDLE = "amoznium"

private fun openLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, "برنامه‌ای برای باز کردن این پیوند پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}

private fun openSms(context: Context, number: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
    }.onFailure {
        Toast.makeText(context, "برنامه پیامک پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}

private fun openDial(context: Context, number: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }.onFailure {
        Toast.makeText(context, "برنامه تماس پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AboutDeveloperScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "درباره سازنده",
                subtitle = "آموزشیار • پنل دبیر",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar("محمدحسین فهیمی‌آزاد", 64.dp)
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "محمدحسین فهیمی‌آزاد",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "دبیر شیمی • آموزش و پرورش",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "دبیر رسمی شیمی استان خراسان رضوی (مشهد)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        MoreRow(Icons.Filled.School, "شماره پرسنلی", "۹۴۰۱۶۷۷۶", {})
                        MoreRow(Icons.Filled.VerifiedUser, "استان", "خراسان رضوی • مشهد", {})
                        MoreRow(Icons.Filled.Info, "نقش", "دبیر رسمی آموزش و پرورش", {})
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        MoreRow(Icons.Filled.Phone, "پیامک", toFa(SUPPORT_PHONE), {
                            openSms(context, SUPPORT_PHONE)
                        })
                        MoreRow(Icons.Filled.Share, "اینستاگرام", "@$INSTAGRAM_HANDLE", {
                            openLink(context, "https://instagram.com/$INSTAGRAM_HANDLE")
                        })
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "درباره آموزشیار",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "آموزشیار نسخه Native ${toFa(AppInfo.versionName)} است؛ بازنویسی کامل برنامه با Jetpack Compose برای مدیریت کلاس، حضور و غیاب، نمرات، رفتار و کارنامه فراگیران.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { openSms(context, SUPPORT_PHONE) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("ارسال پیامک")
                    }
                    OutlinedButton(
                        onClick = { openLink(context, "https://instagram.com/$INSTAGRAM_HANDLE") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("اینستاگرام")
                    }
                }
            }
        }
    }
}

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "پشتیبانی",
                subtitle = "ارتباط با سازنده آموزشیار",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(
                                "در خدمت شما هستیم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "برای دریافت کد فعال‌سازی، شناسه دستگاه را از صفحه فعال‌سازی کپی کنید و برای پشتیبانی بفرستید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        MoreRow(Icons.Filled.Phone, "تماس تلفنی", toFa(SUPPORT_PHONE), {
                            openDial(context, SUPPORT_PHONE)
                        })
                        MoreRow(Icons.Filled.Email, "پیامک", toFa(SUPPORT_PHONE), {
                            openSms(context, SUPPORT_PHONE)
                        })
                        MoreRow(Icons.Filled.Share, "اینستاگرام", "@$INSTAGRAM_HANDLE", {
                            openLink(context, "https://instagram.com/$INSTAGRAM_HANDLE")
                        })
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { openSms(context, SUPPORT_PHONE) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("ارسال پیامک به پشتیبانی")
                }
            }
        }
    }
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val close = {
        AppUpdates.markSeen(context)
        onDismiss()
    }
    Dialog(onDismissRequest = close) {
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "چه چیزی جدید است؟",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    AppInfo.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(14.dp))
                AppUpdates.changelog.forEach { item ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.size(8.dp))
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = close, modifier = Modifier.fillMaxWidth()) {
                    Text("متوجه شدم")
                }
            }
        }
    }
}

@Composable
fun GuideScreen(onBack: () -> Unit, onOpenWhatsNew: () -> Unit = {}) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "راهنمای آموزشیار",
                subtitle = "شروع سریع در چند قدم",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "راهنمای نسخه ${toFa(AppInfo.versionName)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "این راهنما همراه با هر نسخه به‌روزرسانی می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onOpenWhatsNew, shape = RoundedCornerShape(12.dp)) {
                            Text("دیدن تغییرات این نسخه")
                        }
                    }
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "از کجا شروع کنم؟",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "برای هر کلاس یک کارت بسازید، فراگیران را اضافه کنید و سپس حضور، نمرات و رفتار را ثبت کنید. همه داده‌ها روی همین گوشی ذخیره می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { GuideStep("۱", "ساخت کلاس", "از تب آموزشگاه، دکمه افزودن را بزنید و نام، درس و پایه کلاس را وارد کنید.") }
            item { GuideStep("۲", "افزودن فراگیر", "کلاس را باز کنید و از تب فراگیران، افراد کلاس را یکی‌یکی یا با کد فراگیر اضافه کنید.") }
            item { GuideStep("۳", "حضور و غیاب", "در تب حضور، تاریخ را انتخاب کنید و وضعیت هر فراگیر را حاضر، غایب یا تأخیر ثبت کنید.") }
            item { GuideStep("۴", "نمرات و آزمون‌ها", "در تب نمرات، آزمون جدید بسازید و نمره هر فراگیر را وارد کنید. میانگین‌ها خودکار محاسبه می‌شوند.") }
            item { GuideStep("۵", "گزارش رفتار", "در تب رفتار، رفتار مثبت یا نیازمند پیگیری را با توضیح کوتاه ثبت کنید.") }
            item { GuideStep("۶", "پشتیبان‌گیری", "از بخش تنظیمات، پشتیبان JSON بگیرید. همین فایل را می‌توانید در نسخه مدیر ایمپورت کنید.") }
            item { GuideStep("۷", "تردد کلاسی", "در تب «تردد کلاسی»، خروج و برگشت فراگیر را با ساعت ثبت کنید؛ جریمه از ۸ دقیقه به بعد محاسبه می‌شود و تاریخچه قابل ویرایش است.") }
            item { GuideStep("۸", "برنامه ماهانه", "در برنامه هفتگی، الگوی «ماهانه» یعنی فقط اولین وقوع آن روز در هر ماه. تعداد واحد را هم در فرم کلاس جدا از ساعت‌ها تنظیم کنید.") }
            item { GuideStep("۹", "فعال‌سازی", "شناسه دستگاه را از صفحه فعال‌سازی کپی کنید و برای پشتیبانی بفرستید تا کد فعال‌سازی صادر شود.") }
        }
    }
}

@Composable
private fun GuideStep(number: String, title: String, text: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    number,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.size(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
