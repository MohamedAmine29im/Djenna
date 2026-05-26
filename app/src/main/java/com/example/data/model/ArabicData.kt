package com.example.data.model

data class ArabicLetter(
    val letter: String,         // e.g. "أ"
    val name: String,           // e.g. "ألف"
    val exampleWord: String,    // e.g. "أسد"
    val emoji: String,         // e.g. "🦁"
    val pronunciation: String   // Phonic representation or name
)

data class ArabicNumber(
    val value: Int,             // e.g. 1
    val arabicDigit: String,    // e.g. "١"
    val name: String,           // e.g. "واحد"
    val emoji: String,         // e.g. "⭐"
    val englishDigit: String = value.toString()
)

object ArabicData {
    val letters = listOf(
        ArabicLetter("أ", "أَلِف", "أَسَد", "🦁", "ألف"),
        ArabicLetter("ب", "بَاء", "بَطَّة", "🦆", "باء"),
        ArabicLetter("ت", "تَاء", "تُفَّاحَة", "🍎", "تاء"),
        ArabicLetter("ث", "ثَاء", "ثَعْلَب", "🦊", "ثاء"),
        ArabicLetter("ج", "جِيم", "جَمَل", "🐪", "جيم"),
        ArabicLetter("ح", "حَاء", "حِصَان", "🐴", "حاء"),
        ArabicLetter("خ", "خَاء", "خَرُوف", "🐑", "خاء"),
        ArabicLetter("د", "دَال", "دُلْفِين", "🐬", "دال"),
        ArabicLetter("ذ", "ذَال", "ذُرَة", "🌽", "ذال"),
        ArabicLetter("ر", "رَاء", "رُمَّان", "🍎", "راء"),
        ArabicLetter("ز", "زَاي", "زَرَافَة", "🦒", "زاي"),
        ArabicLetter("س", "سِين", "سَمَكَة", "🐟", "سين"),
        ArabicLetter("ش", "شِين", "شَمْس", "☀️", "شين"),
        ArabicLetter("ص", "صَاد", "صَقْر", "🦅", "صاد"),
        ArabicLetter("ض", "ضَاد", "ضِفْدَع", "🐸", "ضاد"),
        ArabicLetter("ط", "طَاء", "طَائِرَة", "✈️", "طاء"),
        ArabicLetter("ظ", "ظَاء", "ظَرْف", "✉️", "ظاء"),
        ArabicLetter("ع", "عَيْن", "عُصْفُور", "🐦", "عين"),
        ArabicLetter("غ", "غَيْن", "غَزَال", "🦌", "غين"),
        ArabicLetter("ف", "فَاء", "فِيل", "🐘", "فاء"),
        ArabicLetter("ق", "قَاف", "قِرْد", "🐒", "قاف"),
        ArabicLetter("ك", "كَاف", "كِتَاب", "📖", "كاف"),
        ArabicLetter("ل", "لاَم", "لَيْمُون", "🍋", "لام"),
        ArabicLetter("م", "مِيم", "مَوْز", "🍌", "ميم"),
        ArabicLetter("ن", "نُون", "نَحْلَة", "🐝", "نون"),
        ArabicLetter("هـ", "هَاء", "هِلَال", "🌙", "هاء"),
        ArabicLetter("و", "وَاو", "وَرْدَة", "🌹", "واو"),
        ArabicLetter("ي", "يَاء", "يَد", "✋", "ياء")
    )

    val numbers = listOf(
        ArabicNumber(1, "١", "وَاحِد", "🍎", "1"),
        ArabicNumber(2, "٢", "اِثْنَان", "🦆", "2"),
        ArabicNumber(3, "٣", "ثَلَاثَة", "🦁", "3"),
        ArabicNumber(4, "٤", "أَرْبَعَة", "🚗", "4"),
        ArabicNumber(5, "٥", "خَمْسَة", "⭐", "5"),
        ArabicNumber(6, "٦", "سِتَّة", "🐝", "6"),
        ArabicNumber(7, "٧", "سَبْعَة", "🎈", "7"),
        ArabicNumber(8, "٨", "ثَمَانِيَة", "🐟", "8"),
        ArabicNumber(9, "٩", "تِسْعَة", "🍓", "9"),
        ArabicNumber(10, "١٠", "عَشَرَة", "🌸", "10")
    )
}
