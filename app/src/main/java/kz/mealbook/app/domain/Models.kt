package kz.mealbook.app.domain

import java.util.Locale

data class Ingredient(val name: String, val measure: String)

data class Meal(
    val id: String,
    val name: String,
    val photo: String = "",
    val category: String = "",
    val area: String = "",
    val instructions: String = "",
    val ingredients: List<Ingredient> = emptyList(),
)

data class ShoppingItem(val key: String, val name: String, val measures: String)

object ShoppingGenerator {
    fun generate(meals: List<Meal>): List<ShoppingItem> =
        meals
            .flatMap { it.ingredients }
            .filter { it.name.isNotBlank() }
            .groupBy { it.name.trim().lowercase(Locale.ROOT) }
            .map { (key, values) ->
                ShoppingItem(
                    key,
                    values.first().name.trim(),
                    values.map { it.measure.trim() }.filter { it.isNotBlank() }.joinToString(" + "),
                )
            }
            .sortedBy { it.key }
}

private fun clean(value: String): String =
    value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "_")

private val translations =
    mapOf(
        "тауық" to "chicken",
        "курица" to "chicken",
        "тауық_еті" to "chicken",
        "күріш" to "rice",
        "рис" to "rice",
        "картоп" to "potato",
        "картофель" to "potato",
        "қызанақ" to "tomato",
        "помидор" to "tomato",
        "жұмыртқа" to "egg",
        "яйцо" to "egg",
        "ірімшік" to "cheese",
        "сыр" to "cheese",
        "пияз" to "onion",
        "лук" to "onion",
        "сәбіз" to "carrot",
        "морковь" to "carrot",
        "сиыр_еті" to "beef",
        "говядина" to "beef",
        "сүт" to "milk",
        "молоко" to "milk",
        "сарымсақ" to "garlic",
        "чеснок" to "garlic",
    )

fun normalizeIngredient(value: String): String = clean(value).let { translations[it] ?: it }

object LocalRecipes {
    private val recipes =
        listOf(
            Meal(
                "local-rice",
                "Көкөніс қосылған күріш",
                category = "Үй асханасы",
                instructions =
                    "Күрішті жуып, қаптамадағы нұсқаулыққа сай пісіріңіз. Сәбіз бен пиязды ұсақтап турап, майға жұмсарғанша қуырыңыз. Дайын күрішті қосып, араластырыңыз.",
                ingredients =
                    listOf(
                        Ingredient("Күріш", "150 г"),
                        Ingredient("Пияз", "1 дана"),
                        Ingredient("Сәбіз", "1 дана"),
                        Ingredient("Өсімдік майы", "1 ас қасық"),
                    ),
            ),
            Meal(
                "local-potato",
                "Картоп пен қызанақ салаты",
                category = "Үй асханасы",
                instructions =
                    "Картопты жуып, жұмсарғанша қайнатыңыз. Суытып, қабығын аршыңыз. Жуылған қызанақ пен картопты тураңыз. Пиязды жұқалап кесіп, май қосып араластырыңыз.",
                ingredients =
                    listOf(
                        Ingredient("Картоп", "3 дана"),
                        Ingredient("Қызанақ", "2 дана"),
                        Ingredient("Пияз", "1 дана"),
                        Ingredient("Өсімдік майы", "1 ас қасық"),
                    ),
            ),
            Meal(
                "local-chicken",
                "Тауық еті мен күріш салаты",
                category = "Үй асханасы",
                instructions =
                    "Жаңа піскен, толық дайын тауық еті мен піскен күрішті пайдаланыңыз. Жуылған қызанақты және тауық етін тураңыз. Барлығын араластырып, бірден ұсыныңыз.",
                ingredients =
                    listOf(
                        Ingredient("Тауық еті", "200 г"),
                        Ingredient("Күріш", "150 г"),
                        Ingredient("Қызанақ", "1 дана"),
                    ),
            ),
        )

    fun search(query: String) =
        recipes.filter { meal -> meal.ingredients.any { normalizeIngredient(it.name) == query } }
}
