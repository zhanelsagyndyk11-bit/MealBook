package kz.mealbook.app

import kz.mealbook.app.domain.*
import org.junit.Assert.*
import org.junit.Test

class ShoppingGeneratorTest {
    @Test
    fun emptyBasket() {
        assertTrue(ShoppingGenerator.generate(emptyList()).isEmpty())
    }

    @Test
    fun mergesCaseInsensitive() {
        val a = Meal("1", "A", ingredients = listOf(Ingredient(" Tomato ", "2")))
        val b =
            Meal(
                "2",
                "B",
                ingredients = listOf(Ingredient("tomato", "3"), Ingredient("Rice", "1 cup")),
            )
        val items = ShoppingGenerator.generate(listOf(a, b))
        assertEquals(2, items.size)
        assertEquals("2 + 3", items.last().measures)
    }

    @Test
    fun ignoresBlankNames() {
        assertTrue(
            ShoppingGenerator.generate(
                    listOf(Meal("1", "A", ingredients = listOf(Ingredient(" ", "1"))))
                )
                .isEmpty()
        )
    }

    @Test
    fun normalizesSearch() {
        assertEquals("chicken_breast", normalizeIngredient(" Chicken  Breast "))
    }

    @Test
    fun kazakhQuery() {
        assertEquals("rice", normalizeIngredient("  КҮРІШ "))
    }

    @Test
    fun russianQuery() {
        assertEquals("chicken", normalizeIngredient("Курица"))
    }

    @Test
    fun blankQuery() {
        assertEquals("", normalizeIngredient("  "))
    }

    @Test
    fun mixedUnits() {
        val meal =
            Meal(
                "1",
                "A",
                ingredients = listOf(Ingredient("Rice", "150 g"), Ingredient("rice", "1 cup")),
            )
        assertEquals("150 g + 1 cup", ShoppingGenerator.generate(listOf(meal)).single().measures)
    }

    @Test
    fun offlineRice() {
        assertEquals(2, LocalRecipes.search("rice").size)
    }

    @Test
    fun offlineUnknown() {
        assertTrue(LocalRecipes.search("xyz123").isEmpty())
    }

    @Test
    fun offlineRecipeDetails() {
        assertTrue(LocalRecipes.search("chicken").single().instructions.isNotBlank())
    }

    @Test
    fun missingMeasure() {
        val meal = Meal("1", "A", ingredients = listOf(Ingredient("Salt", " ")))
        assertEquals("", ShoppingGenerator.generate(listOf(meal)).single().measures)
    }
}
