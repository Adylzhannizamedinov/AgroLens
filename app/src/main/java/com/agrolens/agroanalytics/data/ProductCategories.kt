package com.agrolens.agroanalytics.data

/** Human-readable categories for the FAOSTAT Item values bundled with the coursework dataset. */
object ProductCategories {
    const val ALL = "Все продукты"

    val names: List<String> = listOf(
        ALL,
        "Зерновые",
        "Овощи и бахчевые",
        "Фрукты и ягоды",
        "Мясо и яйца",
        "Молочная продукция",
        "Масличные и технические",
        "Бобовые",
        "Прочее"
    )

    private val groups: Map<String, String> = buildMap {
        listOf("Barley", "Buckwheat", "Maize (corn)", "Millet", "Oats", "Rice", "Rye", "Wheat", "Green corn (maize)")
            .forEach { put(it, "Зерновые") }
        listOf(
            "Cabbages", "Cantaloupes and other melons", "Carrots and turnips", "Chillies and peppers, green (Capsicum spp. and Pimenta spp.)",
            "Cucumbers and gherkins", "Eggplants (aubergines)", "Green garlic", "Onions and shallots, dry (excluding dehydrated)",
            "Onions and shallots, green", "Potatoes", "Tomatoes", "Watermelons", "Other vegetables, fresh n.e.c."
        ).forEach { put(it, "Овощи и бахчевые") }
        listOf(
            "Apples", "Apricots", "Cherries", "Grapes", "Other berries and fruits of the genus vaccinium n.e.c.",
            "Other fruits, n.e.c.", "Peaches and nectarines", "Pears", "Plums and sloes", "Raspberries", "Strawberries"
        ).forEach { put(it, "Фрукты и ягоды") }
        listOf(
            "Hen eggs in shell, fresh", "Horse meat, fresh or chilled (biological)", "Meat of camels, fresh or chilled (biological)",
            "Meat of cattle with the bone, fresh or chilled (biological)", "Meat of chickens, fresh or chilled",
            "Meat of chickens, fresh or chilled (biological)", "Meat of pig with the bone, fresh or chilled (biological)",
            "Meat of sheep, fresh or chilled (biological)"
        ).forEach { put(it, "Мясо и яйца") }
        listOf("Raw milk of camel", "Raw milk of cattle").forEach { put(it, "Молочная продукция") }
        listOf(
            "Cotton lint, ginned", "Linseed", "Rape or colza seed", "Safflower seed", "Seed cotton, unginned", "Sugar beet",
            "Sunflower seed", "Unmanufactured tobacco", "Shorn wool, greasy, including fleece-washed shorn wool"
        ).forEach { put(it, "Масличные и технические") }
        listOf("Lentils, dry", "Other pulses n.e.c.", "Peas, dry", "Soya beans").forEach { put(it, "Бобовые") }
        listOf("Chicory roots", "Natural honey").forEach { put(it, "Прочее") }
    }


    private val labels: Map<String, String> = mapOf(
        "Apples" to "Яблоки",
        "Apricots" to "Абрикосы",
        "Barley" to "Ячмень",
        "Buckwheat" to "Гречиха",
        "Cabbages" to "Капуста",
        "Cantaloupes and other melons" to "Дыни и другие бахчевые",
        "Carrots and turnips" to "Морковь и репа",
        "Cherries" to "Вишня",
        "Chicory roots" to "Корни цикория",
        "Chillies and peppers, green (Capsicum spp. and Pimenta spp.)" to "Перец зелёный",
        "Cotton lint, ginned" to "Хлопок-сырец (волокно)",
        "Cucumbers and gherkins" to "Огурцы и корнишоны",
        "Eggplants (aubergines)" to "Баклажаны",
        "Grapes" to "Виноград",
        "Green corn (maize)" to "Кукуруза зелёная",
        "Green garlic" to "Чеснок зелёный",
        "Hen eggs in shell, fresh" to "Куриные яйца",
        "Horse meat, fresh or chilled (biological)" to "Конина",
        "Lentils, dry" to "Чечевица сухая",
        "Linseed" to "Семена льна",
        "Maize (corn)" to "Кукуруза",
        "Meat of camels, fresh or chilled (biological)" to "Мясо верблюда",
        "Meat of cattle with the bone, fresh or chilled (biological)" to "Говядина на кости",
        "Meat of chickens, fresh or chilled" to "Мясо кур",
        "Meat of chickens, fresh or chilled (biological)" to "Мясо кур (биологический продукт)",
        "Meat of pig with the bone, fresh or chilled (biological)" to "Свинина на кости",
        "Meat of sheep, fresh or chilled (biological)" to "Баранина",
        "Millet" to "Просо",
        "Natural honey" to "Натуральный мёд",
        "Oats" to "Овёс",
        "Onions and shallots, dry (excluding dehydrated)" to "Репчатый лук и шалот",
        "Onions and shallots, green" to "Зелёный лук и шалот",
        "Other berries and fruits of the genus vaccinium n.e.c." to "Другие ягоды рода Vaccinium",
        "Other fruits, n.e.c." to "Прочие фрукты",
        "Other pulses n.e.c." to "Прочие бобовые",
        "Other vegetables, fresh n.e.c." to "Прочие свежие овощи",
        "Peaches and nectarines" to "Персики и нектарины",
        "Pears" to "Груши",
        "Peas, dry" to "Горох сухой",
        "Plums and sloes" to "Сливы и тёрн",
        "Potatoes" to "Картофель",
        "Rape or colza seed" to "Семена рапса",
        "Raspberries" to "Малина",
        "Raw milk of camel" to "Верблюжье молоко",
        "Raw milk of cattle" to "Коровье молоко",
        "Rice" to "Рис",
        "Rye" to "Рожь",
        "Safflower seed" to "Семена сафлора",
        "Seed cotton, unginned" to "Хлопок-сырец (неочищенный)",
        "Shorn wool, greasy, including fleece-washed shorn wool" to "Немытая овечья шерсть",
        "Soya beans" to "Соевые бобы",
        "Strawberries" to "Клубника",
        "Sugar beet" to "Сахарная свёкла",
        "Sunflower seed" to "Семена подсолнечника",
        "Tomatoes" to "Томаты",
        "Unmanufactured tobacco" to "Необработанный табак",
        "Watermelons" to "Арбузы",
        "Wheat" to "Пшеница"
    )

    fun displayName(item: String): String = labels[item] ?: item

    fun categoryOf(item: String): String = groups[item] ?: "Прочее"

    fun categoriesFor(items: List<String>): List<String> =
        listOf(ALL) + names.drop(1).filter { category -> items.any { categoryOf(it) == category } }
}
