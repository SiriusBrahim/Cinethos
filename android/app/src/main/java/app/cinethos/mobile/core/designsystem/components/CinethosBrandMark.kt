package app.cinethos.mobile.core.designsystem.components

import app.cinethos.mobile.R
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun CinethosBrandMark(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 42.dp
) {
    Image(
        painter = painterResource(id = R.drawable.cinethos_mark),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier.then(Modifier)
            .size(size)
    )
}
