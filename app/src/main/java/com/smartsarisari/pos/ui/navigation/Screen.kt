package com.smartsarisari.pos.ui.navigation

sealed class Screen(val route: String) {
    object Intro : Screen("intro")
    object Dashboard : Screen("dashboard")
    object Pos : Screen("pos")
    object Inventory : Screen("inventory")
    object AddItem : Screen("add_item")
    object EditItem : Screen("edit_item/{itemId}") {
        fun createRoute(itemId: Long) = "edit_item/$itemId"
    }
    object Credits : Screen("credits")
    object Transactions : Screen("transactions")
    object Reports : Screen("reports")
    object Settings : Screen("settings")
    object Manual : Screen("manual")
    object BarcodeScanner : Screen("barcode_scanner")
}
