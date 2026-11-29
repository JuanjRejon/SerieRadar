package com.juanjoserejon.serieradar.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.juanjoserejon.serieradar.presentation.search.SearchScreen
import com.juanjoserejon.serieradar.presentation.search.SearchViewModel
import org.koin.compose.viewmodel.koinViewModel

private const val SEARCH_ROUTE = "search"

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = SEARCH_ROUTE) {
        composable(SEARCH_ROUTE) {
            SearchScreen(viewModel = koinViewModel<SearchViewModel>())
        }
    }
}