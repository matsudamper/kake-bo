package net.matsudamper.money.frontend.common.base.nav.user

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

@Stable
public interface ScreenNavController {
    /**
     * 生きている保存するべきID
     */
    public val savedScopeKeys: Set<String>
    public val backstackEntries: List<IScreenStructure>
    public val currentBackstackEntry: IScreenStructure?

    public val canGoBack: Boolean

    public val backDestinationEntry: IScreenStructure?

    public fun back()

    /**
     * @param savedState TODO 使ってないので消す
     */
    public fun navigate(
        navigation: IScreenStructure,
        savedState: Boolean = false,
    )

    public fun navigateReplace(navigation: IScreenStructure)

    /**
     * 現在の画面は残したまま、バックスタックでその一つ前にある画面を差し替える。
     * 一つ前の画面が無いときは何もしない。
     */
    public fun replaceEntryBeforeCurrent(navigation: IScreenStructure)

    public fun navigateToHome()

    public fun navigateToLogin()

    public interface RemovedBackstackEntryListener {
        public fun onRemoved(entry: IScreenStructure)
    }
}

@Composable
public expect fun rememberMainScreenNavController(initial: IScreenStructure): ScreenNavController

public interface DirectionTitle {
    public val title: String
}

public interface DirectionUrl {
    public val placeholderUrl: String
}

public interface Direction : DirectionTitle, DirectionUrl
