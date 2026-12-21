package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminProjectEditorScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MajedifyGradients
import com.example.ui.theme.MidnightPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.MajedifyViewModel

private object Routes {
  const val HOME = "home"
  const val CATEGORIES = "categories"
  const val FAVOURITES = "favourites"
  const val DETAIL = "detail/{projectId}"
  const val ADMIN_LOGIN = "admin_login"
  const val ADMIN_DASHBOARD = "admin_dashboard"
  const val ADMIN_EDITOR = "admin_editor?projectId={projectId}"

  fun detail(projectId: String) = "detail/${Uri.encode(projectId)}"
  fun adminEditor(projectId: String? = null) =
    if (projectId.isNullOrBlank()) "admin_editor" else "admin_editor?projectId=${Uri.encode(projectId)}"
}

private data class NavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
fun MajedifyApp(viewModel: MajedifyViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = AppStrings.forLanguage(uiState.language)
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

  val adminTabRoute = if (uiState.isAdminSignedIn) Routes.ADMIN_DASHBOARD else Routes.ADMIN_LOGIN

  val navItems = listOf(
    NavDestination(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(Routes.CATEGORIES, strings.navCategories, Icons.Filled.Category, Icons.Outlined.Category, "nav_categories"),
    NavDestination(Routes.FAVOURITES, strings.navFavourites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_favourites"),
    NavDestination(adminTabRoute, strings.navAdmin, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
  )

  val showTopLevelNav = currentRoute == Routes.HOME ||
    currentRoute == Routes.CATEGORIES ||
    currentRoute == Routes.FAVOURITES ||
    currentRoute == Routes.ADMIN_DASHBOARD ||
    currentRoute == Routes.ADMIN_LOGIN

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MajedifyGradients.background),
  ) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (showTopLevelNav && !useRail) {
          NavigationBar(
            containerColor = MidnightPurple.copy(alpha = 0.96f),
            contentColor = TextPrimary,
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route ||
                (item.testTag == "nav_admin" && (currentRoute == Routes.ADMIN_LOGIN || currentRoute == Routes.ADMIN_DASHBOARD))
              NavigationBarItem(
                selected = selected,
                onClick = {
                  if (currentRoute != item.route) {
                    navController.navigate(item.route) {
                      popUpTo(Routes.HOME) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = BrightCyan,
                  selectedTextColor = TextPrimary,
                  unselectedIconColor = TextMuted,
                  unselectedTextColor = TextMuted,
                  indicatorColor = ElectricViolet.copy(alpha = 0.35f),
                ),
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (showTopLevelNav && useRail) {
          NavigationRail(
            containerColor = MidnightPurple.copy(alpha = 0.92f),
            contentColor = TextPrimary,
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route ||
                (item.testTag == "nav_admin" && (currentRoute == Routes.ADMIN_LOGIN || currentRoute == Routes.ADMIN_DASHBOARD))
              NavigationRailItem(
                selected = selected,
                onClick = {
                  if (currentRoute != item.route) {
                    navController.navigate(item.route) {
                      popUpTo(Routes.HOME) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = BrightCyan,
                  selectedTextColor = TextPrimary,
                  unselectedIconColor = TextMuted,
                  unselectedTextColor = TextMuted,
                  indicatorColor = DeepPlum,
                ),
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 840.dp),
          ) {
            composable(Routes.HOME) {
              HomeScreen(
                uiState = uiState,
                onToggleLanguage = viewModel::toggleLanguage,
                onAdminClick = { navController.navigate(adminTabRoute) },
                onSearchChange = viewModel::updateSearchQuery,
                onSelectCategory = viewModel::selectCategory,
                onSeeAllCategories = { navController.navigate(Routes.CATEGORIES) },
                onProjectClick = { navController.navigate(Routes.detail(it.id)) },
                onToggleFavourite = viewModel::toggleFavourite,
                onRefresh = { viewModel.refreshPublicCatalog(initial = false) },
              )
            }

            composable(Routes.CATEGORIES) {
              CategoriesScreen(
                uiState = uiState,
                onSelectCategory = viewModel::selectCategory,
                onProjectClick = { navController.navigate(Routes.detail(it.id)) },
                onToggleFavourite = viewModel::toggleFavourite,
              )
            }

            composable(Routes.FAVOURITES) {
              FavouritesScreen(
                uiState = uiState,
                onProjectClick = { navController.navigate(Routes.detail(it.id)) },
                onToggleFavourite = viewModel::toggleFavourite,
                onBrowseClick = { navController.navigate(Routes.HOME) },
              )
            }

            composable(
              route = Routes.DETAIL,
              arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
            ) { entry ->
              val projectId = entry.arguments?.getString("projectId").orEmpty()
              val project = viewModel.findProject(projectId)
              ProjectDetailScreen(
                project = project,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onToggleFavourite = viewModel::toggleFavourite,
                onDownloadXml = viewModel::downloadXmlFile,
                onOpenAlightMotion = viewModel::openAlightMotionProject,
                onOpenExternalVideo = viewModel::openPreviewVideoExternal,
              )
            }

            composable(Routes.ADMIN_LOGIN) {
              AdminLoginScreen(
                uiState = uiState,
                authorizedAdminEmail = viewModel.repository.authorizedAdminEmail,
                onSignIn = { email, password ->
                  viewModel.signInAdmin(email, password) {
                    navController.navigate(Routes.ADMIN_DASHBOARD) {
                      popUpTo(Routes.ADMIN_LOGIN) { inclusive = true }
                    }
                  }
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(Routes.ADMIN_DASHBOARD) {
              if (!uiState.isAdminSignedIn) {
                LaunchedEffect(Unit) {
                  navController.navigate(Routes.ADMIN_LOGIN) {
                    popUpTo(Routes.ADMIN_DASHBOARD) { inclusive = true }
                  }
                }
              } else {
                AdminDashboardScreen(
                  uiState = uiState,
                  onNewProject = { navController.navigate(Routes.adminEditor(null)) },
                  onEditProject = { navController.navigate(Routes.adminEditor(it.id)) },
                  onDeleteProject = viewModel::deleteProject,
                  onRefresh = viewModel::refreshAdminDashboard,
                  onSignOut = {
                    viewModel.signOutAdmin()
                    navController.navigate(Routes.HOME) {
                      popUpTo(Routes.HOME) { inclusive = true }
                    }
                  },
                )
              }
            }

            composable(
              route = Routes.ADMIN_EDITOR,
              arguments = listOf(
                navArgument("projectId") {
                  type = NavType.StringType
                  nullable = true
                  defaultValue = null
                },
              ),
            ) { entry ->
              val projectId = entry.arguments?.getString("projectId")
              val existing = if (!projectId.isNullOrBlank()) viewModel.findProject(projectId) else null
              AdminProjectEditorScreen(
                existingProject = existing,
                uiState = uiState,
                onUploadXml = viewModel::uploadXml,
                onUploadThumbnail = viewModel::uploadThumbnail,
                onUploadVideo = viewModel::uploadVideo,
                onSave = { draft ->
                  viewModel.saveProject(draft) {
                    navController.popBackStack()
                  }
                },
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
