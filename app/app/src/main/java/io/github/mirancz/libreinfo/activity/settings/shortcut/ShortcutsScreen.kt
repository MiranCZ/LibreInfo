package io.github.mirancz.libreinfo.activity.settings.shortcut

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ModeEditOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.ShortcutManager
import io.github.mirancz.libreinfo.nav.NavResultEffect
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.nav.NavState
import io.github.mirancz.libreinfo.parsing.storage.manager.AppContainer
import io.github.mirancz.libreinfo.parsing.storage.manager.IdStorage
import io.github.mirancz.libreinfo.settings.Preferences
import io.github.mirancz.libreinfo.ui.ScreenScaffold
import io.github.mirancz.libreinfo.ui.components.AsyncContent
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.theme.extendedColors
import io.github.mirancz.libreinfo.util.load.LoadResult
import io.github.mirancz.libreinfo.util.load.LoadState
import io.github.mirancz.libreinfo.util.load.rememberLoad
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableColumn
import java.util.ArrayList

@Composable
fun ShortcutsScreen(state: NavState) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val storage = rememberLoad() {
        AppContainer.storageProvider.getInstance()
    }

    DisposableEffect(Unit) {
        onDispose {
            val state = storage.state
            if (state is LoadState.Success) {
                ShortcutManager.syncShortcuts(context, state.data)
            }

        }
    }

    var shortcuts by remember { mutableStateOf(Preferences.shortcuts.shortcuts.toList()) }

    NavResultEffect<Shortcut>("shortcut") {
        Preferences.shortcuts.add(it)
        shortcuts = Preferences.shortcuts.shortcuts.toList()
    }



    var reorder by remember { mutableStateOf(false) }

    ScreenScaffold(stringResource(R.string.shortcuts), onBack = state.onBack, actions = {
        if (!shortcuts.isEmpty() && storage.state is LoadState.Success) {
            IconButton(onClick = { reorder = !reorder }) {
                if (reorder) {
                    Icon(
                        Icons.Default.Done,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }) {
        AsyncContent(storage) { storage ->
            Column(
                Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                if (reorder) {
                    ReorderableShortcuts(shortcuts, storage) { from, to ->
                        shortcuts = shortcuts.toMutableList().apply {
                            add(to, removeAt(from))
                        }

                        Preferences.shortcuts.move(from, to)
                    }
                } else {
                    DeletableShortcuts(shortcuts, storage) {
                        shortcuts = shortcuts.toMutableList().apply {
                            remove(it)
                        }

                        Preferences.shortcuts.remove(it)
                    }

                    if (shortcuts.size < 4) {
                        Spacer(Modifier.height(4.dp))
                        CreateShortcut(state)
                    }
                }
            }
        }

    }
}

@Composable
private fun DeletableShortcuts(
    shortcuts: List<Shortcut>,
    storage: IdStorage,
    onClick: (Shortcut) -> Unit
) {
    Column {
        for (item in shortcuts) {
            ShortcutEntry(
                item,
                storage,
                draggable = false,
                onIconClick = {
                    onClick(item)
                }
            )
        }
    }
}

@Composable
private fun ReorderableShortcuts(
    shortcuts: List<Shortcut>,
    storage: IdStorage,
    onSettle: (fromIndex: Int, toIndex: Int) -> Unit
) {
    ReorderableColumn(shortcuts, onSettle = onSettle) { i, item, isDragging ->
        key(item) {
            ReorderableItem() {
                ShortcutEntry(
                    item,
                    storage,
                    draggable = true,
                    Modifier
                        .draggableHandle()
                        .then(
                            if (isDragging) {
                                Modifier.scale(1.02f)
                            } else {
                                Modifier
                            }
                        ),
                    if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
                )
            }
        }
    }
}

@Composable
private fun ShortcutEntry(
    shortcut: Shortcut,
    storage: IdStorage,
    draggable: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    onIconClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val onClick = if (draggable) {
        {}
    } else null

    val iconChild = @Composable {
        if (draggable) {
            Icon(
                Icons.Default.DragHandle,
                contentDescription = null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = null,
                Modifier.size(20.dp),
                tint = Color.Red
            )
        }
    }


    Container(onClick = onClick, modifier.padding(4.dp), color = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(shortcut.icon()),
                contentDescription = null,
                Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(8.dp))

            Text(shortcut.text(context, storage), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))

            Spacer(Modifier.weight(0.1f))

            if (onIconClick != null) {
                IconButton(onClick = onIconClick, modifier = Modifier.size(24.dp), shape = RoundedCornerShape(4.dp)) {
                    iconChild()
                }
            } else {
                iconChild()
            }
        }
    }
}


@Composable
private fun CreateShortcut(state: NavState) {
    Container(
        onClick = {
            state.onNavigate(NavRoute.Settings.Shortcuts.SelectShortcut("shortcut"))
        },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .border(
                4.dp,
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(vertical = 4.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.add_circle),
                contentDescription = null,
                Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(8.dp))

            Text(stringResource(R.string.add_new_shortcut), fontWeight = FontWeight.Medium)
        }
    }
}