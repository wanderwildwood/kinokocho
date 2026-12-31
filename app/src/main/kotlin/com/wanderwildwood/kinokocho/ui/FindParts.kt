package com.wanderwildwood.kinokocho.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.kinokocho.JournalViewModel
import com.wanderwildwood.kinokocho.R
import com.wanderwildwood.kinokocho.data.ObservationPhoto
import com.wanderwildwood.kinokocho.key.KeyEngine
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The pieces of one find's page.
 */

/** The find's photograph, large. A tap opens all of them. */
@Composable
internal fun FindPhoto(photo: ObservationPhoto, onClick: () -> Unit) {
    val context = LocalContext.current
    val file = File(photoDir(context), photo.fileName)
    // Read off the main thread; null until read, so its room is kept and nothing moves.
    val read by produceState<Result<ImageBitmap>?>(null, photo.fileName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = 4 },
                )?.asImageBitmap() ?: error("unreadable")
            }
        }
    }
    val slot = PhotoSlot.entries.firstOrNull { it.id == photo.slot }
        ?.let { stringResource(it.labelRes) } ?: photo.slot
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .height(112.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.entry_section_photographs),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = read?.getOrNull()
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = slot,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(112.dp).keepColors(),
            )
        } else if (read != null) {
            TextMMD(stringResource(R.string.entry_photo_missing), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * Dangerous, and not ruled out: in a rim, on the find's own page, every name and what would
 * settle it in full. Nothing here is cut off or folded away.
 */
@Composable
internal fun DangerBox(
    vm: JournalViewModel,
    lethal: List<KeyEngine.SafetyNote>,
    onCandidate: (String) -> Unit,
) {
    val resources = LocalContext.current.resources
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        TextMMD(
            stringResource(R.string.entry_section_dangerous),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        TextMMD(
            stringResource(R.string.entry_dangerous_tap),
            style = MaterialTheme.typography.bodySmall,
        )
        lethal.take(MOST_HAZARDS).forEach { note ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onCandidate(note.taxon.id) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The drawing beside the name, on the one screen where a person is
                // most likely to be holding the thing. A shape is quicker to check
                // against a mushroom in your hand than a sentence is.
                TaxonPlate.of(note.taxon.id)?.let { plate ->
                    Image(
                        painter = painterResource(plate),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.size(52.dp).padding(end = 8.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    TextMMD(
                        note.taxon.commonName
                            ?.let { "${note.taxon.scientificName} — $it" }
                            ?: note.taxon.scientificName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (note.discriminators.isNotEmpty()) {
                        TextMMD(
                            stringResource(
                                R.string.entry_would_settle,
                                note.discriminators
                                    .mapNotNull { vm.schema.character(it)?.inFull(resources) }
                                    .distinct()
                                    .take(4)
                                    .joinToString(", "),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Icon(Icons.ChevronRight, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        if (lethal.size > MOST_HAZARDS) {
            TextMMD(
                stringResource(R.string.entry_dangerous_more, lethal.size - MOST_HAZARDS),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** A quiet row: what it is, what is there under it, and a dotted rule. */
@Composable
internal fun FindRow(
    label: String,
    value: String,
    bold: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    onClick: () -> Unit,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                TextMMD(label, style = MaterialTheme.typography.bodyMedium)
                TextMMD(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.ChevronRight, contentDescription = null, modifier = Modifier.size(24.dp))
        }
        DottedRule(start = 0.dp)
    }
}

/** The two things done most to a find that is open. */
@Composable
internal fun FindButtons(onAddPhoto: () -> Unit, onContinue: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(HOUSE_GAP),
    ) {
        HouseButton(stringResource(R.string.entry_photo), onAddPhoto, Modifier.weight(1f))
        HouseButton(stringResource(R.string.entry_answer_more), onContinue, Modifier.weight(1f), on = true)
    }
}

/** The find's menu: asking someone, and deleting, which asks twice; the journal then offers Undo. */
@Composable
internal fun FindMenu(uuid: String, onAsk: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    EInkDialog(onDismiss = onDismiss) {
        ArmedScope(Modifier.weight(1f, fill = false)) {
            // Scrolls where a turned screen or a large font leaves too little room.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                var armed by rememberArmedFlag(uuid)
                HouseButton(
                    stringResource(R.string.entry_ask_someone),
                    onAsk,
                    Modifier.fillMaxWidth(),
                )
                HouseButton(
                    stringResource(if (armed) R.string.journal_delete_armed else R.string.entry_delete),
                    { if (armed) onDelete() else armed = true },
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    maxLines = 3,
                )
                HouseButton(
                    stringResource(R.string.about_close),
                    onDismiss,
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                )
            }
        }
    }
}
