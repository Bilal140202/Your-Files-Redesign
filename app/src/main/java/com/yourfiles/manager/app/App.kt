package com.yourfiles.manager.app

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import com.yourfiles.manager.data.db.AppDatabase
import com.yourfiles.manager.utils.SavedMemoryTracker
import com.yourfiles.manager.utils.TrashManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class App : Application() {

    lateinit var imageLoader: ImageLoader
    lateinit var db: AppDatabase

    override fun onCreate() {
        super.onCreate()
        instance = this
        initDB()
        initLibraries()
        SavedMemoryTracker.initialize()
        DarkModeSetting.load(applicationContext)
        AppThemeManager.load(applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            TrashManager.cleanupOldTrash(applicationContext)
        }
    }

    private fun initDB() {
        db = Room.databaseBuilder(
            instance.applicationContext, AppDatabase::class.java, "yourfiles-database"
        ).fallbackToDestructiveMigration(true).build()
    }

    private fun initLibraries() {
        imageLoader = ImageLoader.Builder(instance).memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED).components {
                add(VideoFrameDecoder.Factory())
            }.crossfade(true).build()
    }

    companion object {
        lateinit var instance: App
            private set
    }
}

/** Motion tokens — the app's single source of timing truth. */
object MotionTokens {
    const val EMPHASIZED_MS = 320
    const val NORMAL_MS = 240
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val ExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
}


@ExperimentalFoundationApi
@Composable
fun YourFilesApp(
    modifier: Modifier = Modifier,
    startDestination: String = Routes.HOME,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    // ── Dark mode (Light / Dark / Follow system) ─────────────────────────
    val isDark = DarkModeSetting.resolve()

    CompositionLocalProvider(LocalNavController provides navController) {
        com.yourfiles.manager.app.uim3.theme.AppTheme(
            darkTheme = isDark,
            themeColors = AppThemeManager.currentThemeColors.value,
        ) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    com.yourfiles.manager.presentation.ui.components.ESDrawerContent(
                        drawerState,
                        currentRoute = navController.currentDestination?.route,
                    )
                },
            ) {
                NavHost(
                    modifier = modifier,
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = {
                        fadeIn(tween(MotionTokens.EMPHASIZED_MS, easing = MotionTokens.EmphasizedEasing)) +
                                slideInHorizontally(MotionTokens.EMPHASIZED_MS, initialOffsetX = { it / 4 }, animationSpec = tween(MotionTokens.EMPHASIZED_MS, easing = MotionTokens.EmphasizedEasing))
                    },
                    exitTransition = {
                        fadeOut(tween(MotionTokens.NORMAL_MS, easing = MotionTokens.ExitEasing)) +
                                slideOutHorizontally(MotionTokens.NORMAL_MS, targetOffsetX = { -it / 6 }, animationSpec = tween(MotionTokens.NORMAL_MS, easing = MotionTokens.ExitEasing))
                    },
                    popEnterTransition = {
                        fadeIn(tween(MotionTokens.EMPHASIZED_MS, easing = MotionTokens.EmphasizedEasing)) +
                                slideInHorizontally(MotionTokens.EMPHASIZED_MS, initialOffsetX = { -it / 6 }, animationSpec = tween(MotionTokens.EMPHASIZED_MS, easing = MotionTokens.EmphasizedEasing))
                    },
                    popExitTransition = {
                        fadeOut(tween(MotionTokens.NORMAL_MS, easing = MotionTokens.ExitEasing)) +
                                slideOutHorizontally(MotionTokens.NORMAL_MS, targetOffsetX = { it / 4 }, animationSpec = tween(MotionTokens.NORMAL_MS, easing = MotionTokens.ExitEasing))
                    },
                    builder = buildAppGraph(drawerState, scope, navController)
                )
            }
        }
    }
}
