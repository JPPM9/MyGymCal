package com.trainingsapp.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import com.trainingsapp.app.core.designsystem.theme.Motion
import com.trainingsapp.app.core.designsystem.theme.rememberAnimationenAktiv
import androidx.compose.foundation.shape.RoundedCornerShape
import com.trainingsapp.app.core.designsystem.theme.Dimens
import com.trainingsapp.app.core.designsystem.theme.extendedColors
import com.trainingsapp.app.core.designsystem.theme.appFlaeche
import com.trainingsapp.app.core.designsystem.theme.appHintergrund
import androidx.compose.runtime.LaunchedEffect
import android.os.Build
import android.app.UiModeManager
import com.trainingsapp.app.core.navigation.AppRoute
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.DisposableEffect
import androidx.activity.SystemBarStyle
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import com.trainingsapp.app.core.common.Sprache
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import com.trainingsapp.app.core.designsystem.theme.pillenForm
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.trainingsapp.app.core.designsystem.theme.TrainingsAppTheme
import com.trainingsapp.app.core.navigation.AppNavHost
import com.trainingsapp.app.core.navigation.TopLevelDestination
import com.trainingsapp.app.core.navigation.openReiter
import com.trainingsapp.app.data.preferences.ThemePreference
import com.trainingsapp.app.ui.MainViewModel
import com.trainingsapp.app.ui.widget.HeuteWidget
import dagger.hilt.android.AndroidEntryPoint
import com.trainingsapp.app.data.backup.AutoSicherung
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var autoSicherung: AutoSicherung

    override fun onStart() {
        super.onStart()
        autoSicherung.beiBedarf()
    }

    /** Beim Verlassen zeigt das Widget, was gerade eingetragen wurde. */
    override fun onStop() {
        super.onStop()
        HeuteWidget.aktualisiere(this)
    }

    /** Auch Systembausteine wie der Kalender sprechen die Sprache der App. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // fontScale 0 heißt „nicht überschreiben“; der Standardwert 1 würde die Schriftgröße des Handys verwerfen.
        applyOverrideConfiguration(Configuration().apply { fontScale = 0f; setLocale(Sprache.locale) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themePreference by mainViewModel.themePreference.collectAsState()
            val aussehen = mainViewModel.aussehen.collectAsState().value ?: return@setContent
            val darkTheme = when (themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            // Statusleisten-Icons folgen dem App-Theme, nicht nur dem System (Hell/Dunkel-Schalter).
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            // Ab Android 12 merkt sich das System den App-Modus — so erscheint schon der
            // Startbildschirm im gewählten Hell/Dunkel statt im System-Modus.
            LaunchedEffect(themePreference) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
                        when (themePreference) {
                            ThemePreference.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                            ThemePreference.LIGHT -> UiModeManager.MODE_NIGHT_NO
                            ThemePreference.DARK -> UiModeManager.MODE_NIGHT_YES
                        },
                    )
                }
            }
            TrainingsAppTheme(darkTheme = darkTheme, aussehen = aussehen) {
                Surface(
                    modifier = Modifier.fillMaxSize().appHintergrund(),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    TrainingsAppRoot()
                }
            }
        }
    }
}

@Composable
private fun TrainingsAppRoot(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Während eines laufenden Trainings keine Navigation: mehr Platz für Eingabe und
    // Pausen-Leiste, und kein versehentliches Wegspringen mitten im Satz.
    val trainingLaeuft = backStackEntry?.destination?.hasRoute(AppRoute.ActiveSession::class) == true
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = { if (!trainingLaeuft) AppBottomNavigationBar(navController) },
    ) { padding ->
        AppNavHost(navController = navController, modifier = Modifier.padding(padding))
    }
}

@Composable
private fun AppBottomNavigationBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val istGlas = MaterialTheme.extendedColors.istGlas
    // Im Glas-Design schwebt die Leiste als eigene Fläche, sonst liegt sie flach auf dem Hintergrund.
    val leiste = if (istGlas) {
        Modifier.navigationBarsPadding().padding(horizontal = Dimens.SpaceM).padding(bottom = Dimens.SpaceS).appFlaeche(RoundedCornerShape(Dimens.RadiusXl))
    } else {
        Modifier.navigationBarsPadding()
    }
    Column(modifier = Modifier.fillMaxWidth().then(leiste)) {
        if (!istGlas) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = 6.dp, vertical = 8.dp),
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination?.hierarchy?.any {
                    it.hasRoute(destination.route::class)
                } == true
                NavItem(
                    selected = selected,
                    label = destination.label,
                    icon = destination.icon,
                    onClick = { navController.openReiter(destination) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val aktiv = rememberAnimationenAktiv()
        val breite by animateDpAsState(if (selected) 56.dp else 32.dp, Motion.spec(aktiv = aktiv), label = "NavBreite")
        val pille by animateColorAsState(
            if (selected) colors.secondaryContainer else colors.secondaryContainer.copy(alpha = 0f), Motion.spec(aktiv = aktiv), label = "NavPille",
        )
        // Die Pille zeigt den aktiven Reiter auch ohne Farbunterscheidung.
        Box(
            modifier = Modifier
                .size(width = breite, height = 30.dp)
                .background(pille, pillenForm),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant)
        }
        Text(
            label,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
