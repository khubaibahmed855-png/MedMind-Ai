package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.database.AppDatabase
import com.example.data.repository.MedicalRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MediMindViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Initialize Core Data Stack
        val database = AppDatabase.getDatabase(this)
        val repository = MedicalRepository(
            studyNoteDao = database.studyNoteDao(),
            flashcardDao = database.flashcardDao(),
            studySessionDao = database.studySessionDao(),
            savedMcqDao = database.savedMcqDao()
        )
        
        // Initialize VM with Factory
        val viewModel = ViewModelProvider(
            this,
            MediMindViewModel.Factory(application, repository)
        )[MediMindViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: Screen.Dashboard.route

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        val items = listOf(
                            NavigationItem(Screen.Dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                            NavigationItem(Screen.Assistant, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
                            NavigationItem(Screen.Notes, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
                            NavigationItem(Screen.Quiz, Icons.Filled.Quiz, Icons.Outlined.Quiz),
                            NavigationItem(Screen.Flashcards, Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks)
                        )

                        NavigationBar(
                            modifier = Modifier.testTag("app_bottom_navigation_bar")
                        ) {
                            items.forEach { item ->
                                val selected = currentRoute == item.screen.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.screen.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.screen.title
                                        )
                                    },
                                    label = { Text(item.screen.title, fontSize = 10.sp) },
                                    modifier = Modifier.testTag("nav_item_${item.screen.title.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(viewModel = viewModel)
                        }
                        composable(Screen.Assistant.route) {
                            AssistantScreen(viewModel = viewModel)
                        }
                        composable(Screen.Notes.route) {
                            NotesScreen(viewModel = viewModel)
                        }
                        composable(Screen.Quiz.route) {
                            QuizScreen(viewModel = viewModel)
                        }
                        composable(Screen.Flashcards.route) {
                            FlashcardsScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

// Sealed structures for Navigation Destinations
sealed class Screen(val route: String, val title: String) {
    object Dashboard : Screen("dashboard", "Home")
    object Assistant : Screen("assistant", "AI Chat")
    object Notes : Screen("notes", "Smart Notes")
    object Quiz : Screen("quiz", "MCQ Board")
    object Flashcards : Screen("flashcards", "Flashcards")
}

data class NavigationItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
