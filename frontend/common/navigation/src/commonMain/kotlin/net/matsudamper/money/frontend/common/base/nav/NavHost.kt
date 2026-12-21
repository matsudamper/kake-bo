package net.matsudamper.money.frontend.common.base.nav

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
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
    entryProvider: (IScreenStructure) -> NavEntry<IScreenStructure>,
    entryDecorators: ImmutableList<EntryDecorator>,
    frameStrategy: NavFrameStrategy,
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
    val decoratedEntries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryProvider = entryProvider,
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
    )
    val sceneState = rememberSceneState(
        entries = decoratedEntries,
        sceneStrategies = listOf(SinglePaneSceneStrategy()),
        onBack = onBack,
    )
    val navigationEventState = rememberNavigationEventState(sceneState)
    NavigationBackHandler(
        sceneState = sceneState,
        state = navigationEventState,
        onBackCompleted = onBack,
    )
    val backGestureTransition = navigationEventState.transitionState
    val backDestinationScreen = navController.backDestinationEntry
    val frameState = if (backGestureTransition is NavigationEventTransitionState.InProgress && backDestinationScreen != null) {
        NavFrameState(
            currentScreen = backStack.last(),
            backGesture = NavFrameState.BackGesture(
                destinationScreen = backDestinationScreen,
                progress = backGestureTransition.latestEvent.progress,
            ),
        )
    } else {
        NavFrameState(
            currentScreen = backStack.last(),
            backGesture = null,
        )
    }
    frameStrategy.Frame(frameState) {
        NavDisplay(
            sceneState = sceneState,
            navigationEventState = navigationEventState,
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
