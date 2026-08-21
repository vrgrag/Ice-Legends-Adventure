package com.icelegendsadventure.icelegendsgame.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.icelegendsadventure.icelegendsgame.GameStore
import com.icelegendsadventure.icelegendsgame.audio.Sfx
import com.icelegendsadventure.icelegendsgame.ui.screens.DailyGiftScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.LoadingScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.LobbyScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.MainMenuScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.PaytableScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.RecordsScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.SettingsScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.ShopScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.SlotScreen
import com.icelegendsadventure.icelegendsgame.ui.screens.WebDocumentScreen

object Routes {
    const val LOADING = "loading"
    const val MENU = "menu"
    const val LOBBY = "lobby"
    const val SLOT = "slot"
    const val DAILY = "daily"
    const val SETTINGS = "settings"
    const val SHOP = "shop"
    const val RECORDS = "records"
    const val PAYTABLE = "paytable"
    const val WEB = "web"
}

@Composable
fun AppNav(store: GameStore, sfx: Sfx, activity: Activity) {
    val nav = rememberNavController()
    val open: (String) -> Unit = remember(nav, sfx) {
        { route ->
            sfx.open()
            nav.navigate(route)
        }
    }
    val back: () -> Unit = remember(nav, sfx) {
        {
            sfx.close()
            nav.popBackStack()
        }
    }

    NavHost(navController = nav, startDestination = Routes.LOADING) {
        composable(Routes.LOADING) { LoadingScreen(activity) { nav.navigate(Routes.MENU) { popUpTo(Routes.LOADING) { inclusive = true } } } }
        composable(Routes.MENU) { MainMenuScreen(store, sfx, open) }
        composable(Routes.LOBBY) { LobbyScreen(store, sfx, open, back) }
        composable(Routes.SLOT) { SlotScreen(store, sfx, open, back) }
        composable(Routes.DAILY) { DailyGiftScreen(store, sfx, back) }
        composable(Routes.SETTINGS) { SettingsScreen(store, sfx, open, back) }
        composable(Routes.SHOP) { ShopScreen(store, sfx, back) }
        composable(Routes.RECORDS) { RecordsScreen(store, back) }
        composable(Routes.PAYTABLE) { PaytableScreen(store, back) }
        composable(
            route = "${Routes.WEB}/{page}",
            arguments = listOf(navArgument("page") { type = NavType.StringType }),
        ) { entry ->
            WebDocumentScreen(entry.arguments?.getString("page").orEmpty(), back)
        }
    }
}
