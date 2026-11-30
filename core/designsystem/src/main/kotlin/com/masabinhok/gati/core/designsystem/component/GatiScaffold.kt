package com.masabinhok.gati.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.masabinhok.gati.core.designsystem.R

/**
 * The standard page: a compact top bar (bold title, optional subtitle, back
 * arrow) over the content. The bar is flat at rest and picks up a light tint
 * once the content scrolls under it.
 *
 * Main tabs (no [onBack]) get a larger title, like the top of a home screen.
 * [content] receives padding that you must apply to your list
 * (`LazyColumn(contentPadding = rememberListPadding(padding))`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatiScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            title,
                            style = if (onBack == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.ds_back))
                        }
                    }
                },
                actions = actions,
                scrollBehavior = scroll,
                expandedHeight = if (onBack == null) 76.dp else 64.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        content = content,
    )
}

/** Space left under the last item so it clears floating buttons comfortably. */
val ListBottomSpacing = 24.dp

/**
 * Standard padding for a list inside [GatiScaffold]. Reads the scaffold's
 * padding lazily (during layout), so it always matches the bars.
 */
@Composable
fun rememberListPadding(scaffoldPadding: PaddingValues): PaddingValues =
    remember(scaffoldPadding) { ListPadding(scaffoldPadding) }

private class ListPadding(private val inner: PaddingValues) : PaddingValues {
    override fun calculateTopPadding() = inner.calculateTopPadding() + 8.dp
    override fun calculateBottomPadding() = inner.calculateBottomPadding() + ListBottomSpacing
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 16.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 16.dp
}
