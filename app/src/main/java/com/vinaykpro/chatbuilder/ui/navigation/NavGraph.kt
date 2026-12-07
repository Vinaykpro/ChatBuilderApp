package com.vinaykpro.chatbuilder.ui.navigation

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.vinaykpro.chatbuilder.ChatBuilderApplication
import com.vinaykpro.chatbuilder.TestMessages
import com.vinaykpro.chatbuilder.billing.BillingManager
import com.vinaykpro.chatbuilder.data.models.ChatMediaViewModel
import com.vinaykpro.chatbuilder.data.models.ThemeViewModel
import com.vinaykpro.chatbuilder.data.utils.DebounceClickHandler
import com.vinaykpro.chatbuilder.ui.screens.animatechat.AnimateChatScreen
import com.vinaykpro.chatbuilder.ui.screens.backup.BackupChatsScreen
import com.vinaykpro.chatbuilder.ui.screens.backup.ManageBackupsScreen
import com.vinaykpro.chatbuilder.ui.screens.chat.ChatScreen
import com.vinaykpro.chatbuilder.ui.screens.chat.EditMessageScreen
import com.vinaykpro.chatbuilder.ui.screens.hiddenchats.HiddenChatsScreen
import com.vinaykpro.chatbuilder.ui.screens.home.HomeScreen
import com.vinaykpro.chatbuilder.ui.screens.livechat.LiveChatScreen
import com.vinaykpro.chatbuilder.ui.screens.mediapreview.MediaPreviewScreen
import com.vinaykpro.chatbuilder.ui.screens.onboarding.OnboardingScreen
import com.vinaykpro.chatbuilder.ui.screens.premium.PremiumScreen
import com.vinaykpro.chatbuilder.ui.screens.profile.ChatProfileScreen
import com.vinaykpro.chatbuilder.ui.screens.search.SearchScreen
import com.vinaykpro.chatbuilder.ui.screens.starredmessages.StarredMessagesScreen
import com.vinaykpro.chatbuilder.ui.screens.splash.SplashScreen
import com.vinaykpro.chatbuilder.ui.screens.statistics.StatisticsScreen
import com.vinaykpro.chatbuilder.ui.screens.theme.BodyStyleScreen
import com.vinaykpro.chatbuilder.ui.screens.theme.EditThemeScreen
import com.vinaykpro.chatbuilder.ui.screens.theme.HeaderStyleScreen
import com.vinaykpro.chatbuilder.ui.screens.theme.MessageBarStyleScreen
import com.vinaykpro.chatbuilder.ui.screens.theme.ThemeScreen

object Routes {
    const val Splash = "splash"
    const val Home = "home"
    const val Chat =
        "chat/{chatId}?messageId={messageId}&hidden={hidden}&range={range}&settings={settings}"
    const val Themes = "themes"
    const val EditTheme = "theme/{name}"
    const val HeaderStyle = "headerstyle"
    const val BodyStyle = "bodystyle"
    const val MessagebarStyle = "barstyle"
    const val HiddenChats = "hiddenchats"
    const val AnimateChat = "animatechat"
    const val LiveChat = "livechat"
    const val Statistics = "stats/{chatId}"
    const val Onboarding = "onboarding"
    const val Premium = "premium"
    const val StarredMessages = "starredmessages"
    const val BackupChats = "backupchats"
    const val ManageBackups = "managebackups"
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    themeViewModel: ThemeViewModel,
    navController: NavHostController,
    context: Context,
    isDarkTheme: MutableState<Boolean>,
    isOnboarding: Boolean,
    billingManager: BillingManager,
    prefs: SharedPreferences,
    sharedFileUri: Uri?
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val screenWidthPx = with(LocalDensity.current) { screenWidth.toPx().toInt() }

    val activity = context as Activity

    val app = context.applicationContext as ChatBuilderApplication

    val isPremium by app.billingManager.isPremium.collectAsState()

    val chatMediaViewModel: ChatMediaViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(context.applicationContext as Application)
    )

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination =
                if (isOnboarding) Routes.Onboarding
                else Routes.Home//Routes.Home
        ) {
            composable(Routes.Splash) {
                SplashScreen(navController, isDarkTheme.value)
            }
            composable(Routes.Onboarding) {
                OnboardingScreen(navController, prefs, false)
            }
            composable(route = Routes.Home) {
                HomeScreen(
                    navController = navController,
                    isDarkTheme = isDarkTheme,
                    isPremium = isPremium,
                    themeViewModel = themeViewModel,
                    prefs = prefs,
                    sharedFileUri = sharedFileUri
                )
            }
            composable(route = "search") {
                SearchScreen(
                    navController = navController,
                    isDark = isDarkTheme.value
                )
            }
            composable(
                route = Routes.Chat,
                arguments = listOf(
                    navArgument("chatId") { type = NavType.IntType },
                    navArgument("messageId") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("hidden") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("range") { type = NavType.BoolType; defaultValue = false },
                ),
                enterTransition = {
                    if (targetState.destination.route?.startsWith("mediapreview") == true) {
                        null
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { screenWidthPx },
                            animationSpec = tween(400)
                        )
                    }
                },
                exitTransition = {
                    null
                },
                popEnterTransition = null,
                popExitTransition = {
                    if (initialState.destination.route?.startsWith("mediapreview") == true) {
                        null
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { screenWidthPx },
                            animationSpec = tween(400)
                        )
                    }
                }
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getInt("chatId")!!
                val messageId = backStackEntry.arguments?.getInt("messageId") ?: -1
                val range = backStackEntry.arguments?.getBoolean("range") == true
                val hidden = backStackEntry.arguments?.getInt("hidden") ?: 0
                ChatScreen(
                    chatId = chatId,
                    messageId = messageId,
                    hidden = hidden,
                    isRange = range,
                    isNew = prefs.getBoolean("isNew", true),
                    isDarkTheme.value,
                    isPremium = isPremium,
                    navController,
                    this,
                    chatMediaViewModel
                )
            }

            composable("chatprofile") {
                ChatProfileScreen(
                    navController, isDarkTheme.value,
                    isPremium, this, chatMediaViewModel
                )
            }

            composable(route = "premium") {
                PremiumScreen(
                    isPurchasing = false,
                    onBack = {
                        DebounceClickHandler.run {
                            navController.popBackStack()
                        }
                    },
                    isPremium = isPremium,
                    billingManager = billingManager,
                    isDarkTheme = isDarkTheme.value
                )
            }

            composable(
                "mediapreview/{fileid}",
                enterTransition = null,
                exitTransition = null,
                popEnterTransition = null,
                popExitTransition = null
            ) { backStackEntry ->
                val fileid = backStackEntry.arguments?.getString("fileid")?.toIntOrNull()
                MediaPreviewScreen(fileid, navController, this, chatMediaViewModel)
            }

            composable(
                Routes.HiddenChats,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) {
                HiddenChatsScreen(navController)
            }

            composable(
                route = "editmessage/{chatId}/{messageId}",
                arguments = listOf(
                    navArgument("chatId") { type = NavType.IntType },
                    navArgument("messageId") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getInt("chatId") ?: 0
                val messageId = backStackEntry.arguments?.getInt("messageId") ?: 0
                EditMessageScreen(chatId, messageId, navController, isPremium)
            }

            composable(
                Routes.StarredMessages,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) {
                StarredMessagesScreen(navController, isDarkTheme.value, this)
            }

            composable(
                Routes.BackupChats,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) {
                BackupChatsScreen(navController)
            }

            composable(
                Routes.ManageBackups,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) {
                ManageBackupsScreen(navController)
            }


            composable(
                Routes.Themes,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) {
                ThemeScreen(
                    themeViewModel = themeViewModel,
                    prefs,
                    navController = navController,
                    isPremium = isPremium
                )
            }
            composable(
                Routes.EditTheme,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) { backStackEntry ->
                EditThemeScreen(
                    themename = (backStackEntry.arguments?.getString("name")
                        ?: "Default"),
                    navController = navController,
                    themeViewModel = themeViewModel,
                    isDark = isDarkTheme.value,
                    isPremium = isPremium
                )
            }
            composable(
                Routes.HeaderStyle,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) {
                HeaderStyleScreen(
                    navController = navController,
                    themeViewModel = themeViewModel,
                    isDarkTheme = isDarkTheme.value,
                    isPremium = isPremium
                )
            }
            composable(
                Routes.BodyStyle,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) {
                BodyStyleScreen(
                    navController = navController,
                    themeViewModel = themeViewModel,
                    isDarkTheme = isDarkTheme.value,
                    isPremium = isPremium
                )
            }
            composable(
                Routes.MessagebarStyle,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) {
                MessageBarStyleScreen(
                    navController = navController,
                    themeViewModel = themeViewModel,
                    isDarkTheme = isDarkTheme.value,
                    isPremium = isPremium
                )
            }
            composable("temp") {
                TestMessages()
            }
            composable(
                route = Routes.AnimateChat,
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) {
                AnimateChatScreen(
                    navController = navController,
                    isDarkTheme = isDarkTheme.value,
                    isPremium = isPremium
                )
            }
            composable(
                route = "livechat?chatId={chatId}&rStart={rStart}&rEnd={rEnd}&settings={settings}",
                arguments = listOf(
                    navArgument("chatId") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("rStart") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("rEnd") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("settings") { type = NavType.StringType; defaultValue = "11" }
                ),
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getInt("chatId")!!
                val rangeStart = backStackEntry.arguments?.getInt("rStart")!!
                val rangeEnd = backStackEntry.arguments?.getInt("rEnd")!!
                val settings = backStackEntry.arguments?.getString("settings")!!
                LiveChatScreen(
                    chatId = chatId,
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    isTypingEnabled = settings[0] == '1',
                    isInputTypingEnabled = settings[1] == '1',
                    navController = navController,
                    isDarkTheme = isDarkTheme.value,
                    chatMediaViewModel = chatMediaViewModel
                )
            }
            composable(
                route = "stats/{chatId}",
                arguments = listOf(
                    navArgument("chatId") { type = NavType.IntType; defaultValue = 0 }
                ),
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { screenWidthPx },
                        animationSpec = tween(400)
                    )
                }) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getInt("chatId") ?: 0
                StatisticsScreen(
                    chatId = chatId,
                    navController = navController,
                    isDarkTheme = isDarkTheme.value,
                    isPremium = isPremium
                )
                if (prefs.getBoolean("isNew", true)) {
                    prefs.edit { putBoolean("isNew", false) }
                }
            }
        }
    }
}
