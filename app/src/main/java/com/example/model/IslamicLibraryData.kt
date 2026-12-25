package com.example.model

data class AsmaAllahEntry(
    val number: Int,
    val arabicName: String,
    val transliteration: String,
    val meaningAr: String,
    val meaningEn: String,
    val evidenceRef: String
)

data class SeerahChapter(
    val id: String,
    val order: Int,
    val eraAr: String,
    val eraEn: String,
    val titleAr: String,
    val titleEn: String,
    val summaryAr: String,
    val summaryEn: String,
    val detailsAr: String,
    val detailsEn: String,
    val keyLessonsAr: List<String>,
    val keyLessonsEn: List<String>,
    val sourceCitation: String
)

data class ProphetStory(
    val id: String,
    val prophetAr: String,
    val prophetEn: String,
    val titleAr: String,
    val titleEn: String,
    val summaryAr: String,
    val summaryEn: String,
    val fullStoryAr: String,
    val fullStoryEn: String,
    val lessonsAr: String,
    val lessonsEn: String,
    val quranReference: String,
    val sourceCitation: String
)

data class TrustedBookChapter(
    val chapterTitleAr: String,
    val chapterTitleEn: String,
    val contentAr: String,
    val contentEn: String
)

data class TrustedBookItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val authorAr: String,
    val authorEn: String,
    val categoryAr: String,
    val categoryEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val licenseInfo: String,
    val sourceAttribution: String,
    val estimatedOfflineKb: Int,
    val chapters: List<TrustedBookChapter>
)

/**
 * Verified Islamic Library dataset:
 * 1) Complete 99 Names of Allah (أسماء الله الحسنى) with Quranic/Hadith citations.
 * 2) Chronological Seerah al-Nabawiyah chapters (Sourced from Ibn Hisham & Ar-Raheeq Al-Makhtum).
 * 3) Stories of the Prophets (Sourced from the Holy Quran & Ibn Kathir).
 * 4) Trusted Public-Domain / Openly Licensed Classical Books with explicit copyright & license attribution.
 */
object IslamicLibraryData {

    val asmaAlHusna: List<AsmaAllahEntry> = listOf(
        AsmaAllahEntry(1, "الرَّحْمَنُ", "Ar-Rahman", "ذو الرحمة الواسعة لجميع الخلق", "The Most Gracious", "الفاتحة ١:٣"),
        AsmaAllahEntry(2, "الرَّحِيمُ", "Ar-Rahim", "الرحيم بعباده المؤمنين", "The Most Merciful", "الفاتحة ١:٣"),
        AsmaAllahEntry(3, "الْمَلِكُ", "Al-Malik", "المالك لجميع الملك والمتصرف فيه", "The Sovereign Lord", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(4, "الْقُدُّوسُ", "Al-Quddus", "المنزه عن كل نقص وعيب", "The Most Holy", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(5, "السَّلَامُ", "As-Salam", "السالم من كل عيب وواهب السلام", "The Source of Peace", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(6, "الْمُؤْمِنُ", "Al-Mu'min", "المصدق لرسله والمؤمّن لعباده", "The Granter of Security", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(7, "الْمُهَيْمِنُ", "Al-Muhaymin", "الرقيب الحافظ لكل شيء", "The Guardian & Overseer", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(8, "الْعَزِيزُ", "Al-Aziz", "القوي الغالب الذي لا يُغلب", "The Almighty", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(9, "الْجَبَّارُ", "Al-Jabbar", "القاهر وجابر القلوب والكسير", "The Compeller & Restorer", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(10, "الْمُتَكَبِّرُ", "Al-Mutakabbir", "المتعالي عن صفات الخلق", "The Supreme", "الحشر ٥٩:٢٣"),
        AsmaAllahEntry(11, "الْخَالِقُ", "Al-Khaliq", "المبدع للخلق من العدم", "The Creator", "الحشر ٥٩:٢٤"),
        AsmaAllahEntry(12, "الْبَارِئُ", "Al-Bari'", "الموجد للخلق على غير مثال", "The Maker", "الحشر ٥٩:٢٤"),
        AsmaAllahEntry(13, "الْمُصَوِّرُ", "Al-Musawwir", "المشكّل للمخلوقات بحكمته", "The Fashioner", "الحشر ٥٩:٢٤"),
        AsmaAllahEntry(14, "الْغَفَّارُ", "Al-Ghaffar", "كثير المغفرة لذنوب عباده", "The Constant Forgiver", "طـه ٢٠:٨٢"),
        AsmaAllahEntry(15, "الْقَهَّارُ", "Al-Qahhar", "الغالب الذي خضع له كل شيء", "The All-Subduer", "الرعد ١٣:١٦"),
        AsmaAllahEntry(16, "الْوَهَّابُ", "Al-Wahhab", "كثير العطايا والهبات بلا عوض", "The Supreme Bestower", "آل عمران ٣:٨"),
        AsmaAllahEntry(17, "الرَّزَّاقُ", "Ar-Razzaq", "المتكفل بأرزاق الخلائق كلها", "The Great Provider", "الذاريات ٥١:٥٨"),
        AsmaAllahEntry(18, "الْفَتَّاحُ", "Al-Fattah", "الفاتح أبواب الرحمة والرزق والحق", "The Opener & Judge", "سبأ ٣٤:٢٦"),
        AsmaAllahEntry(19, "الْعَلِيمُ", "Al-Alim", "المحيط علمه بالظواهر والبواطن", "The All-Knowing", "البقرة ٢:٢٩"),
        AsmaAllahEntry(20, "الْقَابِضُ", "Al-Qabid", "القابض للأرزاق والأرواح بحكمة", "The Withholder", "البقرة ٢:٢٤٥"),
        AsmaAllahEntry(21, "الْبَاسِطُ", "Al-Basit", "الباسط للرزق والرحمة لعباده", "The Expander", "البقرة ٢:٢٤٥"),
        AsmaAllahEntry(22, "الْخَافِضُ", "Al-Khafid", "الخافض لأهل الباطل والكبر", "The Abaser", "سنن الترمذي ٣٥٠٧"),
        AsmaAllahEntry(23, "الرَّافِعُ", "Ar-Rafi'", "الرافع لأهل الإيمان والعلم", "The Exalter", "المجادلة ٥٨:١١"),
        AsmaAllahEntry(24, "الْمُعِزُّ", "Al-Mu'izz", "المعز لمن يشاء بطاعته", "The Bestower of Honor", "آل عمران ٣:٢٦"),
        AsmaAllahEntry(25, "الْمُذِلُّ", "Al-Mudhill", "المذل لمن عصاه وتكبر", "The Humiliator of Tyrants", "آل عمران ٣:٢٦"),
        AsmaAllahEntry(26, "السَّمِيعُ", "As-Sami'", "السامع لجميع الأصوات والسر والنجوى", "The All-Hearing", "الشورى ٤٢:١١"),
        AsmaAllahEntry(27, "الْبَصِيرُ", "Al-Basir", "المبصر لكل دقيق وجليل", "The All-Seeing", "الشورى ٤٢:١١"),
        AsmaAllahEntry(28, "الْحَكَمُ", "Al-Hakam", "الحاكم العدل الذي لا يُرد قضاؤه", "The Impartial Judge", "الأنعام ٦:١١٤"),
        AsmaAllahEntry(29, "الْعَدْلُ", "Al-Adl", "المنزه عن الظلم في قضائه", "The Utterly Just", "الأنعام ٦:١١٥"),
        AsmaAllahEntry(30, "اللَّطِيفُ", "Al-Latif", "الرفيق بعباده الخبير بدقائق الأمور", "The Subtle & Kind", "الشورى ٤٢:١٩"),
        AsmaAllahEntry(31, "الْخَبِيرُ", "Al-Khabir", "العالم ببواطن الأمور وخفاياها", "The All-Aware", "الأنعام ٦:١٨"),
        AsmaAllahEntry(32, "الْحَلِيمُ", "Al-Halim", "الذي لا يعاجل العصاة بالعقوبة", "The Most Forbearing", "البقرة ٢:٢٢٥"),
        AsmaAllahEntry(33, "الْعَظِيمُ", "Al-Azim", "البالغ غاية العظمة والجلال", "The Magnificent", "البقرة ٢:٢٥٥"),
        AsmaAllahEntry(34, "الْغَفُورُ", "Al-Ghafur", "الساتر للذنوب التائب على التائبين", "The All-Forgiving", "البقرة ٢:١٧٣"),
        AsmaAllahEntry(35, "الشَّكُورُ", "Ash-Shakur", "الذي يجزي على القليل بالكثير", "The Most Appreciative", "فاطر ٣٥:٣٠"),
        AsmaAllahEntry(36, "الْعَلِيُّ", "Al-Ali", "الرفيع فوق خلقه قدراً وقهراً وذاتاً", "The Most High", "البقرة ٢:٢٥٥"),
        AsmaAllahEntry(37, "الْكَبِيرُ", "Al-Kabir", "الأكبر من كل شيء جل وعلا", "The Most Great", "الرعد ١٣:٩"),
        AsmaAllahEntry(38, "الْحَفِيظُ", "Al-Hafiz", "الحافظ لخلقه ولأعمال عباده", "The Preserver", "هود ١١:٥٧"),
        AsmaAllahEntry(39, "الْمُقِيتُ", "Al-Muqit", "القدير الموصل لكل مخلوق قوته", "The Sustainer", "النساء ٤:٨٥"),
        AsmaAllahEntry(40, "الْحَسِيبُ", "Al-Hasib", "الكافي لعباده والمحاسب لهم", "The Reckoner", "النساء ٤:٦"),
        AsmaAllahEntry(41, "الْجَلِيلُ", "Al-Jalil", "العظيم الموصوف بصفات الكمال", "The Majestic", "الرحمن ٥٥:٢٧"),
        AsmaAllahEntry(42, "الْكَرِيمُ", "Al-Karim", "كثير الخير والجود والعفو", "The Most Generous", "الانفطار ٨٢:٦"),
        AsmaAllahEntry(43, "الرَّقِيبُ", "Ar-Raqib", "المطلع على ما تكنه الصدور", "The Watchful", "النساء ٤:١"),
        AsmaAllahEntry(44, "الْمُجِيبُ", "Al-Mujib", "الذي يجيب دعوة الداعين", "The Responsive", "هود ١١:٦١"),
        AsmaAllahEntry(45, "الْوَاسِعُ", "Al-Wasi'", "الذي وسع علمه ورحمته كل شيء", "The All-Encompassing", "البقرة ٢:١١٥"),
        AsmaAllahEntry(46, "الْحَكِيمُ", "Al-Hakim", "الواضع للأشياء في مواضعها بحكمة", "The All-Wise", "لقمان ٣١:٢٧"),
        AsmaAllahEntry(47, "الْوَدُودُ", "Al-Wadud", "المحب لعباده الصالحين المحبوب في قلوبهم", "The Most Loving", "البروج ٨٥:١٤"),
        AsmaAllahEntry(48, "الْمَجِيدُ", "Al-Majid", "عظيم الشرف والكمال والكرم", "The Glorious", "هود ١١:٧٣"),
        AsmaAllahEntry(49, "الْبَاعِثُ", "Al-Ba'ith", "الباعث للخلق يوم القيامة", "The Resurrector", "الحج ٢٢:٧"),
        AsmaAllahEntry(50, "الشَّهِيدُ", "Ash-Shahid", "الحاضر المطلع الذي لا يغيب عنه شيء", "The Witness", "البروج ٨٥:٩"),
        AsmaAllahEntry(51, "الْحَقُّ", "Al-Haqq", "الثابت وجوده، الصادق وعده", "The Absolute Truth", "الحج ٢٢:٦"),
        AsmaAllahEntry(52, "الْوَكِيلُ", "Al-Wakil", "الكفيل بأرزاق العباد ومصالحهم", "The Trustee", "آل عمران ٣:١٧٣"),
        AsmaAllahEntry(53, "الْقَوِيُّ", "Al-Qawi", "كامل القوة الذي لا يعجزه شيء", "The All-Strong", "الشورى ٤٢:١٩"),
        AsmaAllahEntry(54, "الْمَتِينُ", "Al-Matin", "الشديد القوة الذي لا يلحقه تعب", "The Firm & Steadfast", "الذاريات ٥١:٥٨"),
        AsmaAllahEntry(55, "الْوَلِيُّ", "Al-Wali", "الناصر المحب المتولي شؤون عباده", "The Protecting Friend", "الشورى ٤٢:٢٨"),
        AsmaAllahEntry(56, "الْحَمِيدُ", "Al-Hamid", "المستحق للحمد والثناء في كل حال", "The Praiseworthy", "إبراهيم ١٤:١"),
        AsmaAllahEntry(57, "الْمُحْصِي", "Al-Muhsi", "المحيط بعدد كل شيء وإحصائه", "The Counter of All", "مريم ١٩:٩٤"),
        AsmaAllahEntry(58, "الْمُبْدِئُ", "Al-Mubdi'", "الذي بدأ خلق الأشياء من غير أصل", "The Originator", "البروج ٨٥:١٣"),
        AsmaAllahEntry(59, "الْمُعِيدُ", "Al-Mu'id", "الذي يعيد الخلق بعد الموت للحساب", "The Restorer", "البروج ٨٥:١٣"),
        AsmaAllahEntry(60, "الْمُحْيِي", "Al-Muhyi", "الواهب للحياة في الدنيا والآخرة", "The Giver of Life", "الروم ٣٠:٥٠"),
        AsmaAllahEntry(61, "الْمُمِيتُ", "Al-Mumit", "الذي كتب الفناء والموت على كل حي", "The Bringer of Death", "آل عمران ٣:١٥٦"),
        AsmaAllahEntry(62, "الْحَيُّ", "Al-Hayy", "الحي الحياة الكاملة الأبدية", "The Ever-Living", "البقرة ٢:٢٥٥"),
        AsmaAllahEntry(63, "الْقَيُّومُ", "Al-Qayyum", "القائم بنفسه المقيم لغيره", "The Sustainer of All", "البقرة ٢:٢٥٥"),
        AsmaAllahEntry(64, "الْوَاجِدُ", "Al-Wajid", "الغني الذي لا يعوزه شيء", "The Finder & Self-Sufficient", "ص ٣٨:٤٤"),
        AsmaAllahEntry(65, "الْمَاجِدُ", "Al-Majid", "الكامل في الشرف والكرم", "The Noble", "البروج ٨٥:١٥"),
        AsmaAllahEntry(66, "الْوَاحِدُ", "Al-Wahid", "المتفرد في ذاته وصفاته وأفعاله", "The One", "البقرة ٢:١٦٣"),
        AsmaAllahEntry(67, "الصَّمَدُ", "As-Samad", "السيد المقصود في الحوائج كلها", "The Eternal Refuge", "الإخلاص ١١٢:٢"),
        AsmaAllahEntry(68, "الْقَادِرُ", "Al-Qadir", "المتمكن من كل شيء دون عجز", "The All-Capable", "الأنعام ٦:٦٥"),
        AsmaAllahEntry(69, "الْمُقْتَدِرُ", "Al-Muqtadir", "بالغ القدرة الذي يفعل ما يشاء", "The All-Determiner", "القمر ٥٤:٥٥"),
        AsmaAllahEntry(70, "الْمُقَدِّمُ", "Al-Muqaddim", "الذي يقدم من يشاء بفضله وحكمته", "The Expediter", "صحيح البخاري ١١٢٠"),
        AsmaAllahEntry(71, "الْمُؤَخِّرُ", "Al-Mu'akhkhir", "الذي يؤخر ما يشاء بعدله وحكمته", "The Delayer", "صحيح البخاري ١١٢٠"),
        AsmaAllahEntry(72, "الأَوَّلُ", "Al-Awwal", "السابق لكل شيء بلا بداية", "The First", "الحديد ٥٧:٣"),
        AsmaAllahEntry(73, "الآخِرُ", "Al-Akhir", "الباقي بعد كل شيء بلا نهاية", "The Last", "الحديد ٥٧:٣"),
        AsmaAllahEntry(74, "الظَّاهِرُ", "Az-Zahir", "العالي فوق كل شيء الظاهرة آياته", "The Manifest", "الحديد ٥٧:٣"),
        AsmaAllahEntry(75, "الْبَاطِنُ", "Al-Batin", "المحتجب عن الأبصار القريب بعلمه", "The Hidden", "الحديد ٥٧:٣"),
        AsmaAllahEntry(76, "الْوَالِي", "Al-Wali", "المالك للأشياء المتصرف فيها", "The Sole Governor", "الرعد ١٣:١١"),
        AsmaAllahEntry(77, "الْمُتَعَالِي", "Al-Muta'ali", "المرتفع عن مشابهة المخلوقات", "The Self-Exalted", "الرعد ١٣:٩"),
        AsmaAllahEntry(78, "الْبَرُّ", "Al-Barr", "الواسع الإحسان والعطف على عباده", "The Source of Goodness", "الطور ٥٢:٢٨"),
        AsmaAllahEntry(79, "التَّوَّابُ", "At-Tawwab", "الذي يتوب على عباده ويقبل توبتهم", "The Acceptor of Repentance", "البقرة ٢:٣٧"),
        AsmaAllahEntry(80, "الْمُنْتَقِمُ", "Al-Muntaqim", "الذي يعاقب الظالمين المعاندين", "The Avenger of Justice", "السجدة ٣٢:٢٢"),
        AsmaAllahEntry(81, "الْعَفُوُّ", "Al-Afuw", "الماحي للذنوب المتجاوز عنها", "The Pardoner", "النساء ٤:١٤٩"),
        AsmaAllahEntry(82, "الرَّؤُوفُ", "Ar-Ra'uf", "شديد الرأفة والرحمة بعباده", "The Most Compassionate", "البقرة ٢:٢٠٧"),
        AsmaAllahEntry(83, "مَالِكُ الْمُلْكِ", "Malik-ul-Mulk", "المالك لجميع الملك يؤتيه من يشاء", "Owner of Sovereignty", "آل عمران ٣:٢٦"),
        AsmaAllahEntry(84, "ذُو الْجَلَالِ وَالإِكْرَامِ", "Dhul-Jalali wal-Ikram", "المستحق للتعظيم والإجلال والكرم", "Lord of Majesty & Generosity", "الرحمن ٥٥:٢٧"),
        AsmaAllahEntry(85, "الْمُقْسِطُ", "Al-Muqsit", "العادل في حكمه المنصف للمظلوم", "The Equitable", "الأنبياء ٢١:٤٧"),
        AsmaAllahEntry(86, "الْجَامِعُ", "Al-Jami'", "الجامع للناس ليوم لا ريب فيه", "The Gatherer", "آل عمران ٣:٩"),
        AsmaAllahEntry(87, "الْغَنِيُّ", "Al-Ghani", "المستغني عن خلقه والمحتاج إليه كل شيء", "The Self-Sufficient", "فاطر ٣٥:١٥"),
        AsmaAllahEntry(88, "الْمُغْنِي", "Al-Mughni", "المغني لعباده من فضله وكرمه", "The Enricher", "التوبة ٩:٢٨"),
        AsmaAllahEntry(89, "الْمَانِعُ", "Al-Mani'", "المانع بحكمته حفظاً وعصمةً", "The Preventer", "صحيح البخاري ٨٤٤"),
        AsmaAllahEntry(90, "الضَّارُّ", "Ad-Darr", "المقدّر للابتلاء والضر بحكمته", "The Distresser (by Wisdom)", "الأنعام ٦:١٧"),
        AsmaAllahEntry(91, "النَّافِعُ", "An-Nafi'", "الموصل للخير والنفع لمن يشاء", "The Propitious Benefactor", "الأنعام ٦:١٧"),
        AsmaAllahEntry(92, "النُّورُ", "An-Nur", "منوّر السماوات والأرض والقلوب بالهداية", "The Light", "النور ٢٤:٣٥"),
        AsmaAllahEntry(93, "الْهَادِي", "Al-Hadi", "المرشد لعباده إلى طريق الحق", "The Guide", "الفرقان ٢٥:٣١"),
        AsmaAllahEntry(94, "الْبَدِيعُ", "Al-Badi'", "المبدع للكون على غير مثال سابق", "The Incomparable Originator", "البقرة ٢:١١٧"),
        AsmaAllahEntry(95, "الْبَاقِي", "Al-Baqi", "الدائم البقاء الذي لا يزول", "The Everlasting", "الرحمن ٥٥:٢٧"),
        AsmaAllahEntry(96, "الْوَارِثُ", "Al-Warith", "الباقي بعد فناء الخلق أجمعين", "The Inheritor of All", "الحجر ١٥:٢٣"),
        AsmaAllahEntry(97, "الرَّشِيدُ", "Ar-Rashid", "المرشد بحكمته إلى الصواب", "The Guide to the Right Path", "هود ١١:٨٧"),
        AsmaAllahEntry(98, "الصَّبُورُ", "As-Sabur", "الحليم الذي لا يعجل على عباده", "The Most Patient", "سنن الترمذي ٣٥٠٧"),
        AsmaAllahEntry(99, "الأَحَدُ", "Al-Ahad", "الفرد الأحد الذي لا شريك له ولا مثيل", "The Indivisible One", "الإخلاص ١١٢:١")
    )

    val seerahChapters: List<SeerahChapter> = listOf(
        SeerahChapter(
            id = "seerah_1_birth",
            order = 1,
            eraAr = "العهد المكي المبكر",
            eraEn = "Early Makkan Era",
            titleAr = "المولد والنشأة والأمانة",
            titleEn = "Birth, Upbringing & Trustworthiness",
            summaryAr = "وُلد النبي محمد ﷺ في مكة عام الفيل، ونشأ يتيماً صادقاً أميناً حتى عُرف بالصادق الأمين.",
            summaryEn = "Born in Makkah in the Year of the Elephant, Prophet Muhammad ﷺ grew up known as As-Sadiq Al-Amin (the Truthful, the Trustworthy).",
            detailsAr = "وُلد سيدنا محمد بن عبد الله ﷺ في الثاني عشر من ربيع الأول عام الفيل في مكة المكرمة. كفله جده عبد المطلب ثم عمه أبو طالب، وعمل في رعي الغنم ثم التجارة، فاشتهر بصدقه وعفته وأمانته، وشارك في حلف الفضول لنصرة المظلوم قبل البعثة.",
            detailsEn = "Born in Makkah into Banu Hashim, he was cared for by his grandfather Abdul-Muttalib and uncle Abu Talib. Known for honesty in trade and integrity, he also participated in Hilf al-Fudul to defend the oppressed before prophethood.",
            keyLessonsAr = listOf(
                "الصدق والأمانة أساس قبول الدعوة وبناء الثقة",
                "العمل والكسب الحلال شرف في سيرة الأنبياء",
                "نصرة المظلوم قيمة إنسانية راسخة قبل النبوة وبعدها"
            ),
            keyLessonsEn = listOf(
                "Integrity and trustworthiness precede leadership",
                "Honest labor is honorable in prophetic character",
                "Standing for justice is a timeless Islamic duty"
            ),
            sourceCitation = "سيرة ابن هشام • الرحيق المختوم"
        ),
        SeerahChapter(
            id = "seerah_2_revelation",
            order = 2,
            eraAr = "بداية الوحي",
            eraEn = "Beginning of Revelation",
            titleAr = "نزول الوحي في غار حراء",
            titleEn = "First Revelation in Cave Hira",
            summaryAr = "نزول جبريل عليه السلام بآيات ﴿اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ﴾ وبدء الرسالة الخاتمة.",
            summaryEn = "Angel Jibril revealed the first verses of Surah Al-Alaq (96:1-5), inaugurating the final revelation.",
            detailsAr = "عندما بلغ الأربعين من عمره ﷺ تحنّث في غار حراء يتأمل في خلق السماوات والأرض. فجاءه الملك جبريل عليه السلام فقال: اقرأ! وأنزل عليه صدر سورة العلق. فثبتته أم المؤمنين خديجة رضي الله عنها وصدّقته وآمنت به من أول لحظة.",
            detailsEn = "At age forty, while meditating in Cave Hira, Jibril brought the opening verses of Surah Al-Alaq: 'Read in the name of your Lord who created.' Khadijah (RA) comforted and supported him as the first believer.",
            keyLessonsAr = listOf(
                "أول رسالة السماء بدأت بالعلم والقراءة والتوحيد",
                "أهمية الدعم الأسري الصالح في أوقات التحول الكبرى"
            ),
            keyLessonsEn = listOf(
                "Revelation began with reading, knowledge, and Tawhid",
                "Supportive family strengthens resilience during major trials"
            ),
            sourceCitation = "صحيح البخاري (٣) • الرحيق المختوم"
        ),
        SeerahChapter(
            id = "seerah_3_hijrah",
            order = 3,
            eraAr = "١ هـ — الهجرة النبوية",
            eraEn = "1 AH — The Hijrah",
            titleAr = "الهجرة إلى المدينة وتأسيس الدولة",
            titleEn = "Migration to Madinah & Community Building",
            summaryAr = "رحلة الهجرة النبوية من مكة إلى المدينة المنورة وبناء المسجد والمؤاخاة ووثيقة المدينة.",
            summaryEn = "The blessed migration from Makkah to Madinah, building Masjid an-Nabawi, and uniting Muhajirun and Ansar.",
            detailsAr = "بعد ثلاث عشرة سنة من الدعوة والصبر في مكة، أذن الله لنبيه ﷺ بالهجرة مع صاحبه أبي بكر الصديق رضي الله عنه. وفور وصوله المدينة بنى المسجد النبوي ليكون مركز العبادة والعلم، وآخى بين المهاجرين والأنصار، ووضع وثيقة المدينة المنظمة للحقوق والتعايش.",
            detailsEn = "After 13 years of perseverance in Makkah, the Prophet ﷺ migrated with Abu Bakr (RA) to Madinah. Immediately upon arrival, he built the Prophet's Mosque, forged brotherhood between Muhajirun and Ansar, and authored the Charter of Madinah.",
            keyLessonsAr = listOf(
                "الأخذ بالأسباب مع تمام التوكل على الله",
                "بناء المسجد والأخوة الإيمانية أساس نهضة المجتمع"
            ),
            keyLessonsEn = listOf(
                "Careful planning combined with complete reliance on Allah",
                "Faith-based brotherhood and civic fairness unite society"
            ),
            sourceCitation = "صحيح البخاري (٣٩٠٦) • سيرة ابن هشام"
        ),
        SeerahChapter(
            id = "seerah_4_hudaybiyyah_fath",
            order = 4,
            eraAr = "٦–٨ هـ — الصلح والفتح",
            eraEn = "6–8 AH — Peace & Fath Makkah",
            titleAr = "صلح الحديبية وفتح مكة المبين",
            titleEn = "Treaty of Hudaybiyyah & Conquest of Makkah",
            summaryAr = "الفتح المبين بالحكمة والرحمة والعفو العام عند المقدرة: اذهبوا فأنتم الطلقاء.",
            summaryEn = "Strategic wisdom at Hudaybiyyah paved the way for the peaceful liberation of Makkah and general amnesty.",
            detailsAr = "قبل النبي ﷺ شروط صلح الحديبية ببصيرة سياسية، فسماه القرآن فتحاً مبيناً وانتشر الإسلام في الجزيرة. ولما نُقض العهد سار في عشرة آلاف من الصحابة ودخل مكة خاشعاً مطأطئاً رأسه شكراً لله، ثم عفا عن أهل مكة قائلاً: لا تثريب عليكم اليوم، اذهبوا فأنتم الطلقاء.",
            detailsEn = "The Treaty of Hudaybiyyah unlocked peaceful outreach across Arabia. When the truce was breached, ten thousand companions entered Makkah peacefully. The Prophet ﷺ humbled himself in gratitude and granted general pardon: 'Go, for you are free.'",
            keyLessonsAr = listOf(
                "السلام والعهد الملتزم يفتح أبواب الدعوة والخير",
                "العفو والتواضع عند النصر أعظم من الانتقام"
            ),
            keyLessonsEn = listOf(
                "Peace and fulfilled treaties expand horizons of goodness",
                "Forgiveness from a position of strength transforms hearts"
            ),
            sourceCitation = "سورة الفتح ٤٨:١ • الرحيق المختوم"
        ),
        SeerahChapter(
            id = "seerah_5_farewell",
            order = 5,
            eraAr = "١٠ هـ — حجة الوداع",
            eraEn = "10 AH — Farewell Pilgrimage",
            titleAr = "خطبة الوداع وإكمال الدين",
            titleEn = "The Farewell Sermon & Legacy",
            summaryAr = "ميثاق المساواة وحرمة الدماء والأموال والوصية بالقرآن والنساء والأمانة.",
            summaryEn = "Universal declaration of human equality, sanctity of life and property, and holding fast to the Quran.",
            detailsAr = "في حجة الوداع بعرفة خطب النبي ﷺ في أكثر من مائة ألف صحابي فأعلن: إن دماءكم وأموالكم وأعراضكم حرام عليكم، ولا فضل لعربي على عجمي إلا بالتقوى، وأوصى بالنساء خيراً، وبكتاب الله وسنته، ونزل قوله تعالى: ﴿الْيَوْمَ أَكْمَلْتُ لَكُمْ دِينَكُمْ﴾.",
            detailsEn = "On the Plain of Arafah, the Prophet ﷺ addressed over 100,000 companions, proclaiming the sanctity of life, honor, and property, affirming human equality ('No Arab has superiority over a non-Arab except by Taqwa'), urging kindness toward women, and calling all to hold fast to the Book of Allah.",
            keyLessonsAr = listOf(
                "المساواة الإنسانية ومعيار التقوى لا العرق أو النسب",
                "التمسك بكتاب الله وسنة نبيه عصمة من الضلال"
            ),
            keyLessonsEn = listOf(
                "Universal dignity measured solely by righteousness (Taqwa)",
                "Steadfast adherence to the Quran and Prophetic Sunnah"
            ),
            sourceCitation = "صحيح مسلم (١٢١٨) • سورة المائدة ٥:٣"
        )
    )

    val prophetStories: List<ProphetStory> = listOf(
        ProphetStory(
            id = "prophet_nuh",
            prophetAr = "نوح عليه السلام",
            prophetEn = "Prophet Nuh (Noah)",
            titleAr = "الصبر على الدعوة وبناء السفينة",
            titleEn = "950 Years of Patience & The Ark",
            summaryAr = "دعا قومه ليلاً ونهاراً سراً وجهاراً تسعمائة وخمسين عاماً، ونجّاه الله ومن آمن معه في الفلك المشحون.",
            summaryEn = "Called his people to worship Allah alone for 950 years with tireless compassion before Allah saved the believers aboard the Ark.",
            fullStoryAr = "أرسل الله نبيه نوحاً عليه السلام إلى قوم عبدوا الأصنام. فدعاهم بحكمة ولين ليلاً ونهاراً، فما زادهم إلا استكباراً. ولما أوحى الله إليه أن يصنع الفلك بأعيننا ووحينا، ركب فيها المؤمنون ومن كل زوجين اثنين، ونجّاهم الله برحمته.",
            fullStoryEn = "Sent to a people steeped in idol worship, Prophet Nuh called them privately and openly day and night. When ordered by Allah to build the Ark, he obeyed steadily despite mockery until Allah rescued him and the believers from the flood.",
            lessonsAr = "طول النفس في الدعوة، اليقين بوعد الله، وأنه لا نجاة يوم القيامة إلا بالإيمان والعمل الصالح.",
            lessonsEn = "Perseverance in calling to truth and certainty that salvation depends on faith, not lineage.",
            quranReference = "سورة هود ١١:٢٥–٤٩ • سورة نوح ٧١",
            sourceCitation = "القرآن الكريم • قصص الأنبياء لابن كثير"
        ),
        ProphetStory(
            id = "prophet_ibrahim",
            prophetAr = "إبراهيم عليه السلام",
            prophetEn = "Prophet Ibrahim (Abraham)",
            titleAr = "خليل الرحمن وبناء البيت الحرام",
            titleEn = "Khalilullah & Raising the Kaaba",
            summaryAr = "إمام الحنفاء؛ جادل قومه بالحجة والعقل، وصبر على النار والابتلاء، ورفع قواعد البيت الحرام مع ابنه إسماعيل.",
            summaryEn = "Champion of pure monotheism who stood firmly against idolatry, trusted Allah in the fire, and built the Kaaba with Isma'il.",
            fullStoryAr = "ناظر إبراهيم عليه السلام قومه وأباه بالحجة البالغة لترك عبادة الأصنام والكواكب، ولما أُلقِي في النار قال: حسبي الله ونعم الوكيل، فجعلها الله برداً وسلاماً. ثم أمره الله ببناء البيت العتيق في مكة مع ابنه إسماعيل عليهما السلام، ودعوا الله: ربنا تقبل منا إنك أنت السميع العليم.",
            fullStoryEn = "Prophet Ibrahim reasoned peacefully and courageously with his people, declaring Allah as Lord of the Worlds. Cast into the fire, Allah made it cool and safe for him. Later with his son Isma'il, he raised the foundations of the Kaaba praying for acceptance and a blessed lineage.",
            lessonsAr = "الثبات على التوحيد، التوكل في أشد الأزمات، واستحضار الدعاء عند بناء المشاريع الصالحة.",
            lessonsEn = "Unwavering monotheism, trust in Allah during crisis, and humility while doing great deeds.",
            quranReference = "سورة الأنبياء ٢١:٥١–٧٣ • سورة البقرة ٢:١٢٤–١٢٩",
            sourceCitation = "القرآن الكريم • قصص الأنبياء لابن كثير"
        ),
        ProphetStory(
            id = "prophet_yusuf",
            prophetAr = "يوسف عليه السلام",
            prophetEn = "Prophet Yusuf (Joseph)",
            titleAr = "أحسن القصص: من البئر إلى التمكين والعفو",
            titleEn = "From the Well to Leadership & Forgiveness",
            summaryAr = "قصة الصبر والعفة واليقين بحسن تدبير الله: ﴿إِنَّهُ مَن يَتَّقِ وَيَصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ﴾.",
            summaryEn = "A moving journey through betrayal, false imprisonment, moral integrity, stewardship over Egypt, and noble forgiveness of his brothers.",
            fullStoryAr = "أُلقي يوسف عليه السلام طفلاً في الجب، ثم بيع في مصر، فصبر واستعصم حين راودته امرأة العزيز وقال: معاذ الله، وآثر السجن على المعصية. فأكرمه الله بتأويل الرؤى والتمكين على خزائن الأرض، ولما جاءه إخوته عفا عنهم قائلاً: لا تثريب عليكم اليوم يغفر الله لكم.",
            fullStoryEn = "Cast into a well as a child and later unjustly imprisoned, Prophet Yusuf held fast to chastity and patience. Allah elevated him to manage Egypt's provisions during famine, and when his brothers stood before him, he forgave them completely.",
            lessonsAr = "حفظ النفس في الفتن، التفاؤل وحسن الظن بالله، والعفو الكريم عند القدرة.",
            lessonsEn = "Guarding integrity in temptation, hope in Allah's plan, and graceful forgiveness.",
            quranReference = "سورة يوسف ١٢:١–١١١",
            sourceCitation = "القرآن الكريم • تفسير ابن كثير"
        ),
        ProphetStory(
            id = "prophet_musa",
            prophetAr = "موسى عليه السلام",
            prophetEn = "Prophet Musa (Moses)",
            titleAr = "كليم الله ومواجهة الطغيان",
            titleEn = "Kalimullah & Liberation from Tyranny",
            summaryAr = "نصرة الله للمستضعفين وحفظه لموسى من التابوت إلى النبوة وانفلاق البحر.",
            summaryEn = "From being placed in the river as an infant to speaking with Allah at Mount Tur and leading Bani Isra'il through the parted sea.",
            fullStoryAr = "حفظ الله موسى رضيعاً في بيت فرعون نفسه، ثم كلّمه تكليماً عند الطور وأرسله وأخاه هارون بآيات بينات ولسان لين يدعو فرعون للحق. ولما طغى فرعون وتبعهم بجنوده وقال أصحاب موسى إنا لمدركون، قال موسى بيقين: كلا إن معي ربي سيهدين، فانفلق البحر ونجا المؤمنون.",
            fullStoryEn = "Protected as a baby in Pharaoh's own palace, Musa was honored with direct speech from Allah and sent with his brother Harun to invite Pharaoh peacefully. Cornered at the sea, Musa declared 'Never! Indeed with me is my Lord; He will guide me,' and the sea parted.",
            lessonsAr = "اليقين التام بمعية الله عند انعدام الأسباب الظاهرة، واستعانة القائد بأخيه الصالح.",
            lessonsEn = "Certainty in Allah's help when earthly paths seem closed, and the value of righteous companionship.",
            quranReference = "سورة طه ٢٠:٩–٩٨ • سورة الشعراء ٢٦:١٠–٦٨",
            sourceCitation = "القرآن الكريم • قصص الأنبياء لابن كثير"
        ),
        ProphetStory(
            id = "prophet_yunus",
            prophetAr = "يونس عليه السلام",
            prophetEn = "Prophet Yunus (Jonah)",
            titleAr = "دعوة ذي النون في الظلمات",
            titleEn = "The Call from the Depths of Darkness",
            summaryAr = "التسبيح والاعتراف في أشد الكرب: ﴿لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ﴾.",
            summaryEn = "How sincere repentance and glorification of Allah inside the belly of the whale brought immediate deliverance.",
            fullStoryAr = "خرج يونس عليه السلام مغاضباً قبل أن يؤذن له، فالتقمه الحوت في ظلمات الليل والبحر وبطن الحوت. فنادى ربه مسبحاً مستغفراً، فاستجاب الله له ونجّاه من الغم، وأعاده إلى قومه الذين آمنوا كلهم وكُشف عنهم العذاب.",
            fullStoryEn = "When Prophet Yunus left before receiving permission and was swallowed by the whale in layers of darkness, he cried out glorifying Allah and acknowledging his fault. Allah rescued him and guided his entire community to faith.",
            lessonsAr = "دعاء ذي النون مفتاح تفريج الكربات للمؤمنين في كل زمان.",
            lessonsEn = "Sincere repentance and glorifying Allah unlocks relief in the darkest moments.",
            quranReference = "سورة الأنبياء ٢١:٨٧–٨٨ • سورة الصافات ٣٧:١٣٩–١٤٨",
            sourceCitation = "القرآن الكريم • سنن الترمذي (٣٥٠٥)"
        )
    )

    val trustedBooks: List<TrustedBookItem> = listOf(
        TrustedBookItem(
            id = "book_riyad_salihin",
            titleAr = "مختصر رياض الصالحين (مختارات موثقة)",
            titleEn = "Selections from Riyadh as-Salihin",
            authorAr = "الإمام يحيى بن شرف النووي (ت ٦٧٦ هـ)",
            authorEn = "Imam Yahya ibn Sharaf al-Nawawi (d. 676 AH)",
            categoryAr = "الحديث والأخلاق",
            categoryEn = "Hadith & Ethics",
            descriptionAr = "مختارات محققة من أبواب الإخلاص والتوبة والصبر والصدق والأخلاق، مرقمة ومخرجة من الصحيحين.",
            descriptionEn = "Verified selections on sincerity, repentance, patience, truthfulness, and righteous conduct from Bukhari & Muslim.",
            licenseInfo = "نص تراثي كلاسيكي في الملكية العامة (Public Domain) — تحقيق نصي موثق",
            sourceAttribution = "صحيح البخاري • صحيح مسلم • رياض الصالحين للإمام النووي",
            estimatedOfflineKb = 140,
            chapters = listOf(
                TrustedBookChapter(
                    chapterTitleAr = "الباب الأول: الإخلاص وإحضار النية",
                    chapterTitleEn = "Chapter 1: Sincerity and Intention",
                    contentAr = "قال الله تعالى: ﴿وَمَا أُمِرُوا إِلَّا لِيَعْبُدُوا اللَّهَ مُخْلِصِينَ لَهُ الدِّينَ حُنَفَاءَ﴾ [البينة: ٥]. وقال ﷺ: «إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى...». فالإخلاص شرط قبول العمل في القول والفعل، والعلم والصدقة، والتلاوة.",
                    contentEn = "Allah says: 'And they were not commanded except to worship Allah, sincere to Him in religion' (98:5). And the Prophet ﷺ said: 'Actions are only by intentions...' Sincerity is the cornerstone of every accepted act of worship."
                ),
                TrustedBookChapter(
                    chapterTitleAr = "الباب الثاني: التوبة والرجوع إلى الله",
                    chapterTitleEn = "Chapter 2: Repentance",
                    contentAr = "قال تعالى: ﴿وَتُوبُوا إِلَى اللَّهِ جَمِيعًا أَيُّهَ الْمُؤْمِنُونَ لَعَلَّكُمْ تُفْلِحُونَ﴾ [النور: ٣١]. وشروط التوبة الثلاثة فيما بين العبد وربه: الإقلاع عن المعصية، والندم على فعلها، والعزم الصادق على ألا يعود إليها أبداً، فإن تعلقت بحق آدمي أُدّي إليه حقه.",
                    contentEn = "Repentance has three pillars: ceasing the sin, feeling genuine remorse, and resolving never to return to it—alongside restoring any wronged rights to fellow human beings."
                ),
                TrustedBookChapter(
                    chapterTitleAr = "الباب الثالث: الصبر والمصابرة",
                    chapterTitleEn = "Chapter 3: Patience & Perseverance",
                    contentAr = "قال تعالى: ﴿إِنَّمَا يُوَفَّى الصَّابِرُونَ أَجْرَهُم بِغَيْرِ حِسَابٍ﴾ [الزمر: ١٠]. الصبر ثلاثة أنواع: صبر على طاعة الله، وصبر عن معصية الله، وصبر على أقدار الله المؤلمة مع الرضا والتسليم.",
                    contentEn = "Patience encompasses three dimensions: steadfastness in obedience, restraint from sin, and composure during trials with reliance upon Allah."
                )
            )
        ),
        TrustedBookItem(
            id = "book_nawawi_40_guide",
            titleAr = "شرح مبسط من الأربعين النووية",
            titleEn = "Concise Guide to Al-Arba'in al-Nawawiyyah",
            authorAr = "الإمام النووي (ت ٦٧٦ هـ)",
            authorEn = "Imam al-Nawawi",
            categoryAr = "جوامع الكلم",
            categoryEn = "Foundational Hadith",
            descriptionAr = "القواعد النبوية الجامعة التي يدور عليها الإسلام في العقيدة والعمل والأخلاق والمعاملات.",
            descriptionEn = "Core prophetic principles covering faith, worship, ethics, and social fairness.",
            licenseInfo = "نص تراثي كلاسيكي في الملكية العامة (Public Domain)",
            sourceAttribution = "الأربعون النووية • جامع العلوم والحكم",
            estimatedOfflineKb = 110,
            chapters = listOf(
                TrustedBookChapter(
                    chapterTitleAr = "القاعدة الأولى: مراتب الدين (الإسلام والإيمان والإحسان)",
                    chapterTitleEn = "Principle 1: Islam, Iman & Ihsan",
                    contentAr = "في حديث جبريل المشهور (رواه مسلم ٨): الإيمان أن تؤمن بالله وملائكته وكتبه ورسله واليوم الآخر والقدر خيره وشره، والإحسان أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك.",
                    contentEn = "From the Hadith of Jibril (Sahih Muslim 8): Faith rests on the six articles, while Ihsan is worshipping Allah as though you see Him, knowing He always sees you."
                ),
                TrustedBookChapter(
                    chapterTitleAr = "القاعدة الثانية: الحلال بيّن والحرام بيّن",
                    chapterTitleEn = "Principle 2: Guarding the Heart",
                    contentAr = "عن النعمان بن بشير (متفق عليه): «الحلال بيّن والحرام بيّن، وبينهما أمور مشتبهات... ألا وإن في الجسد مضغة إذا صلحت صلح الجسد كله، ألا وهي القلب».",
                    contentEn = "The lawful and unlawful are clear; avoiding doubtful matters protects honor and religion, and spiritual soundness flows from a pure heart."
                )
            )
        ),
        TrustedBookItem(
            id = "book_fiqh_ibadat",
            titleAr = "ملخص فقه العبادات الميسّر",
            titleEn = "Concise Fiqh of Worship",
            authorAr = "إعداد علمي موثق بالكتاب والسنة",
            authorEn = "Verified Reference Summary from Quran & Sunnah",
            categoryAr = "الفقه الميسر",
            categoryEn = "Practical Fiqh",
            descriptionAr = "أحكام الطهارة والصلاة والزكاة والصيام بأسلوب ميسّر مستند إلى الأدلة الصحيحة.",
            descriptionEn = "Clear, evidence-based overview of Purification, Prayer, Zakat, and Fasting.",
            licenseInfo = "مرخص للاستخدام التعليمي المفتوح (Open Educational Compilation)",
            sourceAttribution = "القرآن الكريم • الصحيحان • الفقه الميسر",
            estimatedOfflineKb = 165,
            chapters = listOf(
                TrustedBookChapter(
                    chapterTitleAr = "أحكام الطهارة والوضوء",
                    chapterTitleEn = "Purification & Wudu",
                    contentAr = "فروض الوضوء الستة كما في سورة المائدة (٦): غسل الوجه مع المضمضة والاستنشاق، غسل اليدين إلى المرفقين، مسح الرأس ومنه الأذنان، غسل الرجلين إلى الكعبين، والترتيب، والموالاة.",
                    contentEn = "Obligatory elements of Wudu per Surah Al-Ma'idah (5:6): washing the face, arms to elbows, wiping the head, washing feet to ankles, in proper order and continuity."
                ),
                TrustedBookChapter(
                    chapterTitleAr = "أحكام الزكاة وأنصبتها",
                    chapterTitleEn = "Rules of Zakat & Nisab",
                    contentAr = "تجب الزكاة في النقدين (الذهب: ٨٥ غراماً عيار ٢٤، والفضة: ٥٩٥ غراماً) وعروض التجارة إذا بلغت النصاب وحال عليها الحول بمقدار ربع العشر (٢.٥٪)، وتُصرف في المصارف الثمانية المذكورة في سورة التوبة (٦٠).",
                    contentEn = "Zakat becomes obligatory at 2.5% on savings, gold (85g 24K threshold), silver (595g threshold), and trade inventory once held above Nisab for one lunar year."
                ),
                TrustedBookChapter(
                    chapterTitleAr = "أركان الصيام ومستحباته",
                    chapterTitleEn = "Fasting Essentials",
                    contentAr = "الصيام إمساك عن المفطرات من طلوع الفجر الصادق إلى غروب الشمس بنية خالصة لله. ويُسن تعجيل الفطر، وتأخير السحور، والإكثار من القرآن والدعاء والصدقة.",
                    contentEn = "Fasting entails abstaining from breakables from true dawn until sunset with sincere intention, enhanced by pre-dawn Suhoor, prompt Iftar, Quran, and charity."
                )
            )
        )
    )
}
