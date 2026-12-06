package com.example.model

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CreativeMode(
    val id: String,
    val promptDirective: String,
    val requiresInputPhoto: Boolean = false
) {
    MODE_3D(
        id = "MODE_3D",
        promptDirective = "Transform into a high-detail stylized 3D animated character render with volumetric studio rim lighting, Pixar/Unreal Engine 5 subsurface scattering, crisp textures."
    ),
    MODE_CARTOON(
        id = "MODE_CARTOON",
        promptDirective = "Transform into a vibrant modern anime and clean vector-cel-shaded cartoon illustration with expressive linework and vivid cinematic colors."
    ),
    MODE_PORTRAIT(
        id = "MODE_PORTRAIT",
        promptDirective = "Apply luxury professional portrait photography retouching: Hasselblad medium-format look, soft key light, subtle bokeh studio backdrop, natural skin texture, crisp eyes."
    ),
    MODE_FASHION(
        id = "MODE_FASHION",
        promptDirective = "Transform into a high-fashion editorial magazine photoshoot with designer styling, dramatic studio lighting, crisp fabric textures, and Vogue aesthetic."
    ),
    MODE_FANTASY(
        id = "MODE_FANTASY",
        promptDirective = "Reimagine inside an epic futuristic & fantasy world with glowing ethereal particles, cosmic skies, cinematic atmosphere, and ultra-detailed fantasy styling."
    ),
    MODE_BACKGROUND(
        id = "MODE_BACKGROUND",
        promptDirective = "Seamlessly replace only the background environment with realistic perspective, matching shadows, reflections, and natural ambient lighting on the subject.",
        requiresInputPhoto = true
    ),
    MODE_AI_ART(
        id = "MODE_AI_ART",
        promptDirective = "Create breathtaking digital concept art with museum-grade composition, dramatic lighting, rich color harmony, and intricate artistic detail."
    ),
    MODE_CUSTOM(
        id = "MODE_CUSTOM",
        promptDirective = "Apply the user's requested photo transformation seamlessly with photorealistic lighting and high fidelity."
    );

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        MODE_3D -> when (lang) {
            AppLanguage.EN -> "3D Character"
            AppLanguage.UZ -> "3D Qahramon"
            AppLanguage.RU -> "3D Персонаж"
        }
        MODE_CARTOON -> when (lang) {
            AppLanguage.EN -> "Cartoon & Anime"
            AppLanguage.UZ -> "Multfilm & Anime"
            AppLanguage.RU -> "Мульт и Аниме"
        }
        MODE_PORTRAIT -> when (lang) {
            AppLanguage.EN -> "Portrait Studio"
            AppLanguage.UZ -> "Portret Studiyasi"
            AppLanguage.RU -> "Портрет Студия"
        }
        MODE_FASHION -> when (lang) {
            AppLanguage.EN -> "Fashion Studio"
            AppLanguage.UZ -> "Moda Studiyasi"
            AppLanguage.RU -> "Фэшн Студия"
        }
        MODE_FANTASY -> when (lang) {
            AppLanguage.EN -> "Fantasy World"
            AppLanguage.UZ -> "Fantastik Dunyo"
            AppLanguage.RU -> "Фэнтези Мир"
        }
        MODE_BACKGROUND -> when (lang) {
            AppLanguage.EN -> "Background"
            AppLanguage.UZ -> "Fon Almashtirish"
            AppLanguage.RU -> "Смена фона"
        }
        MODE_AI_ART -> when (lang) {
            AppLanguage.EN -> "AI Art Generator"
            AppLanguage.UZ -> "AI San'at"
            AppLanguage.RU -> "AI Арт"
        }
        MODE_CUSTOM -> when (lang) {
            AppLanguage.EN -> "Custom Prompt"
            AppLanguage.UZ -> "Erkin Prompt"
            AppLanguage.RU -> "Свой промпт"
        }
    }

    companion object {
        val studioModes: List<CreativeMode> = listOf(
            MODE_3D,
            MODE_CARTOON,
            MODE_PORTRAIT,
            MODE_FASHION,
            MODE_FANTASY,
            MODE_BACKGROUND,
            MODE_AI_ART
        )

        fun fromId(raw: String?): CreativeMode =
            entries.firstOrNull { it.name == raw } ?: MODE_CUSTOM
    }
}

data class ReadyPromptPreset(
    val id: String,
    val mode: CreativeMode,
    val titleEn: String,
    val titleUz: String,
    val titleRu: String,
    val promptEn: String,
    val promptUz: String,
    val promptRu: String
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> titleEn
        AppLanguage.UZ -> titleUz
        AppLanguage.RU -> titleRu
    }

    fun prompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> promptEn
        AppLanguage.UZ -> promptUz
        AppLanguage.RU -> promptRu
    }
}

object ReadyPromptsCatalog {
    val presets: List<ReadyPromptPreset> = listOf(
        ReadyPromptPreset(
            id = "cyber_outfit",
            mode = CreativeMode.MODE_FASHION,
            titleEn = "Cyberpunk Outfit",
            titleUz = "Kiberpank Libos",
            titleRu = "Киберпанк образ",
            promptEn = "Change outfit to a sleek futuristic black & neon violet cyberpunk techwear jacket in rainy Tokyo neon street lighting",
            promptUz = "Kiyimni yomg'irli Tokio neon ko'chasi yorug'ligida zamonaviy qora va binafsha kiberpank kurtkaga almashtiring",
            promptRu = "Смени одежду на футуристичную чёрную куртку в стиле киберпанк с неоново-фиолетовыми деталями на ночной улице Токио"
        ),
        ReadyPromptPreset(
            id = "pixar_3d",
            mode = CreativeMode.MODE_3D,
            titleEn = "3D Stylized Hero",
            titleUz = "3D Qahramon",
            titleRu = "3D Герой",
            promptEn = "Turn into a charming 3D animated movie character with soft cinematic rim lights and rich textures",
            promptUz = "Yumshoq kinematografik yorug'lik va boy teksturali jozibali 3D animatsion film qahramoniga aylantiring",
            promptRu = "Преврати в стилизованного 3D-персонажа анимационного фильма с мягким студийным светом"
        ),
        ReadyPromptPreset(
            id = "anime_studio",
            mode = CreativeMode.MODE_CARTOON,
            titleEn = "Anime Portrait",
            titleUz = "Anime Portret",
            titleRu = "Аниме портрет",
            promptEn = "Redraw in luminous Makoto Shinkai anime style with glowing sunset clouds and crisp highlights",
            promptUz = "Yorqin quyosh botishi bulutlari va tiniq yorug'lik bilan yuqori sifatli anime uslubida chizing",
            promptRu = "Перерисуй в ярком стиле современного аниме с сияющим закатным небом и выразительными бликами"
        ),
        ReadyPromptPreset(
            id = "exec_portrait",
            mode = CreativeMode.MODE_PORTRAIT,
            titleEn = "Executive Studio",
            titleUz = "Biznes Studiya",
            titleRu = "Бизнес портрет",
            promptEn = "Change outfit to a tailored dark charcoal suit, place in a luxury dark architectural studio with dramatic Rembrandt lighting",
            promptUz = "Kiyimni klassik to'q kulrang kostyumga o'zgartiring, hashamatli qorong'i studiya foni va professional yoritish qo'shing",
            promptRu = "Переодень в строгий тёмный деловой костюм, помести в премиальную тёмную студию со студийным светом"
        ),
        ReadyPromptPreset(
            id = "swiss_alps_bg",
            mode = CreativeMode.MODE_BACKGROUND,
            titleEn = "Alpine Golden Hour",
            titleUz = "Alp Tog'lari",
            titleRu = "Альпы на закате",
            promptEn = "Replace the background with snow-capped Swiss Alps at golden hour sunset with warm natural rim light on the subject",
            promptUz = "Orqa fonni oltin quyosh botishidagi qorli Alp tog'lariga almashtiring va tabiiy iliq yorug'lik qo'shing",
            promptRu = "Замени фон на заснеженные Швейцарские Альпы на закате с тёплым естественным освещением"
        ),
        ReadyPromptPreset(
            id = "fantasy_mage",
            mode = CreativeMode.MODE_FANTASY,
            titleEn = "Cosmic Fantasy",
            titleUz = "Kosmik Fantaziya",
            titleRu = "Космос Фэнтези",
            promptEn = "Place in an enchanted obsidian crystal citadel with floating neon cyan runes and swirling nebula sky",
            promptUz = "Uchib yuruvchi neon ko'k runalar va galaktika osmoni ostidagi sehrli billur qal'aga joylashtiring",
            promptRu = "Помести в магическую обсидиановую цитадель с парящими неоновыми рунами и звёздной туманностью"
        ),
        ReadyPromptPreset(
            id = "clean_remove",
            mode = CreativeMode.MODE_CUSTOM,
            titleEn = "Clean & Enhance",
            titleUz = "Tozalash va Sifat",
            titleRu = "Улучшить и очистить",
            promptEn = "Remove distracting background people and clutter, enhance sharpness, cinematic color grading, and balanced HDR lighting",
            promptUz = "Orqa fondagi ortiqcha odamlar va buyumlarni olib tashlang, aniqlik va kinematografik ranglarni kuchaytiring",
            promptRu = "Удали лишних людей и объекты на фоне, улучши резкость, цветокоррекцию и кинематографический свет"
        )
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = "user",
    val status: String = "active",
    val preferredLanguage: String = "en",
    val totalGenerations: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdminRole: Boolean get() = role == "admin"
    val isSuspended: Boolean get() = status == "suspended"
}

@Keep
@IgnoreExtraProperties
data class StudioCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val userEmail: String = "",
    val mode: String = CreativeMode.MODE_CUSTOM.name,
    val prompt: String = "",
    val preserveFace: Boolean = true,
    val hasOriginalInput: Boolean = false,
    val localOriginalPath: String? = null,
    val localEditedPath: String? = null,
    val editedThumbnailBase64: String = "",
    val originalThumbnailBase64: String? = null,
    val moderationStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val creativeMode: CreativeMode get() = CreativeMode.fromId(mode)
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
