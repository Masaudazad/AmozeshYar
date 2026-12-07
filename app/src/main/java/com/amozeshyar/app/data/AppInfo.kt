package com.amozeshyar.app.data

import android.content.Context
import com.amozeshyar.app.BuildConfig
import com.amozeshyar.app.util.toFa

object AppInfo {
    val versionName: String get() = BuildConfig.VERSION_NAME
    val versionCode: Int get() = BuildConfig.VERSION_CODE
    val label: String get() = "آموزشیار • نسخه ${toFa(versionName)} Native"
}

object AppUpdates {
    fun shouldShow(context: Context): Boolean {
        return preferences(context).getString("lastSeenVersion", "") != BuildConfig.VERSION_NAME
    }

    fun markSeen(context: Context) {
        preferences(context).edit().putString("lastSeenVersion", BuildConfig.VERSION_NAME).apply()
    }

    val changelog: List<String>
        get() = when (BuildConfig.VERSION_NAME) {
            "5.4.0" -> listOf(
                "قفل برنامه فقط پس از قفل واقعی صفحه گوشی؛ مینیمایز معمولی رمز نمی‌خواهد",
                "دکمه منفی قرمز و اثر معکوس منفی در شمارش مستمر",
                "مستمر خودکار/دستی با اثر مثبت، منفی، رفتار منفی و غیبت غیرموجه",
                "کلاس بعدی تا ۱۰ دقیقه با برچسب «به‌زودی» و هایلایت ملایم",
                "تاریخ شروع سال تحصیلی از ۱ مهر و قابل تغییر در ویرایش کلاس",
                "آیکون میانی نوار پایین به مدیریت آموزشگاه‌ها می‌رود، نه تنظیمات"
            )
            "5.3.0" -> listOf(
                "نمایش معادل از ۲۰ برای آزمون‌های با بارم کمتر از ۲۰ در دفتر نمره، آمار و کارنامه",
                "ثبت مثبت (+) در مستمر هر نوبت؛ هر مثبت ۰٫۲۵ نمره و ذخیره در پشتیبان",
                "ویرایش کامل رفتارهای ثبت‌شده شامل نوع، متن، تاریخ و فراگیر؛ حذف با تأیید",
                "نوبت‌ها: نمره مستمر، نمره پایانی و قفل/بازکردن هر نوبت با رمز یا اثر انگشت",
                "رفع ورود با اثر انگشت و نمایش پیام واضح در صورت نبود سخت‌افزار یا ثبت اثر انگشت"
            )
            "5.2.0" -> listOf(
                "عکس پروفایل استاد با دوربین، گالری، برش و حذف",
                "فرمول دقیق تردد با رویداد خروج و برگشت، یادداشت و تاریخچه قابل ویرایش",
                "برنامه هفتگی ماهانه و تعداد واحد جدا از زنگ اول",
                "انتخاب آیکون آموزشگاه و کلاس از گالری گوشی",
                "هایلایت کلاس در حال برگزاری در خانه و لیست کلاس‌ها",
                "راهنمای پویا و پنجره «چه چیزی جدید است» برای هر نسخه",
                "پشتیبان کامل عکس استاد، تردد، آیکون‌ها و الگوی ماهانه",
                "هم‌سطح‌سازی بیشتر با نسخه وب و بهبود پرونده فراگیر"
            )
            else -> listOf(
                "بهبود پایداری و رفع خطاهای جزئی",
                "هماهنگی بیشتر با نسخه وب"
            )
        }

    private fun preferences(context: Context) = context.getSharedPreferences(
        "amoozeshyar_updates",
        Context.MODE_PRIVATE
    )
}
