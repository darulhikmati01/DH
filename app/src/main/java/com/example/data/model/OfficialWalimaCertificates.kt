package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Immutable catalog of the 5 official Walima Khatmul Qur'an Certificates of Completion
 * issued by DARUL HIKAM01 (Yola, Nigeria) for the previous Walima graduating class.
 * Protected against screenshots, screen recording, and unauthorized external capture.
 */
data class OfficialWalimaCertificate(
    val certificateNumber: String,
    val studentName: String,
    val arabicName: String,
    val gregorianDate: String,
    val hijriDate: String,
    val combinedDateLabel: String,
    val headTeacher: String = "MAL. YAHYA BIN ABUBAKAR",
    val director: String = "IBRAHIM BIN ABUBAKAR",
    val secretary: String = "MAL. ABDULLADIF BIN SAIDU",
    val academyStamp: String = "DARUL HIKAM01",
    val location: String = "YOLA, NIGERIA",
    @DrawableRes val imageResId: Int
)

object OfficialWalimaCatalog {
    val certificates: List<OfficialWalimaCertificate> = listOf(
        OfficialWalimaCertificate(
            certificateNumber = "CN: DHQ-A0001",
            studentName = "NANA AISHAH BINT GONI ISMAIL",
            arabicName = "نَانَا عَائِشَة بِنْت غُونِى إِسْمَائِيل",
            gregorianDate = "10/11/2024M",
            hijriDate = "1446H/05/08",
            combinedDateLabel = "10/11/2024M = 1446H/05/08",
            imageResId = R.drawable.cert_dhq_a0001
        ),
        OfficialWalimaCertificate(
            certificateNumber = "CN: DHQ-A0002",
            studentName = "FATIMAH BINT MUHAMMAD LAWAN",
            arabicName = "فَاطِمَة بِنْت مُحَمَّد لَوَان",
            gregorianDate = "05/11/2025M",
            hijriDate = "1447H/05/14",
            combinedDateLabel = "05/11/2025M = 1447H/05/14",
            imageResId = R.drawable.cert_dhq_a0002
        ),
        OfficialWalimaCertificate(
            certificateNumber = "CN: DHQ-A0003",
            studentName = "NUSAIBAH BINT USMAN ABUBAKAR",
            arabicName = "نُسَيْبَة بِنْت عُثْمَان أَبُوبَكَر",
            gregorianDate = "12/11/2025M",
            hijriDate = "1447H/05/21",
            combinedDateLabel = "12/11/2025M = 1447H/05/21",
            imageResId = R.drawable.cert_dhq_a0003
        ),
        OfficialWalimaCertificate(
            certificateNumber = "CN: DHQ-A0004",
            studentName = "KHADIJAH BINT SANUSI BELLO",
            arabicName = "خَدِيجَة بِنْت سَنُوسِى بَالُّو",
            gregorianDate = "16/12/2025M",
            hijriDate = "1447H/06/25",
            combinedDateLabel = "16/12/2025M = 1447H/06/25",
            imageResId = R.drawable.cert_dhq_a0004
        ),
        OfficialWalimaCertificate(
            certificateNumber = "CN: DHQ-A0005",
            studentName = "JUWAIRIYA BINT SANUSI BELLO",
            arabicName = "جُوَيْرِيَة بِنْت سَنُوسِى بَالُّو",
            gregorianDate = "25/01/2026M",
            hijriDate = "1447H/08/06",
            combinedDateLabel = "25/01/2026M = 1447H/08/06",
            imageResId = R.drawable.cert_dhq_a0005
        )
    )
}
