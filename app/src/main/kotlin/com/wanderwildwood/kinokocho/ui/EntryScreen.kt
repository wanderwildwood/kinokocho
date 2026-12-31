package com.wanderwildwood.kinokocho.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.Spacer
import android.graphics.BitmapFactory
import java.io.File
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.mudita.mmd.components.text.TextMMD
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.kinokocho.JournalViewModel
import com.wanderwildwood.kinokocho.R
import com.wanderwildwood.kinokocho.key.Hazard
import com.wanderwildwood.kinokocho.schema.Character
import com.mudita.mmd.components.lazy.LazyRowMMD
import androidx.compose.foundation.lazy.rememberLazyListState

/**
 * One find, read back.
 *
 * Separate from the question screen because reading and writing are different jobs. A
 * walk produces an entry in a few minutes standing up; the useful part happens later,
 * at a table, when the spore print has dropped and there is time to see what was
 * missed. This is that screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    vm: JournalViewModel,
    draft: JournalViewModel.Draft,
    onContinue: () -> Unit,
    onAddPhoto: () -> Unit,
    onClose: () -> Unit,
    onCandidate: (String) -> Unit = {},
    onDelete: () -> Unit = {},
) {
    /*
     * Keyed on the answers, because nothing else changes them.
     *
     * All three walk the whole pack, and this screen holds three text fields: the place,
     * the note, and what it turned out to be. Every keystroke in any of them changes the
     * draft, recomposes, and re-ranked a hundred taxa, re-scored every character for the
     * advice list, and rebuilt the safety notes — measured at about two milliseconds a
     * keystroke on a laptop, which is not two milliseconds on the phone this is for.
     * Typing a name is not a reason to work out what the mushroom might be again.
     */
    val ranking = remember(draft.answers) { vm.engine.rank(draft.answers) }
    val missing = remember(draft.answers) { vm.engine.mostValuableMissing(draft.answers) }
    val safety = remember(draft.answers) { vm.engine.safetyNotes(draft.answers) }
    val sporePrintPending = "spore_print" !in draft.answers.values.keys
    val resources = LocalContext.current.resources

    // The keyboard takes room from the list (adjustResize in the manifest) and the field being
    // typed in is brought whole onto what is left, so the date stays at the top.
    val list = rememberLazyListState()
    val typing = rememberTypingIn(list)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    TopAppBarMMD(title = { TextMMD(dateOf(draft.recordedAt)) })
    PagedColumn(
        Modifier.weight(1f).then(typing.listModifier()),
        state = list,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 12.dp),
        showCutRow = true,
    ) {
        item {
            if (draft.placeNote.isNotBlank()) {
                TextMMD(draft.placeNote, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
            }
            val n = draft.answers.answeredCount
            val p = draft.photos.size
            TextMMD(
                stringResource(
                    R.string.entry_counts,
                    pluralStringResource(R.plurals.entry_characters, n, n),
                    pluralStringResource(R.plurals.entry_photographs, p, p),
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
            // Why an entry stays open overnight, so it is said at the top. Gone once the print
            // is recorded, or once the reader has said they tried and it never dropped.
            if (sporePrintPending && "spore_print" !in draft.answers.notTested) {
                TextMMD(
                    stringResource(R.string.entry_spore_print_pending),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        /*
         * The characters that cannot be got in a wood, answered here.
         *
         * These are the reason an entry stays open overnight, and they are the only
         * ones the question screen will never offer: nextQuestion asks field
         * characters, because standing in a wood being asked for a spore print is
         * useless. So they live here, at the table, where the answer exists.
         */
        val deferred = vm.schema.characters
            .filter { it.availability == Character.Availability.DEFERRED }
            .filter { vm.schema.isApplicable(it.id, draft.answers.values) }
            .filter { it.id !in draft.answers.values.keys }

        if (deferred.isNotEmpty()) {
            item {
                Section(stringResource(R.string.entry_section_deferred))
                if (sporePrintPending) {
                    TextMMD(
                        stringResource(R.string.entry_spore_print_how),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            items4(deferred.size) { i ->
                val character = deferred[i]
                var open by remember(character.id) { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    OutlinedButtonMMD(
                        onClick = { open = !open },
                        modifier = Modifier.fillMaxWidth(),
                    ) { TextMMD(character.label) }

                    if (open) {
                        vm.schema.valuesOf(character).forEach { value ->
                            OutlinedButtonMMD(
                                onClick = {
                                    vm.answer(character.id, setOf(value.id))
                                    open = false
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            ) { TextMMD(value.label) }
                        }
                        // Not answering is a real answer here: a print that never
                        // dropped is a fact about the specimen, not a gap in the record.
                        OutlinedButtonMMD(
                            onClick = { vm.skip(character.id); open = false },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) { TextMMD(stringResource(R.string.entry_deferred_cannot_say)) }
                    }
                }
            }
        }

        // Never a name and never a percentage. This is a list of what has not been
        // ruled out, and the wording has to keep saying so.
        if (draft.answers.answeredCount > 0) {
            item {
                Section(stringResource(R.string.entry_section_not_ruled_out))
                val live = ranking.live
                TextMMD(
                    // Not "0 of 110 still fit", printed above four names. Answers
                    // contradict one another often — a real mushroom against a
                    // description of a typical one — and when they do, the honest
                    // thing is to say so and still show the nearest, rather than a
                    // count that argues with the list beneath it.
                    if (live.isEmpty()) {
                        stringResource(R.string.entry_nothing_fits)
                    } else {
                        stringResource(R.string.entry_still_fit, live.size, ranking.candidates.size)
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                /*
                 * The ones that fit, under a heading that says they fit.
                 *
                 * This listed `ranking.candidates` — everything, in score order — while
                 * the line above it counted only those with no mismatches. The two
                 * disagreed, because the sort is on score alone and a mismatch is worth
                 * -2.0 against a full match's +1.0: three good matches and one
                 * contradiction still outranks two partial matches and none. Found by
                 * searching the real pack, where "1 of 110 still fit" printed four names
                 * of which three were ruled out, the live one being a puffball and the
                 * first ruled-out one Agaricus campestris.
                 *
                 * The empty case still shows the nearest, which is deliberate and is
                 * what the wording above promises — a contradiction between answers is
                 * ordinary, and the useful response is the nearest few rather than a
                 * blank space.
                 */
                ranking.shortlist(4).forEach { c ->
                    TextMMD(
                        c.taxon.commonName?.let { "${c.taxon.scientificName} — $it" }
                            ?: c.taxon.scientificName,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCandidate(c.taxon.id) }
                            .padding(top = 6.dp, bottom = 6.dp),
                    )
                    c.uncheckedNote(vm.schema, resources)?.let {
                        TextMMD(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
            }
        }

        /*
         * Dangerous, and not ruled out.
         *
         * Names and what would settle them, and nothing else. This section used to carry
         * every lookalike note for every live hazard, and when the pack grew from
         * twenty-nine confusions to sixty-one it became two and a half screens of prose
         * — under the one heading in the app that a person might be reading while
         * holding the thing. Long is the same as unread here.
         *
         * The prose is on each mushroom's own page, which is now one tap from this list.
         * What belongs here is which of them are still live and what question would
         * remove them, because those are the two things a person can act on standing up.
         */
        val lethal = safety.filter { it.taxon.hazard.severity == Hazard.Severity.LETHAL }
        if (lethal.isNotEmpty()) {
            item {
                Section(stringResource(R.string.entry_section_dangerous))
                TextMMD(
                    stringResource(R.string.entry_dangerous_tap),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            items3(minOf(lethal.size, MOST_HAZARDS)) { i ->
                val note = lethal[i]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onCandidate(note.taxon.id) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The drawing beside the name, on the one screen where a person is
                    // most likely to be holding the thing. This list is the deadly
                    // candidates still in play, which is the set the plates were drawn
                    // for first — a shape is quicker to check against a mushroom in your
                    // hand than a sentence is.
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
                }
            }
            if (lethal.size > MOST_HAZARDS) {
                item {
                    TextMMD(
                        stringResource(R.string.entry_dangerous_more, lethal.size - MOST_HAZARDS),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        /*
         * What you did not write down.
         *
         * The point of the whole app, arguably. It is not a reproach about this find —
         * that mushroom is already back in the wood — it is what to look at first on
         * the next one. Three is enough; a list of everything unanswered is a list of
         * everything, and teaches nothing.
         */
        if (missing.isNotEmpty()) {
            item {
                Section(stringResource(R.string.entry_section_missing))
                missing.take(3).forEach { (characterId, _) ->
                    val character = vm.schema.character(characterId) ?: return@forEach
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        /*
                         * The first drawn state of the character, as a reminder of what
                         * the question even looks like.
                         *
                         * The gutter is kept when there is no drawing, which is not
                         * padding for its own sake. The characters with no art are
                         * exactly the ones that cannot be drawn — smell, taste, the
                         * spore print, the KOH reaction — so they turn up in this list
                         * often, and without the space they started at the margin while
                         * their neighbours were indented behind an icon. Three advisory
                         * rows in three different places is not a list, it is a fault
                         * somebody has to decide to ignore.
                         */
                        val art = vm.schema.valuesOf(character).firstNotNullOfOrNull {
                            CharacterArt.of(characterId, it.id)
                        }
                        if (art != null) {
                            Icon(
                                painter = painterResource(art.drawable),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(32.dp).padding(end = 8.dp),
                            )
                        } else {
                            androidx.compose.foundation.layout.Spacer(
                                Modifier.size(32.dp).padding(end = 8.dp)
                            )
                        }
                        Column {
                            TextMMD(character.label, style = MaterialTheme.typography.bodySmall)
                            if (character.availability.name == "DEFERRED") {
                                TextMMD(
                                    stringResource(R.string.entry_missing_at_home),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }

        /*
         * Photographs, shown rather than counted. A thumbnail is also the only way to
         * notice that the picture of the base came out unusable before the specimen is
         * back in the wood — which is only useful if it can then be taken again, and
         * until now it could not: there was no way to remove a photograph at all, so the
         * first bad one in a slot stayed there for the life of the entry.
         *
         * Tapping arms it and a second tap removes it, per the house rule. A photograph
         * is a thing that cannot be got back once the mushroom is in the wood again, and
         * a thumbnail is small and a thumb is not.
         */
        if (draft.photos.isNotEmpty()) {
            item {
                Section(stringResource(R.string.entry_section_photographs))
                var arming by rememberArmedKey<String>(draft.uuid)

                // A thumbnail armed by a stray tap used to stay armed for as long as the
                // screen was open, so the next tap anywhere near it deleted a photograph.
                // Now it stays armed only until the next other touch, Back or leaving
                // (shared Armed.kt), with no timer.
                val context = LocalContext.current
                LazyRowMMD(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items3(draft.photos.size) { i ->
                        val photo = draft.photos[i]
                        val file = File(photoDir(context), photo.fileName)
                        // Read off the main thread, once per photograph: decoding in the
                        // middle of drawing held the screen still for each picture. Null
                        // until it has been read; then the picture, or a failure.
                        val thumb by produceState<Result<ImageBitmap>?>(null, photo.fileName) {
                            value = withContext(Dispatchers.IO) {
                                runCatching {
                                    BitmapFactory.decodeFile(
                                        file.absolutePath,
                                        // Sampled down: a phone camera JPEG decoded at full
                                        // size to fill a 96dp box is megabytes for nothing.
                                        BitmapFactory.Options().apply { inSampleSize = 8 },
                                    )?.asImageBitmap() ?: error("unreadable")
                                }
                            }
                        }
                        val bitmap = thumb?.getOrNull()
                        val armed = arming == photo.fileName
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (armed) {
                                    vm.deletePhoto(photo)
                                    arming = null
                                } else {
                                    arming = photo.fileName
                                }
                            },
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = photo.slot,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(96.dp).keepColors(),
                                )
                            } else if (thumb != null) {
                                TextMMD(stringResource(R.string.entry_photo_missing), style = MaterialTheme.typography.bodySmall)
                            } else {
                                // Still being read: its room kept, so nothing moves when it comes.
                                Spacer(Modifier.size(96.dp))
                            }
                            TextMMD(
                                if (armed) stringResource(R.string.entry_photo_remove)
                                else PhotoSlot.entries.firstOrNull { it.id == photo.slot }
                                    ?.let { stringResource(it.labelRes) } ?: photo.slot,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (armed) FontWeight.Bold else FontWeight.Normal,
                            )
                            if (armed) {
                                TextMMD(
                                    stringResource(R.string.entry_photo_tap_again),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }

        /*
         * How big it was.
         *
         * Not one of the questions, and deliberately. A measurement never leaves a
         * single taxon standing - published ranges overlap far too much for that - so
         * it loses to every state character the key could ask instead, and would sit at
         * the bottom of the queue for ever. But it is worth writing down and worth
         * scoring, so it is asked for here, with the place and the photographs, which
         * are the other things you record about the mushroom rather than deduce from it.
         *
         * Blank stays blank. Somebody who measured the cap and not the stem has said
         * something true, and filling the gap in for them would be inventing a number.
         */
        /*
         * And how old and how battered it is.
         *
         * These sit here for the same reason size does — they are facts about the
         * specimen rather than the species, and no taxon will ever declare "age: old".
         * Both had been in the schema from the start with no way to record them and no
         * taxon that could match them, which made them dead weight; [KeyEngine] now
         * reads age to decide how much a missing ring is allowed to rule out, which is
         * what the schema said it was for all along.
         */
        vm.schema.characters
            .filter { it.id == "age" || it.id == "condition" }
            .forEach { character ->
                item(key = character.id) {
                    Section(character.label)
                    val chosen = draft.answers.values[character.id].orEmpty()
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        vm.schema.valuesOf(character).forEach { value ->
                            val picked = value.id in chosen
                            val pick = {
                                vm.answer(
                                    character.id,
                                    if (picked) emptySet() else setOf(value.id),
                                )
                            }
                            if (picked) {
                                ButtonMMD(onClick = pick, modifier = Modifier.weight(1f)) {
                                    TextMMD(value.label)
                                }
                            } else {
                                OutlinedButtonMMD(
                                    onClick = pick,
                                    modifier = Modifier.weight(1f),
                                ) { TextMMD(value.label) }
                            }
                        }
                    }
                    if (character.id == "age" && "old" in chosen) {
                        TextMMD(
                            stringResource(R.string.entry_old_note),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

        vm.schema.characters
            .filter { it.kind == Character.Kind.MEASUREMENT }
            .forEach { character ->
                item(key = character.id) {
                    Section(character.label)
                    character.hint?.let {
                        TextMMD(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    vm.schema.valuesOf(character).forEach { value ->
                        var typed by remember(draft.uuid, value.id) {
                            mutableStateOf(draft.answers.measurements[value.id]?.toString() ?: "")
                        }
                        TextFieldMMD(
                            value = typed,
                            onValueChange = { entered ->
                                typed = entered.filter { it.isDigit() }.take(4)
                                vm.measure(mapOf(value.id to typed.toIntOrNull()))
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).keptWhole(typing),
                            label = { TextMMD(value.label) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                            ),
                            singleLine = true,
                        )
                    }
                }
            }

        /*
         * What it turned out to be.
         *
         * The answer arrives after the walk — from a forum, a friend, a book at the
         * kitchen table — and an entry could hold everything about a mushroom except
         * what it was. It sits above the shortlist rather than below it, because once
         * somebody has said, the shortlist is history.
         *
         * Free text, and the shortlist is offered as a shortcut and not as a menu: the
         * honest answer is often "a Russula, probably variata", or a name this pack has
         * never heard of. Pinning it to the pack would mean the app could only be told
         * things it already knew.
         */
        item {
            Section(stringResource(R.string.entry_section_identified))
            var name by remember(draft.uuid) { mutableStateOf(draft.identifiedAs) }
            TextFieldMMD(
                value = name,
                onValueChange = { name = it; vm.setIdentifiedAs(it) },
                modifier = Modifier.fillMaxWidth().keptWhole(typing),
                placeholder = { TextMMD(stringResource(R.string.entry_identified_placeholder)) },
                singleLine = true,
            )
            if (name.isBlank() && draft.answers.answeredCount > 0) {
                TextMMD(
                    stringResource(R.string.entry_identified_from_list),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
                // The same correction as above, for the same reason: a name offered to
                // be written down as what this turned out to be should not be one the
                // answers have already ruled out.
                ranking.shortlist(3).forEach { c ->
                    TextMMD(
                        c.taxon.scientificName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                name = c.taxon.scientificName
                                vm.setIdentifiedAs(name)
                            }
                            .padding(top = 6.dp),
                    )
                }
            }
        }

        // Where it was. Typing it is the default; the button asks for coarse location
        // only, because a foraging patch is not a thing to keep at metre precision.
        item {
            Section(stringResource(R.string.entry_section_where))
            PlaceField(
                place = draft.placeNote,
                latitude = draft.latitude,
                longitude = draft.longitude,
                onPlaceChange = vm::setPlaceNote,
                onPositionTaken = vm::setPosition,
                fieldModifier = Modifier.keptWhole(typing),
            )
            var note by remember(draft.uuid) { mutableStateOf(draft.note) }
            TextFieldMMD(
                value = note,
                onValueChange = { note = it; vm.setNote(it) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).keptWhole(typing),
                placeholder = { TextMMD(stringResource(R.string.entry_note_placeholder)) },
            )
        }

        item {
            Section(stringResource(R.string.entry_section_answers))
        }
        items2(draft, vm, onContinue)

        item {
            HorizontalDividerMMD(Modifier.padding(top = 12.dp))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButtonMMD(onClick = onAddPhoto, modifier = Modifier.weight(1f)) {
                    TextMMD(stringResource(R.string.entry_photo))
                }
                ButtonMMD(onClick = onContinue, modifier = Modifier.weight(1f)) {
                    TextMMD(stringResource(R.string.entry_answer_more))
                }
            }
            // The whole point of the record: handing it to someone who can look at it.
            val context = LocalContext.current
            val askChooserTitle = stringResource(R.string.entry_ask_chooser_title)
            val shareScope = rememberCoroutineScope()
            OutlinedButtonMMD(
                onClick = {
                    // Off the main thread: each photograph is checked, and perhaps rewritten,
                    // before it goes.
                    shareScope.launch {
                        val intent = withContext(Dispatchers.IO) {
                            ShareFind.intent(context, vm.schema, vm.engine, draft)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, askChooserTitle)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) { TextMMD(stringResource(R.string.entry_ask_someone)) }

            OutlinedButtonMMD(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) { TextMMD(stringResource(R.string.entry_close)) }
        }

        // Last, and apart from Close. Asked twice; the journal then offers Undo.
        item {
            var armed by rememberArmedFlag(draft.uuid)
            OutlinedButtonMMD(
                onClick = { if (armed) onDelete() else armed = true },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp),
            ) {
                TextMMD(
                    stringResource(if (armed) R.string.journal_delete_armed else R.string.entry_delete),
                    fontWeight = if (armed) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    }
}

/** The answers themselves, one line each, label and value. */
private fun androidx.compose.foundation.lazy.LazyListScope.items4(
    count: Int,
    content: @Composable (Int) -> Unit,
) = items(count) { content(it) }

/**
 * How many deadly candidates this screen names before it says "and more".
 *
 * Four is about what a person can hold in their head standing over a mushroom. The rest
 * are not hidden — the count is said, and every one of them is on the shortlist above.
 */
private const val MOST_HAZARDS = 4

private fun androidx.compose.foundation.lazy.LazyListScope.items3(
    count: Int,
    content: @Composable (Int) -> Unit,
) = items(count) { content(it) }

private fun androidx.compose.foundation.lazy.LazyListScope.items2(
    draft: JournalViewModel.Draft,
    vm: JournalViewModel,
    onContinue: () -> Unit,
) {
    val entries = draft.answers.values.entries.toList()
    val gaveUp = draft.answers.notTested.toList()
    if (entries.isEmpty() && gaveUp.isEmpty()) {
        item {
            TextMMD(
                stringResource(R.string.entry_answers_none),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        return
    }
    items(entries.size) { i ->
        val (characterId, chosen) = entries[i]
        val character = vm.schema.character(characterId)
        if (character != null) {
            // Tapping an answer reopens that question. Trying a different answer and
            // watching the list move is how a person learns which characters actually
            // decide anything — and the reader who wants to do that is the reader this
            // app is for.
            // Half and half, with a gap. The answer used to take whatever width it
            // wanted and the question got the rest, so a long pair ran together with no
            // space at all between them — "What is the base of theSimple, the same
            // width down". Both sides wrap now and neither can crush the other.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.revisit(characterId); onContinue() }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextMMD(
                    character.label,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextMMD(
                    chosen.mapNotNull { c ->
                        vm.schema.valuesOf(character).firstOrNull { it.id == c }?.label
                    }.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    /*
     * And what was looked at and given up on.
     *
     * These used to be invisible: an entry where the reader had honestly said "I looked
     * and cannot say" to four questions read "Nothing yet". That is the answer the
     * schema goes out of its way to treat as real — somebody who never cut the mushroom
     * has not established that it does not bruise — and the reader could not see they
     * had given it, or change their mind about it.
     */
    items(gaveUp.size) { i ->
        val character = vm.schema.character(gaveUp[i])
        if (character != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.revisit(character.id); onContinue() }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextMMD(
                    character.label,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextMMD(
                    if (character.notTested) stringResource(R.string.entry_answer_cannot_say) else stringResource(R.string.entry_answer_skipped),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDividerMMD(Modifier.padding(top = 14.dp))
    TextMMD(
        title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun dateOf(millis: Long): String = FindDate.shown(LocalContext.current, millis)
