package kz.mealbook.app.data

import com.google.gson.JsonObject
import java.util.concurrent.TimeUnit
import kz.mealbook.app.domain.*
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface MealApi {
    @GET("filter.php") suspend fun search(@Query("i") ingredient: String): MealResponse

    @GET("lookup.php") suspend fun detail(@Query("i") id: String): MealResponse
}

data class MealResponse(val meals: List<JsonObject>?)

private fun JsonObject.string(key: String): String =
    get(key)?.takeUnless { it.isJsonNull }?.asString.orEmpty()

fun JsonObject.toMeal(): Meal =
    Meal(
        string("idMeal"),
        string("strMeal"),
        string("strMealThumb"),
        string("strCategory"),
        string("strArea"),
        string("strInstructions"),
        (1..20).mapNotNull { n ->
            string("strIngredient$n")
                .trim()
                .takeIf { it.isNotEmpty() }
                ?.let { Ingredient(it, string("strMeasure$n").trim()) }
        },
    )

object Network {
    val api: MealApi by lazy {
        val client =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(25, TimeUnit.SECONDS)
                .build()
        Retrofit.Builder()
            .baseUrl("https://www.themealdb.com/api/json/v1/1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MealApi::class.java)
    }
}
