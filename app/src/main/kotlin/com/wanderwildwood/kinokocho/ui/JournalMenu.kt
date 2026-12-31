package com.wanderwildwood.kinokocho.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wanderwildwood.kinokocho.R

/** What the journal's i opens: the way to back the journal up or restore it, and About. */
@Composable
fun JournalMenu(onDismiss: () -> Unit, onBackup: () -> Unit, onAbout: () -> Unit) {
    EInkDialog(onDismiss = onDismiss) {
        // Scrolls where a turned screen or a large font leaves too little room.
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            HouseButton(
                label = stringResource(R.string.backup_row),
                onClick = onBackup,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            )
            HouseButton(
                label = stringResource(R.string.menu_about),
                onClick = onAbout,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
            )
            HouseButton(
                label = stringResource(R.string.about_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 48.dp),
            )
        }
    }
}
