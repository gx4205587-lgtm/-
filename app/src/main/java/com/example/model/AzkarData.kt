package com.example.model

enum class AzkarCategory(val id: String) {
    MORNING("morning"),
    EVENING("evening"),
    SLEEP("sleep"),
    WAKEUP("wakeup"),
    AFTER_PRAYER("after_prayer"),
    QURANIC_DUAS("quranic_duas"),
    FRIDAY("friday"),
    RAMADAN("ramadan"),
    HAJJ_UMRAH("hajj_umrah"),
    TRAVEL("travel"),
    PROTECTION("protection")
}

data class ZikrItem(
    val id: String,
    val category: AzkarCategory,
    val arabicText: String,
    val translationEn: String,
    val referenceAr: String,
    val referenceEn: String,
    val targetCount: Int
)

object AzkarData {
    val tasbihPhrases = listOf(
        "سُبْحَانَ اللَّهِ" to "SubhanAllah",
        "الْحَمْدُ لِلَّهِ" to "Alhamdulillah",
        "اللَّهُ أَكْبَرُ" to "Allahu Akbar",
        "لَا إِلَهَ إِلَّا اللَّهُ" to "La ilaha illallah",
        "أَسْتَغْفِرُ اللَّهَ" to "Astaghfirullah",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ" to "Allahumma salli ala Muhammad"
    )

    val items = listOf(
        // Morning
        ZikrItem(
            id = "morning_1",
            category = AzkarCategory.MORNING,
            arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translationEn = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise and He is over all things omnipotent.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 1
        ),
        ZikrItem(
            id = "morning_2",
            category = AzkarCategory.MORNING,
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            translationEn = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant, and I abide to Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favor upon me and I acknowledge my sin, so forgive me, for verily none can forgive sins except You.",
            referenceAr = "سيد الاستغفار – رواه البخاري",
            referenceEn = "Sayyid al-Istighfar – Sahih al-Bukhari",
            targetCount = 1
        ),
        ZikrItem(
            id = "morning_3",
            category = AzkarCategory.MORNING,
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            translationEn = "In the name of Allah with whose name nothing is harmed on earth nor in the heavens, and He is the All-Hearing, the All-Knowing.",
            referenceAr = "رواه الترمذي وأبو داود",
            referenceEn = "Tirmidhi & Abu Dawud",
            targetCount = 3
        ),
        ZikrItem(
            id = "morning_4",
            category = AzkarCategory.MORNING,
            arabicText = "رَضِيتُ بِاللَّهِ رَبَّاً، وَبِالْإِسْلَامِ دِيناً، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيّاً.",
            translationEn = "I am pleased with Allah as a Lord, and Islam as a religion, and Muhammad (peace be upon him) as a Prophet.",
            referenceAr = "رواه أحمد وأبو داود",
            referenceEn = "Ahmad & Abu Dawud",
            targetCount = 3
        ),
        ZikrItem(
            id = "morning_5",
            category = AzkarCategory.MORNING,
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
            translationEn = "Glory be to Allah and praise Him, by the number of His creation, His pleasure, the weight of His Throne, and the ink of His words.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 3
        ),
        ZikrItem(
            id = "morning_6",
            category = AzkarCategory.MORNING,
            arabicText = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            translationEn = "O Ever-Living, O Sustainer, in Your mercy I seek relief; rectify for me all of my affairs and do not leave me to myself even for the blink of an eye.",
            referenceAr = "رواه الحاكم والنسائي",
            referenceEn = "Al-Hakim & An-Nasa'i",
            targetCount = 1
        ),
        // Evening
        ZikrItem(
            id = "evening_1",
            category = AzkarCategory.EVENING,
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translationEn = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise and He is over all things omnipotent.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 1
        ),
        ZikrItem(
            id = "evening_2",
            category = AzkarCategory.EVENING,
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            translationEn = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 3
        ),
        ZikrItem(
            id = "evening_3",
            category = AzkarCategory.EVENING,
            arabicText = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            translationEn = "O Allah, by You we enter the evening and by You we enter the morning, by You we live and by You we die, and to You is the final return.",
            referenceAr = "رواه الترمذي",
            referenceEn = "At-Tirmidhi",
            targetCount = 1
        ),
        ZikrItem(
            id = "evening_4",
            category = AzkarCategory.EVENING,
            arabicText = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
            translationEn = "Sufficient for me is Allah; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
            referenceAr = "رواه أبو داود",
            referenceEn = "Abu Dawud",
            targetCount = 7
        ),
        // Sleep
        ZikrItem(
            id = "sleep_1",
            category = AzkarCategory.SLEEP,
            arabicText = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.",
            translationEn = "In Your name, my Lord, I lie down, and in Your name I rise. If You should take my soul then have mercy upon it, and if You should return my soul then protect it as You protect Your righteous servants.",
            referenceAr = "رواه البخاري ومسلم",
            referenceEn = "Bukhari & Muslim",
            targetCount = 1
        ),
        ZikrItem(
            id = "sleep_2",
            category = AzkarCategory.SLEEP,
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            translationEn = "In Your name, O Allah, I die and I live.",
            referenceAr = "رواه البخاري",
            referenceEn = "Sahih al-Bukhari",
            targetCount = 1
        ),
        ZikrItem(
            id = "sleep_3",
            category = AzkarCategory.SLEEP,
            arabicText = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            translationEn = "O Allah, protect me from Your punishment on the Day You resurrect Your servants.",
            referenceAr = "رواه أبو داود",
            referenceEn = "Abu Dawud",
            targetCount = 3
        ),
        // Wake Up
        ZikrItem(
            id = "wakeup_1",
            category = AzkarCategory.WAKEUP,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
            translationEn = "All praise is for Allah who gave us life after having taken it from us, and unto Him is the resurrection.",
            referenceAr = "رواه البخاري",
            referenceEn = "Sahih al-Bukhari",
            targetCount = 1
        ),
        ZikrItem(
            id = "wakeup_2",
            category = AzkarCategory.WAKEUP,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ.",
            translationEn = "All praise is for Allah who restored my health, returned my soul to me, and permitted me to remember Him.",
            referenceAr = "رواه الترمذي",
            referenceEn = "At-Tirmidhi",
            targetCount = 1
        ),
        // After Prayer
        ZikrItem(
            id = "after_1",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثاً) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
            translationEn = "I seek forgiveness from Allah (3 times). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 1
        ),
        ZikrItem(
            id = "after_2",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَاللَّهُ أَكْبَرُ.",
            translationEn = "Glory be to Allah, all praise is for Allah, and Allah is the Greatest.",
            referenceAr = "ثلاثاً وثلاثين مرة – رواه مسلم",
            referenceEn = "33 times – Sahih Muslim",
            targetCount = 33
        ),
        ZikrItem(
            id = "after_3",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
            translationEn = "O Allah, help me to remember You, to give thanks to You, and to worship You in the best of manners.",
            referenceAr = "رواه أبو داود والنسائي",
            referenceEn = "Abu Dawud & An-Nasa'i",
            targetCount = 1
        ),
        // Quranic Duas
        ZikrItem(
            id = "dua_1",
            category = AzkarCategory.QURANIC_DUAS,
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
            translationEn = "Our Lord, give us in this world [that which is] good and in the Hereafter [that which is] good and protect us from the punishment of the Fire.",
            referenceAr = "سورة البقرة: ٢٠١",
            referenceEn = "Al-Baqarah 2:201",
            targetCount = 1
        ),
        ZikrItem(
            id = "dua_2",
            category = AzkarCategory.QURANIC_DUAS,
            arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً إِنَّكَ أَنتَ الْوَهَّابُ.",
            translationEn = "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy. Indeed, You are the Bestower.",
            referenceAr = "سورة آل عمران: ٨",
            referenceEn = "Ali 'Imran 3:8",
            targetCount = 1
        ),
        ZikrItem(
            id = "dua_3",
            category = AzkarCategory.QURANIC_DUAS,
            arabicText = "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي.",
            translationEn = "My Lord, expand for me my breast [with assurance] and ease for me my task.",
            referenceAr = "سورة طه: ٢٥-٢٦",
            referenceEn = "Taha 20:25-26",
            targetCount = 1
        ),
        ZikrItem(
            id = "dua_4",
            category = AzkarCategory.QURANIC_DUAS,
            arabicText = "رَبِّ زِدْنِي عِلْمًا.",
            translationEn = "My Lord, increase me in knowledge.",
            referenceAr = "سورة طه: ١١٤",
            referenceEn = "Taha 20:114",
            targetCount = 3
        ),
        // Friday
        ZikrItem(
            id = "friday_1",
            category = AzkarCategory.FRIDAY,
            arabicText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ.",
            translationEn = "O Allah, send peace, blessings, and grace upon our Prophet Muhammad, his family, and all his companions.",
            referenceAr = "سنن أبي داود: أكثروا عليّ من الصلاة يوم الجمعة",
            referenceEn = "Abu Dawud: Increase blessings upon me on Friday",
            targetCount = 10
        ),
        ZikrItem(
            id = "friday_2",
            category = AzkarCategory.FRIDAY,
            arabicText = "اللَّهُمَّ يَا رَبَّ هَذَا الْيَوْمِ الْمُبَارَكِ، اجْعَلْ لَنَا فِي سَاعَةِ الْإِجَابَةِ دَعْوَةً لَا تُرَدُّ وَرِزْقاً لَا يُعَدُّ وَبَاباً إِلَى الْجَنَّةِ لَا يُسَدُّ.",
            translationEn = "O Allah, Lord of this blessed day, grant us in the accepted hour a supplication not rejected, abundant provision, and an open door to Paradise.",
            referenceAr = "دعاء جامع ليوم الجمعة",
            referenceEn = "General Friday Supplication",
            targetCount = 1
        ),
        // Ramadan
        ZikrItem(
            id = "ramadan_1",
            category = AzkarCategory.RAMADAN,
            arabicText = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
            translationEn = "O Allah, You are Pardoning and You love to pardon, so pardon me.",
            referenceAr = "دعاء ليلة القدر – رواه الترمذي",
            referenceEn = "Laylatul Qadr Dua – At-Tirmidhi",
            targetCount = 3
        ),
        ZikrItem(
            id = "ramadan_2",
            category = AzkarCategory.RAMADAN,
            arabicText = "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",
            translationEn = "The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills.",
            referenceAr = "دعاء الإفطار – رواه أبو داود",
            referenceEn = "Breaking Fast Dua – Abu Dawud",
            targetCount = 1
        ),
        // Hajj & Umrah
        ZikrItem(
            id = "hajj_1",
            category = AzkarCategory.HAJJ_UMRAH,
            arabicText = "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ.",
            translationEn = "Here I am, O Allah, here I am. Here I am, You have no partner, here I am. Verily all praise and blessings are Yours, and all sovereignty; You have no partner.",
            referenceAr = "التلبية – متفق عليه",
            referenceEn = "Talbiyah – Bukhari & Muslim",
            targetCount = 3
        ),
        ZikrItem(
            id = "hajj_2",
            category = AzkarCategory.HAJJ_UMRAH,
            arabicText = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translationEn = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            referenceAr = "خير دعاء يوم عرفة – رواه الترمذي",
            referenceEn = "Best Dua of Arafah – At-Tirmidhi",
            targetCount = 3
        ),
        // Travel
        ZikrItem(
            id = "travel_1",
            category = AzkarCategory.TRAVEL,
            arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ ۝ وَإِنَّا إِلَىٰ رَبِّنَا لَمُنقَلِبُونَ.",
            translationEn = "Exalted is He who has subjected this to us, and we could not have [otherwise] subdued it. And indeed, to our Lord we will [surely] return.",
            referenceAr = "سورة الزخرف: ١٣-١٤ – رواه مسلم",
            referenceEn = "Az-Zukhruf 43:13-14 – Sahih Muslim",
            targetCount = 1
        ),
        ZikrItem(
            id = "travel_2",
            category = AzkarCategory.TRAVEL,
            arabicText = "اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى.",
            translationEn = "O Allah, we ask You on this journey of ours for righteousness, piety, and deeds that please You.",
            referenceAr = "دعاء السفر – رواه مسلم",
            referenceEn = "Travel Supplication – Sahih Muslim",
            targetCount = 1
        ),
        // Protection / Ruqyah
        ZikrItem(
            id = "protection_1",
            category = AzkarCategory.PROTECTION,
            arabicText = "اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.",
            translationEn = "O Allah, Lord of mankind, remove the hardship and heal, for You are the Healer. There is no healing except Your healing, a healing that leaves no illness behind.",
            referenceAr = "الرقية النبوية – رواه البخاري",
            referenceEn = "Prophetic Ruqyah – Sahih al-Bukhari",
            targetCount = 3
        ),
        ZikrItem(
            id = "protection_2",
            category = AzkarCategory.PROTECTION,
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ.",
            translationEn = "I seek refuge in the perfect words of Allah from every devil and poisonous creature, and from every envious eye.",
            referenceAr = "رواه البخاري",
            referenceEn = "Sahih al-Bukhari",
            targetCount = 3
        )
    )
}
