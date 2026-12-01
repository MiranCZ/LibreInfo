package io.github.mirancz.libreinfo.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.model.Stop
import io.github.mirancz.libreinfo.ui.theme.extendedColors
import io.github.mirancz.libreinfo.settings.Preferences

class StopViewModel : ViewModel() {
    private val _liked = mutableStateOf(false)
//    private val _isRefreshing = mutableStateOf(false)
    val liked = _liked
//    val refreshing = _isRefreshing

    fun toggleLiked() {
        _liked.value = !_liked.value
    }

    fun setLiked(value: Boolean) {
        _liked.value = value
    }

//    fun setRefreshing(value: Boolean) {
//        _isRefreshing.value = value
//    }
}


@Composable
fun FavouriteStopAction(stop: Stop) {
    FavouriteStopAction(stop.id.toInt())
}

@Composable
fun FavouriteStopAction(stopId: Short) {
    FavouriteStopAction(stopId.toInt())
}

/** Toolbar heart that marks stop with [stopId] as a favourite. */
@Composable
fun FavouriteStopAction(stopId: Int) {
    val vm: StopViewModel = viewModel()
    val liked by vm.liked

    LikeAction(liked) {
        vm.setLiked(it)
        Preferences.favouriteStops.setFavourite(stopId, it)
    }
}

@Composable
fun LikeAction(initialLiked: Boolean, onSwitch: (Boolean) -> Unit) {
    var liked by remember{ mutableStateOf(initialLiked) }

    IconButton(onClick = {
        liked = !liked
        onSwitch(liked)
    }) {
        if (liked) {
            Icon(
                painter = painterResource(R.drawable.heart_solid),
                contentDescription = "Unlike",
                tint = MaterialTheme.extendedColors.favourite,
                modifier = Modifier.size(32.dp)
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.heart_regular),
                contentDescription = "Like",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
