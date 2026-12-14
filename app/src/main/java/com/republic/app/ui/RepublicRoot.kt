package com.republic.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.republic.app.AppContainer
import com.republic.app.ui.activity.ActivityRoute
import com.republic.app.ui.health.HealthConnectRoute
import com.republic.app.ui.health.HealthRoute
import com.republic.app.ui.home.HomeRoute
import com.republic.app.ui.profile.DashboardSetupRoute
import com.republic.app.ui.profile.ProfileEditRoute
import com.republic.app.ui.profile.ProfileRoute
import com.republic.app.ui.stats.StatisticsRoute
import com.republic.app.ui.theme.Lime
import com.republic.app.ui.theme.Stroke
import com.republic.app.ui.theme.SurfaceLow
import com.republic.app.ui.theme.TextSecondary
import com.republic.app.ui.workout.ActiveSessionRoute
import com.republic.app.ui.workout.ExerciseDetailRoute
import com.republic.app.ui.workout.ExerciseLibraryRoute
import com.republic.app.ui.workout.PlanDetailRoute
import com.republic.app.ui.workout.PlansRoute
import com.republic.app.ui.workout.RoutineEditorRoute
import com.republic.app.ui.workout.WorkoutRoute

object Routes {
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val WORKOUT = "workout"
    const val HEALTH = "health"
    const val PROFILE = "profile"

    const val EXERCISE_LIBRARY = "exercises?group={group}"
    const val EXERCISE_DETAIL = "exercise/{exerciseId}"
    const val ROUTINE_NEW = "routine/new"
    const val ROUTINE_EDIT = "routine/{routineId}"
    const val SESSION = "session/{sessionId}"
    const val PLANS = "plans"
    const val PLAN_DETAIL = "plan/{planId}"
    const val STATISTICS = "statistics"
    const val HEALTH_CONNECT = "health-connect"
    const val DASHBOARD_SETUP = "dashboard-setup"
    const val PROFILE_EDIT = "profile/edit"

    fun exercise(id: Long) = "exercise/$id"

    fun exerciseLibrary(group: String = "All") = "exercises?group=$group"

    fun routine(id: Long) = "routine/$id"

    fun session(id: Long) = "session/$id"

    fun plan(id: Long) = "plan/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.ACTIVITY, "Activity", Icons.Rounded.BarChart),
    Tab(Routes.WORKOUT, "Workout", Icons.Rounded.FitnessCenter),
    Tab(Routes.HEALTH, "Health", Icons.Rounded.Favorite),
    Tab(Routes.PROFILE, "Profile", Icons.Rounded.Person),
)

@Composable
fun RepublicRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == Routes.HOME || currentRoute == Routes.ACTIVITY ||
        currentRoute == Routes.WORKOUT || currentRoute == Routes.HEALTH || currentRoute == Routes.PROFILE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                RepublicBottomBar(currentRoute) { route -> switchTab(navController, route) }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(120)) },
        ) {
            composable(Routes.HOME) { HomeRoute(container, navController) }
            composable(Routes.ACTIVITY) { ActivityRoute(container, navController) }
            composable(Routes.WORKOUT) { WorkoutRoute(container, navController) }
            composable(Routes.HEALTH) { HealthRoute(container, navController) }
            composable(Routes.PROFILE) { ProfileRoute(container, navController) }

            composable(
                route = Routes.EXERCISE_LIBRARY,
                arguments = listOf(navArgument("group") {
                    type = NavType.StringType
                    defaultValue = "All"
                }),
            ) { entry ->
                ExerciseLibraryRoute(container, navController, entry.arguments?.getString("group") ?: "All")
            }
            composable(
                route = Routes.EXERCISE_DETAIL,
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType }),
            ) { entry ->
                ExerciseDetailRoute(container, navController, entry.arguments?.getLong("exerciseId") ?: 0L)
            }
            composable(Routes.ROUTINE_NEW) { RoutineEditorRoute(container, navController, null) }
            composable(
                route = Routes.ROUTINE_EDIT,
                arguments = listOf(navArgument("routineId") { type = NavType.LongType }),
            ) { entry ->
                RoutineEditorRoute(container, navController, entry.arguments?.getLong("routineId"))
            }
            composable(
                route = Routes.SESSION,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
            ) { entry ->
                ActiveSessionRoute(container, navController, entry.arguments?.getLong("sessionId") ?: 0L)
            }
            composable(Routes.PLANS) { PlansRoute(container, navController) }
            composable(
                route = Routes.PLAN_DETAIL,
                arguments = listOf(navArgument("planId") { type = NavType.LongType }),
            ) { entry ->
                PlanDetailRoute(container, navController, entry.arguments?.getLong("planId") ?: 0L)
            }
            composable(Routes.STATISTICS) { StatisticsRoute(container, navController) }
            composable(Routes.HEALTH_CONNECT) { HealthConnectRoute(container, navController) }
            composable(Routes.DASHBOARD_SETUP) { DashboardSetupRoute(container, navController) }
            composable(Routes.PROFILE_EDIT) { ProfileEditRoute(container, navController) }
        }
    }
}

private fun switchTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun RepublicBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    Surface(color = SurfaceLow) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Stroke.copy(alpha = 0.6f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(tab.route) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) Lime else TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Lime else TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
