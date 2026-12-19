package kz.mealbook.app.data

import androidx.room.*
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kz.mealbook.app.domain.Meal

@Entity(tableName = "recipes")
data class RecipeEntity(@PrimaryKey val id: String, val json: String, val saved: Boolean = false)

@Entity(tableName = "search_cache", primaryKeys = ["query", "mealId"])
data class SearchEntity(val query: String, val mealId: String, val position: Int)

@Entity(tableName = "search_history") data class SearchHistory(@PrimaryKey val query: String)

@Entity(tableName = "shopping_checks") data class CheckEntity(@PrimaryKey val key: String)

@Dao
interface MealDao {
    @Query("SELECT * FROM recipes WHERE saved = 1 ORDER BY id")
    fun saved(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id") suspend fun find(id: String): RecipeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(row: RecipeEntity): Long

    @Query("UPDATE recipes SET json = :json WHERE id = :id")
    suspend fun updateJson(id: String, json: String)

    @Query("UPDATE recipes SET saved = :saved WHERE id = :id")
    suspend fun markSaved(id: String, saved: Boolean)

    @Query(
        "SELECT recipes.* FROM recipes INNER JOIN search_cache ON recipes.id = search_cache.mealId WHERE search_cache.`query` = :query ORDER BY search_cache.position"
    )
    suspend fun cached(query: String): List<RecipeEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM search_history WHERE `query` = :query)")
    suspend fun hasSearch(query: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun history(row: SearchHistory)

    @Query("DELETE FROM search_cache WHERE `query` = :query") suspend fun clearSearch(query: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(rows: List<SearchEntity>)

    @Query("SELECT * FROM shopping_checks") fun checks(): Flow<List<CheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun check(row: CheckEntity)

    @Query("DELETE FROM shopping_checks WHERE `key` = :key") suspend fun uncheck(key: String)

    @Query("DELETE FROM shopping_checks") suspend fun clearChecks()
}

@Database(
    entities = [RecipeEntity::class, SearchEntity::class, SearchHistory::class, CheckEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MealDatabase : RoomDatabase() {
    abstract fun dao(): MealDao
}

private val gson = Gson()

fun RecipeEntity.meal(): Meal = gson.fromJson(json, Meal::class.java)

fun Meal.entity(): RecipeEntity = RecipeEntity(id, gson.toJson(this))
