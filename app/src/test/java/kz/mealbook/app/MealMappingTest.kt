package kz.mealbook.app

import com.google.gson.Gson
import com.google.gson.JsonObject
import kz.mealbook.app.data.*
import kz.mealbook.app.domain.Ingredient
import org.junit.Assert.*
import org.junit.Test

class MealMappingTest {
    @Test
    fun nullResultsAreEmpty() {
        val data = Gson().fromJson("""{"meals":null}""", MealResponse::class.java)
        assertTrue(data.meals.orEmpty().isEmpty())
    }

    @Test
    fun skipsGapsAndReadsLastIngredient() {
        val json =
            JsonObject().apply {
                addProperty("strIngredient1", "  ")
                addProperty("strIngredient20", "Rice ")
                addProperty("strMeasure20", " 100 g")
            }
        assertEquals(listOf(Ingredient("Rice", "100 g")), json.toMeal().ingredients)
    }

    @Test
    fun missingMeasureIsSafe() {
        val json = JsonObject().apply { addProperty("strIngredient2", "Salt") }
        assertEquals(Ingredient("Salt", ""), json.toMeal().ingredients.single())
    }
}
