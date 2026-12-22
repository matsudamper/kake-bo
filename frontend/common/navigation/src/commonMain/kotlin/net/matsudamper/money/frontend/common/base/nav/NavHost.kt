package net.matsudamper.money.frontend.common.base.nav

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import net.matsudamper.money.frontend.common.base.ImmutableList
import net.matsudamper.money.frontend.common.base.Logger
import net.matsudamper.money.frontend.common.base.lib.rememberSaveableStateHolder
import net.matsudamper.money.frontend.common.base.lifecycle.LocalScopedObjectStore
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.ScreenNavController

@Immutable
public fun interface EntryDecorator {
    @Composable
    public fun Decorate(contentKey: IScreenStructure, content: @Composable () -> Unit)
}

@Composable
public fun NavHost(
    navController: ScreenNavController,
    entryProvider: @Composable (framePadding: PaddingValues) -> (IScreenStructure) -> NavEntry<IScreenStructure>,
    entryDecorators: ImmutableList<EntryDecorator>,
    frameStrategy: NavFrameStrategy,
    sceneStrategy: SceneStrategy<IScreenStructure>,
    onBack: () -> Unit = {
        if (navController.canGoBack) {
            navController.back()
        }
    },
) {
    val backStack by rememberUpdatedState(navController.backstackEntries)

    LaunchedEffect(navController.currentBackstackEntry) {
        Logger.d("Navigation", "${navController.currentBackstackEntry}")
    }
    val holder = rememberSaveableStateHolder("nav_display")
    val scopedObjectStoreOwner = rememberScopedObjectStoreOwner("NavHost")
    NavHostScopeLifecycleHandler(
        navController = navController,
        savedStateHolder = holder,
        scopedObjectStoreOwner = scopedObjectStoreOwner,
    )
    frameStrategy.Frame(
        NavFrameState(
            currentScreen = backStack.last(),
            backGesture = rememberNavDisplayBackGesture(navController),
        ),
    ) { framePadding ->
        NavDisplay(
            backStack = backStack,
            entryProvider = entryProvider(framePadding),
            entryDecorators = entryDecorators.map { decorator ->
                NavEntryDecorator<IScreenStructure>(
                    onPop = { },
                    decorate = { entry ->
                        val structure = (entry.contentKey as ContentKeyWrapper).key
                        decorator.Decorate(structure) {
                            entry.Content()
                        }
                    },
                )
            }.plus(
                remember {
                    listOf(
                        NavEntryDecorator(
                            onPop = {
                                // NavHostScopeProviderで削除を管理する
                            },
                            decorate = { entry ->
                                val structure = (entry.contentKey as ContentKeyWrapper).key

                                holder.SaveableStateProvider(structure.scopeKey) {
                                    entry.Content()
                                }
                            },
                        ),
                        NavEntryDecorator(
                            onPop = {
                                // NavHostScopeProviderで削除を管理する
                            },
                            decorate = { entry ->
                                val structure = (entry.contentKey as ContentKeyWrapper).key

                                CompositionLocalProvider(
                                    LocalScopedObjectStore provides scopedObjectStoreOwner
                                        .createOrGetScopedObjectStore(structure.sameScreenId),
                                ) {
                                    entry.Content()
                                }
                            },
                        ),
                    )
                },
            ),
            onBack = onBack,
            sceneStrategies = listOf(sceneStrategy),
            predictivePopTransitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 1600.0f,
                        ),
                    ),
                    initialContentExit = fadeOut(
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 1600.0f,
                        ),
                    ),
                )
            },
        )
    }
}

@Composable
private fun rememberNavDisplayBackGesture(navController: ScreenNavController): NavFrameState.BackGesture? {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    return if (dispatcher == null) {
        null
    } else {
        val transitionState by dispatcher.transitionState.collectAsState()
        val history by dispatcher.history.collectAsState()
        createNavDisplayBackGesture(
            transitionState = transitionState,
            history = history,
            destinationScreen = navController.backDestinationEntry,
        )
    }
}

private fun createNavDisplayBackGesture(
    transitionState: NavigationEventTransitionState,
    history: NavigationEventHistory,
    destinationScreen: IScreenStructure?,
): NavFrameState.BackGesture? {
    if (transitionState !is NavigationEventTransitionState.InProgress) return null
    if (transitionState.direction != NavigationEventTransitionState.TRANSITIONING_BACK) return null
    val isNavDisplayHandling = history.mergedHistory.getOrNull(history.currentIndex) is SceneInfo<*>
    if (isNavDisplayHandling.not() || destinationScreen == null) return null

    return NavFrameState.BackGesture(
        destinationScreen = destinationScreen,
        progress = transitionState.latestEvent.progress,
    )
}

public data class ContentKeyWrapper(
    val key: IScreenStructure,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContentKeyWrapper) return false

        if (key.sameScreenId != other.key.sameScreenId) return false

        return true
    }

    override fun hashCode(): Int {
        return key.sameScreenId.hashCode()
    }
}

public interface ScopedObjectStoreOwner {
    public fun createOrGetScopedObjectStore(key: Any): ScopedObjectStore
    public fun removeScopedObjectStore(key: Any)
    public fun keys(): Set<Any>
}

internal class InMemoryScopedObjectStoreOwnerImpl() : ScopedObjectStoreOwner {
    private val scopedObjectStore = mutableMapOf<Any, ScopedObjectStore>()

    override fun createOrGetScopedObjectStore(key: Any): ScopedObjectStore {
        val store = scopedObjectStore[key] ?: ScopedObjectStore()
        scopedObjectStore[key] = store
        return store
    }

    override fun removeScopedObjectStore(key: Any) {
        scopedObjectStore.remove(key)?.clearAll()
    }

    override fun keys(): Set<Any> {
        return scopedObjectStore.keys
    }
}

@Composable
public expect fun rememberScopedObjectStoreOwner(key: String): ScopedObjectStoreOwner
