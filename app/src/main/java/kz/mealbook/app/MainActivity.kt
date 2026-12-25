package kz.mealbook.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import coil.compose.AsyncImage
import kz.mealbook.app.data.*
import kz.mealbook.app.domain.*
import kz.mealbook.app.ui.*

class MainActivity : ComponentActivity() {
    companion object {
        @Volatile private var shared: MealDatabase? = null
        private fun database(context: android.content.Context): MealDatabase =
            shared ?: synchronized(this) {
                shared ?: Room.databaseBuilder(context.applicationContext, MealDatabase::class.java, "mealbook.db")
                    .build().also { shared = it }
            }
    }
    private val db by lazy { database(applicationContext) }
    private val vm by
        viewModels<MealViewModel> {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MealViewModel(MealRepository(db, Network.api)) as T
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MealTheme { MealApp(vm, db) } }
    }
}

private val Green = Color(0xFF36644E)

@Composable
fun MealTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            lightColorScheme(
                primary = Green,
                secondary = Color(0xFFB65F38),
                background = Color(0xFFFFF9F1),
                surface = Color(0xFFFFFDF9),
                onSurface = Color(0xFF252B25),
            ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealApp(vm: MealViewModel, db: MealDatabase) {
    var kitchen by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(0) }
    if (kitchen) {
        Kitchen(db) { kitchen = false }
        return
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val shopping by vm.shopping.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val searchNow = {
        focus.clearFocus()
        vm.search()
    }
    val meal = state.selected
    BackHandler(meal != null) { vm.close() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (meal == null) "MealBook" else "Рецепт", fontWeight = FontWeight.Bold)
                },
                actions = { if (meal == null) Button(onClick = { kitchen = true }) { Text("Асүй +") } },
                navigationIcon = { if (meal != null) TextButton(onClick = vm::close) { Text("←") } },
            )
        },
        bottomBar = {
            if (meal == null)
                NavigationBar {
                    listOf("Іздеу", "Кітап", "Сатып алу").forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = {
                                focus.clearFocus()
                                tab = index
                            },
                            icon = {
                                Text(
                                    listOf("🔍", "♡", "✓")[index],
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            },
                            label = { Text(title) },
                        )
                    }
                }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (meal != null) {
                RecipeDetail(
                    meal,
                    state,
                    saved.any { it.id == meal.id },
                    { vm.save(meal, !saved.any { it.id == meal.id }) },
                    { vm.open(meal) },
                )
            } else {
                if (state.notice?.startsWith("Сақтау қатесі") == true && tab != 0)
                    Text(state.notice.orEmpty(), color = MaterialTheme.colorScheme.error)
                when (tab) {
                    0 -> {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            item(key = "header") {
                                Column {
                                    Text(
                                        "Бүгін не дайындаймыз?",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "Өнімді таңдаңыз немесе атауын енгізіңіз",
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            state.query,
                                            vm::query,
                                            Modifier.weight(1f),
                                            label = { Text("Мысалы, күріш") },
                                            singleLine = true,
                                            keyboardOptions =
                                                KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions =
                                                KeyboardActions(onSearch = { searchNow() }),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Button(onClick = searchNow) { Text("Іздеу") }
                                    }
                                    Row(
                                        Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                                "Тауық",
                                                "Күріш",
                                                "Картоп",
                                                "Қызанақ",
                                                "Жұмыртқа",
                                                "Пияз",
                                            )
                                            .forEach { q ->
                                                AssistChip(
                                                    onClick = {
                                                        vm.query(q)
                                                        searchNow()
                                                    },
                                                    label = { Text(q) },
                                                )
                                            }
                                    }
                                    if (state.loading)
                                        LinearProgressIndicator(Modifier.fillMaxWidth())
                                    state.notice?.let {
                                        Text(
                                            it,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                    }
                                    Text(
                                        "Рецепттер • ${state.results.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                            items(state.results, key = { it.id }) { RecipeCard(it, vm::open) }
                        }
                    }
                    1 -> {
                        Text(
                            "Менің рецепттерім",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("Сақталған рецепттер: ${saved.size}")
                        if (saved.isEmpty()) Empty("Рецептті ашып, «Сақтау» батырмасын басыңыз.")
                        MealList(saved, vm::open, Modifier.weight(1f))
                    }
                    2 -> {
                        Text(
                            "Сатып алу тізімі",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("Сақталған рецепттерден автоматты құралады")
                        val count = shopping.count { it.key in checks }
                        Text(
                            "Сатып алынды: $count / ${shopping.size}",
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        if (shopping.isNotEmpty()) {
                            LinearProgressIndicator(
                                progress = { count.toFloat() / shopping.size },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(onClick = vm::clearChecks) { Text("Белгілерді тазарту") }
                        }
                        if (shopping.isEmpty()) Empty("Алдымен кітапқа рецепт қосыңыз.")
                        LazyColumn(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(shopping, key = { it.key }) { item ->
                                Card(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(item.key in checks, { vm.check(item.key, it) })
                                        Column {
                                            Text(item.name, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                item.measures.ifBlank { "Мөлшері көрсетілмеген" },
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty(message: String) {
    Text(
        message,
        modifier = Modifier.padding(vertical = 24.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MealList(meals: List<Meal>, onOpen: (Meal) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(meals, key = { it.id }) { meal -> RecipeCard(meal, onOpen) }
    }
}

@Composable
private fun RecipeCard(meal: Meal, onOpen: (Meal) -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onOpen(meal) }, shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE6EDE4), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when (meal.id) {
                        "local-rice" -> "🍚"
                        "local-potato" -> "🥗"
                        else -> "🍲"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                )
                if (meal.photo.isNotBlank())
                    AsyncImage(
                        model = meal.photo,
                        contentDescription = meal.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
            }
            Column(Modifier.weight(1f).padding(12.dp)) {
                Text(meal.name, fontWeight = FontWeight.Bold)
                Text(
                    meal.category.ifBlank { "Толық рецептті ашу" },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text("›", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun RecipeDetail(
    meal: Meal,
    state: UiState,
    saved: Boolean,
    onSave: () -> Unit,
    retry: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (meal.photo.isNotBlank())
            AsyncImage(
                model = meal.photo,
                contentDescription = meal.name,
                modifier = Modifier.fillMaxWidth().height(210.dp),
                contentScale = ContentScale.Crop,
            )
        if (meal.photo.isEmpty()) Text("🍲  Үй рецепті", color = Green)
        Text(
            meal.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(listOf(meal.category, meal.area).filter { it.isNotBlank() }.joinToString(" • "))
        if (state.detailLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.detailError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = retry) { Text("Қайта жүктеу") }
        }
        Button(
            onClick = onSave,
            enabled = !state.detailLoading && meal.ingredients.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (saved) "Кітаптан өшіру" else "♡  Рецептті сақтау")
        }
        if (meal.ingredients.isEmpty()) return@Column
        Text(
            "Ингредиенттер",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        meal.ingredients.forEach { item ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.name, Modifier.weight(1f))
                Text(item.measure, Modifier.weight(1f))
            }
            HorizontalDivider()
        }
        Text(
            "Дайындау тәсілі",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(meal.instructions.ifBlank { "Толық мәлімет жүктелгенде көрсетіледі." })
        Spacer(Modifier.height(20.dp))
    }
}
