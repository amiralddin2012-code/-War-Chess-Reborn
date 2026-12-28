package com.warchess.reborn.campaign

import kotlinx.serialization.Serializable

@Serializable
enum class Biome { DESERT, FOREST, ICE, GRAVEYARD, CATACOMBS }

@Serializable
data class Mission(
    val id: Int,
    val chapter: Int,
    val title: String,
    val biome: Biome,
    val enemyPersonality: String,
    val aiDepth: Int,
    val storyIntro: String,
    val objective: String = "CHECKMATE"
)

object Campaign {
    val missions = listOf(
        Mission(1, 1, "رمال الشمس المحطمة", Biome.DESERT, "TACTICAL", 1,
            "الرقعة القديمة تستيقظ تحت شمس الصحراء."),
        Mission(2, 1, "همسات الغابة الحمراء", Biome.FOREST, "AGGRESSIVE", 2,
            "رماة الإلف ينضمون إليك، لكن السحرة المظلمين يفسدون الغابة."),
        Mission(3, 1, "القسم المتجمد", Biome.ICE, "DEFENSIVE", 2,
            "في القلعة المتجمدة يختبر الملك الليتش صبرك."),
        Mission(4, 2, "سراديب الأوبسيديان", Biome.CATACOMBS, "TACTICAL", 2,
            "ظلال قديمة تحرس الرقعة السفلية."),
        Mission(5, 2, "مقبرة الأبطال", Biome.GRAVEYARD, "AGGRESSIVE", 3,
            "أرواح الفرسان الساقطين تطالب بحقها."),
        Mission(6, 3, "معبد الرمال المتحركة", Biome.DESERT, "TACTICAL", 3,
            "الرمال تتحرك مع كل نقلة."),
        Mission(7, 3, "قلب الغابة", Biome.FOREST, "DEFENSIVE", 3,
            "شجرة الحياة تتوسط الرقعة."),
        Mission(8, 4, "قمة الجليد الأبدي", Biome.ICE, "GRANDMASTER", 3,
            "أقوى ليتش يواجهك."),
        Mission(9, 4, "صالات العرافة", Biome.CATACOMBS, "TACTICAL", 3,
            "العرافة تقرأ مستقبلك."),
        Mission(10, 5, "بوابة الظلال", Biome.GRAVEYARD, "GRANDMASTER", 3,
            "البوابة الأخيرة قبل الملك."),
        Mission(11, 5, "قلب الظلام", Biome.CATACOMBS, "AGGRESSIVE", 3,
            "الملك الأسود يجلس على العرش."),
        Mission(12, 5, "النهاية والبداية", Biome.GRAVEYARD, "GRANDMASTER", 3,
            "مواجهتك الأخيرة.")
    )
    fun byId(id: Int) = missions.firstOrNull { it.id == id }
}
