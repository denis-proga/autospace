package com.autospace.app

internal data class ProfilePhotoStrings(
    val upload: String,
    val replace: String,
    val photo: String,
    val remove: String,
    val hint: String,
    val tooLarge: String,
    val badImage: String
)

internal fun profilePhotoStrings(language: Language): ProfilePhotoStrings = when (language) {
    Language.RUSSIAN -> ProfilePhotoStrings(
        "Добавить фото", "Заменить фото", "Фото", "Удалить фото", "JPEG или PNG, до 8 МБ. Фото видно в рейтинге.",
        "Фото больше 8 МБ.", "Выберите читаемое фото в формате JPEG или PNG."
    )
    Language.ENGLISH -> ProfilePhotoStrings(
        "Add photo", "Replace photo", "Photo", "Remove photo", "JPEG or PNG, up to 8 MB. Your photo is visible on the leaderboard.",
        "The photo is over 8 MB.", "Choose a readable JPEG or PNG photo."
    )
    Language.SPANISH -> ProfilePhotoStrings(
        "Añadir foto", "Cambiar foto", "Foto", "Quitar foto", "JPEG o PNG, hasta 8 MB. Tu foto es visible en la clasificación.",
        "La foto supera los 8 MB.", "Elige una imagen JPEG o PNG válida."
    )
    Language.GERMAN -> ProfilePhotoStrings(
        "Foto hinzufügen", "Foto ändern", "Foto", "Foto entfernen", "JPEG oder PNG, bis zu 8 MB. Dein Foto ist in der Rangliste sichtbar.",
        "Das Foto ist größer als 8 MB.", "Wähle ein gültiges JPEG- oder PNG-Foto."
    )
    Language.UKRAINIAN -> ProfilePhotoStrings(
        "Додати фото", "Замінити фото", "Фото", "Видалити фото", "JPEG або PNG, до 8 МБ. Фото видно в рейтингу.",
        "Фото перевищує 8 МБ.", "Виберіть дійсне фото у форматі JPEG або PNG."
    )
}

/** Строки экрана профиля. Отдельный класс: в AppStrings уже 245 полей, лимит JVM исчерпан. */
internal class ProfileStrings(
    val title: String,
    val accountSection: String,
    val usernameLabel: String,
    val emailLabel: String,
    val licenseSection: String,
    val statusActive: String,
    val statusDemo: String,
    val statusExpired: String,
    val statusFriend: String,
    val statusBlocked: String,
    val daysLeft: (Int) -> String,
    val until: (String) -> String,
    val demoLeft: (Int, Int) -> String,
    val giftNote: String,
    val extend: String,
    val buy: String,
    val languageSection: String,
    val statsSection: String,
    val statsTests: String,
    val statsAverage: String,
    val statsNone: String,
    val logout: String,
    val avatarSection: String,
    val edit: String,
    val save: String,
    val cancel: String,
    val nameTaken: String,
    val nameBad: String,
)

private val ProfRu = ProfileStrings(
    title = "Профиль",
    accountSection = "Аккаунт",
    usernameLabel = "Имя пользователя",
    emailLabel = "Почта",
    licenseSection = "Доступ",
    statusActive = "Активен",
    statusDemo = "Бесплатный доступ",
    statusExpired = "Срок истёк",
    statusFriend = "Бессрочный доступ",
    statusBlocked = "Заблокирован",
    daysLeft = { n -> "осталось дней: $n" },
    until = { d -> "до $d" },
    demoLeft = { used, total -> "открыто тестов: $used из $total" },
    giftNote = "Сейчас все тесты открыты бесплатно",
    extend = "Продлить доступ",
    buy = "Открыть все тесты",
    languageSection = "Язык",
    statsSection = "Коротко о прогрессе",
    statsTests = "Тестов пройдено",
    statsAverage = "Средний результат",
    statsNone = "Пока нет пройденных тестов",
    logout = "Выйти из аккаунта",
    avatarSection = "Аватар",
    edit = "Изменить",
    save = "Сохранить",
    cancel = "Отмена",
    nameTaken = "Это имя уже занято",
    nameBad = "От 3 до 20 символов: буквы, цифры, точка, дефис, подчёркивание",
)

private val ProfEn = ProfileStrings(
    title = "Profile",
    accountSection = "Account",
    usernameLabel = "Username",
    emailLabel = "Email",
    licenseSection = "Access",
    statusActive = "Active",
    statusDemo = "Free access",
    statusExpired = "Expired",
    statusFriend = "Unlimited access",
    statusBlocked = "Blocked",
    daysLeft = { n -> "days left: $n" },
    until = { d -> "until $d" },
    demoLeft = { used, total -> "tests opened: $used of $total" },
    giftNote = "All tests are open for free right now",
    extend = "Extend access",
    buy = "Open all tests",
    languageSection = "Language",
    statsSection = "Progress at a glance",
    statsTests = "Tests passed",
    statsAverage = "Average score",
    statsNone = "No tests taken yet",
    logout = "Log out",
    avatarSection = "Avatar",
    edit = "Edit",
    save = "Save",
    cancel = "Cancel",
    nameTaken = "That name is already taken",
    nameBad = "3 to 20 characters: letters, digits, dot, hyphen, underscore",
)

private val ProfEs = ProfileStrings(
    title = "Perfil",
    accountSection = "Cuenta",
    usernameLabel = "Nombre de usuario",
    emailLabel = "Correo",
    licenseSection = "Acceso",
    statusActive = "Activo",
    statusDemo = "Acceso gratuito",
    statusExpired = "Caducado",
    statusFriend = "Acceso ilimitado",
    statusBlocked = "Bloqueado",
    daysLeft = { n -> "días restantes: $n" },
    until = { d -> "hasta el $d" },
    demoLeft = { used, total -> "tests abiertos: $used de $total" },
    giftNote = "Ahora todos los tests están abiertos gratis",
    extend = "Ampliar acceso",
    buy = "Abrir todos los tests",
    languageSection = "Idioma",
    statsSection = "Resumen del progreso",
    statsTests = "Tests aprobados",
    statsAverage = "Resultado medio",
    statsNone = "Aún no has hecho ningún test",
    logout = "Cerrar sesión",
    avatarSection = "Avatar",
    edit = "Editar",
    save = "Guardar",
    cancel = "Cancelar",
    nameTaken = "Ese nombre ya está ocupado",
    nameBad = "De 3 a 20 caracteres: letras, números, punto, guion, guion bajo",
)

private val ProfDe = ProfileStrings(
    title = "Profil",
    accountSection = "Konto",
    usernameLabel = "Benutzername",
    emailLabel = "E-Mail",
    licenseSection = "Zugang",
    statusActive = "Aktiv",
    statusDemo = "Kostenloser Zugang",
    statusExpired = "Abgelaufen",
    statusFriend = "Unbegrenzter Zugang",
    statusBlocked = "Gesperrt",
    daysLeft = { n -> "verbleibende Tage: $n" },
    until = { d -> "bis $d" },
    demoLeft = { used, total -> "geöffnete Tests: $used von $total" },
    giftNote = "Gerade sind alle Tests kostenlos offen",
    extend = "Zugang verlängern",
    buy = "Alle Tests freischalten",
    languageSection = "Sprache",
    statsSection = "Fortschritt kurz",
    statsTests = "Tests bestanden",
    statsAverage = "Durchschnitt",
    statsNone = "Noch keine Tests gemacht",
    logout = "Abmelden",
    avatarSection = "Avatar",
    edit = "Ändern",
    save = "Speichern",
    cancel = "Abbrechen",
    nameTaken = "Dieser Name ist schon vergeben",
    nameBad = "3 bis 20 Zeichen: Buchstaben, Ziffern, Punkt, Bindestrich, Unterstrich",
)

private val ProfUk = ProfileStrings(
    title = "Профіль",
    accountSection = "Акаунт",
    usernameLabel = "Імʼя користувача",
    emailLabel = "Пошта",
    licenseSection = "Доступ",
    statusActive = "Активний",
    statusDemo = "Безкоштовний доступ",
    statusExpired = "Строк минув",
    statusFriend = "Безстроковий доступ",
    statusBlocked = "Заблоковано",
    daysLeft = { n -> "залишилось днів: $n" },
    until = { d -> "до $d" },
    demoLeft = { used, total -> "відкрито тестів: $used з $total" },
    giftNote = "Зараз усі тести відкриті безкоштовно",
    extend = "Продовжити доступ",
    buy = "Відкрити всі тести",
    languageSection = "Мова",
    statsSection = "Коротко про прогрес",
    statsTests = "Тестів пройдено",
    statsAverage = "Середній результат",
    statsNone = "Поки немає пройдених тестів",
    logout = "Вийти з акаунта",
    avatarSection = "Аватар",
    edit = "Змінити",
    save = "Зберегти",
    cancel = "Скасувати",
    nameTaken = "Це імʼя вже зайняте",
    nameBad = "Від 3 до 20 символів: літери, цифри, крапка, дефіс, підкреслення",
)

/** Язык определяется по самим строкам интерфейса, поэтому не зависит от формата кода языка. */
internal fun profileStrings(strings: AppStrings): ProfileStrings = when (strings.botGreeting) {
    EnglishStrings.botGreeting -> ProfEn
    SpanishStrings.botGreeting -> ProfEs
    GermanStrings.botGreeting -> ProfDe
    UkrainianStrings.botGreeting -> ProfUk
    else -> ProfRu
}
