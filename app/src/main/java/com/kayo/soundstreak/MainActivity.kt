package com.kayo.soundstreak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Black.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Black.toArgb()),
        )
        super.onCreate(savedInstanceState)
        val data = KanjiData.load(this)
        setContent { SoundStreakTheme { App(data) } }
    }
}

// New keys (2026-12-06): every mark starts empty again, so nothing comes from outside the app.
private const val KNOWN_VERBS = "knownVerbForms2"
private const val KNOWN_ADJS = "knownAdjForms2"

private class Tab(val glyph: String, val label: String)

private enum class Section(val glyph: String, val title: String, val tabs: List<Tab>) {
    KANJI("漢", "Kanji", listOf(Tab("則", "The rule"), Tab("族", "Families"), Tab("問", "Guess"), Tab("部", "Meaning"), Tab("語", "Words"))),
    VERBS("動", "Verbs", listOf(Tab("段", "Stems"), Tab("て", "て / た"), Tab("表", "Forms"), Tab("作", "Build"))),
    ADJECTIVES("形", "Adjectives", listOf(Tab("則", "The rule"), Tab("表", "Forms"), Tab("作", "Build"))),
    KANA("あ", "Kana", listOf(Tab("あ", "Hiragana"), Tab("ア", "Katakana"))),
    CONJUGATE("活", "Conjugate", listOf(Tab("活", "Conjugate"))),
    SONGS("歌", "Songs", listOf(Tab("歌", "Songs"))),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun App(data: KanjiData) {
    val context = LocalContext.current
    val store = remember { GotStore(context) }
    var got by remember { mutableStateOf(store.load()) }
    val toggle: (Family) -> Unit = { f ->
        got = if (f.base in got) got - f.base else got + f.base
        store.save(got)
    }
    val lookUp: (String) -> Unit = { k -> Jisho.open(context, k) }

    var section by rememberSaveable { mutableStateOf(Section.KANJI) }
    // What's in the Conjugate box. Songs can fill it: "All forms" on a tapped word.
    var conjQuery by rememberSaveable { mutableStateOf("") }
    val conjugate: (String) -> Unit = { w -> conjQuery = w; section = Section.CONJUGATE }
    val tabOf = remember { mutableStateMapOf<Section, Int>() }
    val tab = tabOf[section] ?: 0

    // Every screen keeps its own scroll position and inputs while the app is alive,
    // so leaving a screen and coming back lands where you were.
    val holder = rememberSaveableStateHolder()
    val kanjiQuiz = remember { KanjiQuizState() }
    val verbQuiz = remember { VerbQuizState() }
    val adjQuiz = remember { AdjQuizState() }

    // Which verb and adjective forms are marked "know it", set only from the app's own controls.
    // Everything starts unmarked, as if from scratch.
    val prefs = remember { Prefs(context).also { it.mergeOld("knownAdjForms", KNOWN_ADJS) } }
    var knownVerbs by remember {
        mutableStateOf(prefs.names(KNOWN_VERBS, emptySet())
            .mapNotNull { n -> Form.entries.firstOrNull { it.name == n } }.toSet())
    }
    var knownAdjs by remember {
        mutableStateOf(prefs.names(KNOWN_ADJS, emptySet())
            .mapNotNull { n -> AForm.entries.firstOrNull { it.name == n } }.toSet())
    }
    val toggleVerb: (Form) -> Unit = { f ->
        knownVerbs = if (f in knownVerbs) knownVerbs - f else knownVerbs + f
        prefs.save(KNOWN_VERBS, knownVerbs.map { it.name }.toSet())
    }
    val toggleAdj: (AForm) -> Unit = { f ->
        knownAdjs = if (f in knownAdjs) knownAdjs - f else knownAdjs + f
        prefs.save(KNOWN_ADJS, knownAdjs.map { it.name }.toSet())
    }

    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = Black, drawerContentColor = Ink) {
                Spacer(Modifier.height(20.dp))
                Text("SoundStreak", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 28.dp))
                Spacer(Modifier.height(16.dp))
                Section.entries.forEach { s ->
                    NavigationDrawerItem(
                        icon = { Text(s.glyph, fontSize = 20.sp) },
                        label = { Text(s.title, fontSize = 16.sp) },
                        selected = s == section,
                        onClick = { section = s; scope.launch { drawer.close() } },
                        modifier = Modifier.padding(horizontal = 12.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = AccentDeep, selectedTextColor = Accent, selectedIconColor = Accent,
                            unselectedContainerColor = Black, unselectedTextColor = Ink, unselectedIconColor = Muted,
                        ),
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = Black,
            topBar = {
                TopAppBar(
                    title = { Text(section.title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawer.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Sections", tint = Ink)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Black, titleContentColor = Ink),
                )
            },
            bottomBar = {
                if (section.tabs.size > 1) NavigationBar(containerColor = Black) {
                    section.tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tabOf[section] = i },
                            icon = { Text(t.glyph, fontSize = 20.sp) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Black,
                                indicatorColor = Accent,
                                selectedTextColor = Accent,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                            ),
                        )
                    }
                }
            },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                holder.SaveableStateProvider("${section.name}/$tab") {
                    when (section) {
                        Section.KANJI -> when (tab) {
                            0 -> RuleScreen()
                            1 -> FamiliesScreen(data, got, toggle, lookUp)
                            2 -> QuizScreen(data, got, lookUp, kanjiQuiz)
                            3 -> PartsScreen(data, lookUp)
                            else -> WordsScreen(data, lookUp)
                        }
                        Section.VERBS -> when (tab) {
                            0 -> StemsScreen()
                            1 -> TeTaScreen()
                            2 -> FormsScreen(knownVerbs, toggleVerb)
                            else -> BuildScreen(verbQuiz, knownVerbs)
                        }
                        Section.ADJECTIVES -> when (tab) {
                            0 -> AdjRuleScreen()
                            1 -> AdjFormsScreen(knownAdjs, toggleAdj)
                            else -> AdjBuildScreen(adjQuiz, knownAdjs)
                        }
                        Section.KANA -> KanaScreen(katakana = tab == 1)
                        Section.CONJUGATE -> ConjugateScreen(lookUp, conjQuery) { conjQuery = it }
                        Section.SONGS -> SongsScreen(lookUp, conjugate)
                    }
                }
            }
        }
    }
}
