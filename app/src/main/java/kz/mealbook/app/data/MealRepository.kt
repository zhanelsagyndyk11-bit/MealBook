package kz.mealbook.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kz.mealbook.app.domain.*

data class SearchResult(val meals: List<Meal>, val notice: String? = null)

class MealRepository(private val db: MealDatabase, private val api: MealApi) {
    private val dao = db.dao()
    val saved = dao.saved().map { rows -> rows.map { it.meal() } }
    val checks = dao.checks().map { rows -> rows.map { it.key }.toSet() }

    suspend fun cached(query: String): List<Meal> =
        LocalRecipes.search(query) + dao.cached(query).map { it.meal() }

    suspend fun search(query: String): SearchResult {
        return try {
            val result =
                api.search(query)
                    .meals
                    .orEmpty()
                    .map { it.toMeal() }
                    .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                    .distinctBy { it.id }
            db.withTransaction {
                result.forEach { dao.insert(it.entity()) }
                dao.clearSearch(query)
                dao.insertSearch(
                    result.mapIndexed { index, meal -> SearchEntity(query, meal.id, index) }
                )
                dao.history(SearchHistory(query))
            }
            SearchResult(cached(query))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallback = cached(query)
            SearchResult(
                fallback,
                if (fallback.any { it.id.startsWith("local-") })
                    "Желі қолжетімсіз. Жергілікті рецепттер көрсетілді."
                else if (dao.hasSearch(query)) "Байланыс жоқ. Кэштегі нәтиже көрсетілді."
                else "Интернетке қосылып, қайта іздеңіз.",
            )
        }
    }

    suspend fun detail(id: String): Meal {
        val old = dao.find(id)?.meal()
        if (old != null && old.ingredients.isNotEmpty() && old.instructions.isNotBlank()) return old
        val full = api.detail(id).meals?.firstOrNull()?.toMeal() ?: error("Рецепт табылмады")
        require(
            full.id == id &&
                full.name.isNotBlank() &&
                full.ingredients.isNotEmpty() &&
                full.instructions.isNotBlank()
        )
        db.withTransaction {
            dao.insert(full.entity())
            dao.updateJson(id, full.entity().json)
        }
        return full
    }

    suspend fun save(meal: Meal, saved: Boolean) {
        db.withTransaction {
            dao.insert(meal.entity())
            if (meal.ingredients.isNotEmpty()) dao.updateJson(meal.id, meal.entity().json)
            dao.markSaved(meal.id, saved)
            ShoppingGenerator.generate(listOf(meal)).forEach { dao.uncheck(it.key) }
        }
    }

    suspend fun setChecked(key: String, checked: Boolean) {
        if (checked) dao.check(CheckEntity(key)) else dao.uncheck(key)
    }

    suspend fun clearChecks() = dao.clearChecks()
}
