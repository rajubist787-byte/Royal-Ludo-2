package com.example.data

data class LocalizedStrings(
    val code: String,
    val label: String,
    val home: String,
    val rooms: String,
    val ranks: String,
    val profile: String,
    val playNow: String,
    val onlinePlayers: String,
    val friendsRoom: String,
    val playOnline: String,
    val vsComputer: String,
    val localPassPlay: String,
    val dailyRewards: String,
    val claimReward: String,
    val claimed: String,
    val settings: String,
    val leaderboard: String,
    val adminPanel: String,
    val createRoom: String,
    val joinRoom: String,
    val matchHistory: String,
    val walletHistory: String
)

object AppStrings {
    val supported = listOf("en", "hi", "es", "ar")

    fun forLang(code: String): LocalizedStrings = when (code) {
        "hi" -> LocalizedStrings(
            code = "hi", label = "हिन्दी",
            home = "होम", rooms = "रूम", ranks = "रैंक", profile = "प्रोफ़ाइल",
            playNow = "अभी खेलें", onlinePlayers = "ऑनलाइन खिलाड़ी",
            friendsRoom = "फ्रेंड्स रूम", playOnline = "ऑनलाइन खेलें",
            vsComputer = "कंप्यूटर के साथ", localPassPlay = "लोकल मल्टीप्लेयर",
            dailyRewards = "दैनिक इनाम", claimReward = "इनाम लें", claimed = "प्राप्त",
            settings = "सेटिंग्स", leaderboard = "लीडरबोर्ड", adminPanel = "एडमिन पैनल",
            createRoom = "रूम बनाएं", joinRoom = "रूम जुड़ें",
            matchHistory = "मैच इतिहास", walletHistory = "कॉइन इतिहास"
        )
        "es" -> LocalizedStrings(
            code = "es", label = "Español",
            home = "Inicio", rooms = "Salas", ranks = "Rango", profile = "Perfil",
            playNow = "Jugar ahora", onlinePlayers = "En línea",
            friendsRoom = "Sala Amigos", playOnline = "Jugar Online",
            vsComputer = "vs Bot", localPassPlay = "Multijugador Local",
            dailyRewards = "Recompensa", claimReward = "Reclamar", claimed = "Listo",
            settings = "Ajustes", leaderboard = "Clasificación", adminPanel = "Panel Admin",
            createRoom = "Crear Sala", joinRoom = "Unirse",
            matchHistory = "Historial", walletHistory = "Monedas"
        )
        "ar" -> LocalizedStrings(
            code = "ar", label = "العربية",
            home = "الرئيسية", rooms = "الغرف", ranks = "الترتيب", profile = "الملف",
            playNow = "العب الآن", onlinePlayers = "لاعبون متصلون",
            friendsRoom = "غرفة الأصدقاء", playOnline = "لعب أونلاين",
            vsComputer = "ضد الكمبيوتر", localPassPlay = "لعب محلي",
            dailyRewards = "المكافآت", claimReward = "استلم", claimed = "تم الاستلام",
            settings = "الإعدادات", leaderboard = "المتصدرون", adminPanel = "لوحة الإدارة",
            createRoom = "إنشاء غرفة", joinRoom = "انضمام",
            matchHistory = "السجل", walletHistory = "سجل العملات"
        )
        else -> LocalizedStrings(
            code = "en", label = "English",
            home = "Home", rooms = "Rooms", ranks = "Ranks", profile = "Profile",
            playNow = "Play Now", onlinePlayers = "Online Players",
            friendsRoom = "Friends Room", playOnline = "Play Online",
            vsComputer = "vs Computer", localPassPlay = "Local Multiplayer",
            dailyRewards = "Daily Rewards", claimReward = "Claim Reward", claimed = "Claimed",
            settings = "Settings", leaderboard = "Leaderboard", adminPanel = "Admin",
            createRoom = "Create Room", joinRoom = "Join Room",
            matchHistory = "Match History", walletHistory = "Coin Ledger"
        )
    }
}
