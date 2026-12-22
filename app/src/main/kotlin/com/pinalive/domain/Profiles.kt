package com.pinalive.domain

/**
 * Hazır koruma profilleri (plan app portföyü). Her profil bilinen paket adlarını önerir;
 * kullanıcının cihazında kurulu olanlar seçilir. Mağaza/bölge farkları için birden çok aday.
 */
data class Profile(
    val id: String,
    val title: String,
    val description: String,
    val packages: List<String>,
)

object Profiles {

    val all: List<Profile> = listOf(
        Profile(
            id = "calls",
            title = "Aramalar & Mesajlar",
            description = "WhatsApp, Telegram, Signal — aramalar çalsın, bildirim gecikmesin",
            packages = listOf(
                "com.whatsapp",
                "org.telegram.messenger",
                "org.thoughtcrime.securesms", // Signal
                "com.viber.voip",
            ),
        ),
        Profile(
            id = "gig",
            title = "İş & Kurye",
            description = "Getir, Trendyol, Uber — iş bildirimi kaçmasın",
            packages = listOf(
                "com.getir.getirjobs",
                "com.getir",
                "com.trendyol.go.courier",
                "com.ubercab.driver",
                "com.yemeksepeti.courier",
            ),
        ),
        Profile(
            id = "security",
            title = "2FA & Alarm",
            description = "Authenticator, banka OTP, alarm — kritik bildirim zamanında gelsin",
            packages = listOf(
                "com.google.android.apps.authenticator2",
                "com.azure.authenticator",
                "com.authy.authy",
                "com.google.android.deskclock",
            ),
        ),
        Profile(
            id = "video",
            title = "Video & Sosyal",
            description = "Instagram, YouTube — arka planda donma/kesilme azalsın",
            packages = listOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.zhiliaoapp.musically", // TikTok
            ),
        ),
    )
}
