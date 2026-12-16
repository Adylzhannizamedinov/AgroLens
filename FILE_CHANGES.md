# AgroLens — карта изменений файлов

Этот документ нужен, чтобы понимать, где находится каждая функция. Пути указаны относительно корня `AgroLensAndroid/`.

## Android-код

| Файл | Действие | Что находится внутри |
|---|---|---|
| `app/src/main/java/com/agrolens/agroanalytics/MainActivity.kt` | Изменён | Главная навигация и пользовательские экраны; полный каталог без ограничения 35 позиций; поиск RU/EN; фильтры; выбор доступных лет; профиль; переход в подписки и админку; запись использованных анализов. Здесь же заменить placeholder ФИО. |
| `app/src/main/java/com/agrolens/agroanalytics/data/AgroData.kt` | Изменён | Загрузка CSV, расчёты, доступные годы по каждому продукту и период наблюдений. |
| `app/src/main/java/com/agrolens/agroanalytics/data/ProductCategories.kt` | Создан | 58 русских названий продуктов и тематические категории. |
| `app/src/main/java/com/agrolens/agroanalytics/data/LocalStore.kt` | Изменён | Избранное и история с отдельным локальным пространством для каждого профиля. |
| `app/src/main/java/com/agrolens/agroanalytics/data/DemoAccountStore.kt` | Создан/обновлён | Учебные аккаунты, PBKDF2-хеширование паролей, роли, лимиты, тарифы, продление/переход на Free, `SIMULATED_NO_CHARGE`, реестр анализов, операции и журнал. Всё локально на устройстве. |
| `app/src/main/java/com/agrolens/agroanalytics/data/SubscriptionPolicy.kt` | Создан | Единая тестируемая политика цен и сроков: месячные/годовые цены, добавление периода при продлении и начало нового периода при смене тарифа. |
| `app/src/main/java/com/agrolens/agroanalytics/ui/AgroTheme.kt` | Создан | Единая зелёная цветовая тема Material 3. |
| `app/src/main/java/com/agrolens/agroanalytics/ui/subscription/SubscriptionScreen.kt` | Создан/обновлён | Free/Premium/Enterprise, тарифные карточки, срок действия, переход на Free, история демонстрационных операций. |
| `app/src/main/java/com/agrolens/agroanalytics/ui/subscription/SubscriptionCheckoutDialog.kt` | Создан | Отдельное окно оформления в стиле исходного desktop-сценария: выбор месяца/года, сводка тарифа, итоговая сумма, подтверждение checkbox; без карты и реального списания. |
| `app/src/main/java/com/agrolens/agroanalytics/ui/admin/AdminPanelScreen.kt` | Создан | Обзор счётчиков, пользователи, поиск, блокировка, смена тарифа, вкладка анализов, демонстрационные операции и журнал действий. |
| `app/src/main/res/drawable/ic_agrolens.xml` | Создан | Собственная векторная иконка. |
| `app/src/test/java/com/agrolens/agroanalytics/data/AgroDataRepositoryTest.kt` | Создан | Unit-тесты для доступных лет и расчёта аналитики. Запускать через Android Studio/Gradle. |
| `app/src/test/java/com/agrolens/agroanalytics/data/SubscriptionPolicyTest.kt` | Создан | Unit-тесты цен, месячного/годового периода, продления и смены тарифа. |
| `app/build.gradle.kts` | Изменён | Зависимости Compose/Material 3 и JUnit; compileSdk 35, minSdk 24, targetSdk 35; versionName 2.1.0. |
| `.github/workflows/android-ci.yml` | Создан | GitHub Actions: Gradle 8.9, JDK 17, сборка debug APK и публикация его как CI artifact. |

## Документация и сдача

- `README.md` — описание проекта, запуск, данные, демо-аккаунт, ограничения и сборка APK.
- `COURSEWORK_CHECKLIST.md` — контрольный перечень требований преподавателя.
- `TEST_AND_APK_GUIDE.md` — сценарии проверки и сборки APK/Release.
- `SCREEN_RECORDING_GUIDE.md` — сценарий видеозаписи для презентации.
- `PROJECT_HANDOFF_GEMINI.md` — полный технический контекст для новой сессии AI.
- `CONTINUE_WITH_CHATGPT_OR_GEMINI.md` — как продолжать, если закончился лимит ChatGPT, в том числе готовый prompt для Gemini.
- `coursework/AgroLens_Report_Draft.docx` — редактируемый проект отчёта.
- `coursework/AgroLens_Presentation.pptx` — редактируемая презентация; на слайде 9 нужно вставить настоящую запись экрана.
- `coursework/Требования_к_курсовой.docx` — копия требований, предоставленных пользователем.

## Что намеренно НЕ добавлено

- Supabase/Firebase или удалённый сервер.
- Реальная банковская оплата, ввод номера карты или CVV.
- Глобальный подсчёт пользователей всех установок.

Это сделано специально для автономной демонстрационной курсовой версии. Детали и ограничения описаны в README и отчёте.
