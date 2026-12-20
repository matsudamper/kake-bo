package net.matsudamper.money.ui.root

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import net.matsudamper.money.frontend.common.base.lifecycle.LocalScopedObjectStore
import net.matsudamper.money.frontend.common.base.nav.user.ScreenStructure
import net.matsudamper.money.frontend.common.di.LocalKoin
import net.matsudamper.money.frontend.common.ui.screen.importedmail.root.ImportedMailScreen
import net.matsudamper.money.frontend.common.viewmodel.importedmail.root.ImportedMailScreenGraphqlApi
import net.matsudamper.money.frontend.common.viewmodel.importedmail.root.ImportedMailScreenViewModel

@Composable
internal fun ImportedMailScreenContainer(
    current: ScreenStructure.ImportedMail,
    viewModelEventHandlers: ViewModelEventHandlers,
    windowInsets: PaddingValues,
    navigateToBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val koin = LocalKoin.current
    val viewModel = LocalScopedObjectStore.current.putOrGet(current.id) {
        ImportedMailScreenViewModel(
            scopedObjectFeature = it,
            api = ImportedMailScreenGraphqlApi(
                graphqlClient = koin.get(),
            ),
            importedMailId = current.id,
        )
    }
    val latestNavigateToBack by rememberUpdatedState(navigateToBack)
    LaunchedEffect(viewModel.viewModelEventHandler) {
        viewModelEventHandlers.handleImportedMailScreen(
            handler = viewModel.viewModelEventHandler,
            navigateToBack = { latestNavigateToBack() },
        )
    }

    ImportedMailScreen(
        modifier = modifier.fillMaxSize(),
        uiState = viewModel.uiStateFlow.collectAsState().value,
        windowInsets = windowInsets,
    )
}
