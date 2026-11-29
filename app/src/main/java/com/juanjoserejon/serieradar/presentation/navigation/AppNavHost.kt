package com.juanjoserejon.serieradar.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.juanjoserejon.serieradar.presentation.detail.DetailScreen
import com.juanjoserejon.serieradar.presentation.detail.DetailViewModel
import com.juanjoserejon.serieradar.presentation.search.SearchContract.UiAction
import com.juanjoserejon.serieradar.presentation.search.SearchScreen
import com.juanjoserejon.serieradar.presentation.search.SearchViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = SearchRoute,
    ) {
        composable<SearchRoute> { entry ->
            val viewModel = koinViewModel<SearchViewModel>(viewModelStoreOwner = entry)
            val isCurrentDestination = { navController.currentBackStackEntry == entry }
            SearchScreen(
                viewModel = viewModel,
                onItemClick = { id ->
                    if (
                        isCurrentDestination() &&
                        entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        viewModel.onAction(UiAction.ItemClick(id))
                    }
                },
                onNavigateToDetail = { id ->
                    if (isCurrentDestination()) {
                        navController.navigate(DetailRoute(id))
                    }
                },
            )
        }
        composable<DetailRoute> { entry ->
            val route = entry.toRoute<DetailRoute>()
            DetailScreen(
                viewModel = koinViewModel<DetailViewModel>(
                    viewModelStoreOwner = entry,
                    parameters = { parametersOf(route.tvShowId) },
                ),
                onNavigateBack = {
                    if (navController.currentBackStackEntry == entry) {
                        navController.popBackStack()
                    }
                },
            )
        }
    }
}
