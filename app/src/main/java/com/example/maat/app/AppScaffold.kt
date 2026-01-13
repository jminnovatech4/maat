package com.example.maat.app

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.maat.ui.screen.Login

@OptIn(ExperimentalMaterial3Api::class)
@Composable

fun AppScaffold(onDashboardReady: () -> Unit) {

    val context = LocalContext.current
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var isLoggedIn by remember {
        mutableStateOf(!prefs.getString("vehicle_no", "").isNullOrBlank())
    }


    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentScreen by remember {
        mutableStateOf(if (isLoggedIn) "dashboard" else "login")
    }



    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            if (isLoggedIn) {
                DrawerMenu { screen ->
                    currentScreen = screen
                    scope.launch { drawerState.close() }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                if (isLoggedIn) {
                    TopAppBar(
                        title = { Text("MAAT Dashboard") },
                        navigationIcon = {
                            IconButton(onClick = {
                                scope.launch { drawerState.open() }
                            }) {
                                Icon(Icons.Default.Menu, null)
                            }
                        }
                    )
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (currentScreen) {
                    "login" -> Login(
                        onLoginSuccess = {
                            isLoggedIn = true      // 🔑 THIS WAS MISSING
                            currentScreen = "dashboard"

                            scope.launch {
                                drawerState.close()   // ✅ FORCE CLOSE
                            }
                        }
                    )

                    "dashboard" -> {
                        DashboardScreenFromPrefs()
                        LaunchedEffect("dashboard_ready") {
                            onDashboardReady()
                        }
                    }

                }
            }
        }
    }
}


