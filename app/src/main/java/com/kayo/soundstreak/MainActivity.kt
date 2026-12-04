package com.kayo.soundstreak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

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

private enum class Tab(val glyph: String, val label: String) {
    RULE("則", "The rule"),
    FAMILIES("族", "Families"),
    QUIZ("問", "Guess"),
    PARTS("部", "Meaning"),
}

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
    var tab by rememberSaveable { mutableStateOf(Tab.RULE) }

    Scaffold(
        containerColor = Black,
        bottomBar = {
            NavigationBar(containerColor = Black) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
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
            when (tab) {
                Tab.RULE -> RuleScreen()
                Tab.FAMILIES -> FamiliesScreen(data, got, toggle, lookUp)
                Tab.QUIZ -> QuizScreen(data, got, lookUp)
                Tab.PARTS -> PartsScreen(data, lookUp)
            }
        }
    }
}
