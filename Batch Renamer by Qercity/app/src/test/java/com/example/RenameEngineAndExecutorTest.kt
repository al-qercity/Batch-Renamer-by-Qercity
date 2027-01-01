package com.example

import com.example.domain.BatchExecutor
import com.example.domain.CaseMode
import com.example.domain.DateSource
import com.example.domain.EntryOutcome
import com.example.domain.FileItem
import com.example.domain.FileRenameGateway
import com.example.domain.PlannedMove
import com.example.domain.RemovePreset
import com.example.domain.RenameEngine
import com.example.domain.RenameOpResult
import com.example.domain.RenameRule
import com.example.domain.RuleJsonCodec
import com.example.domain.RulePosition
import com.example.domain.ValidationIssue
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RenameEngineAndExecutorTest {

    private fun sampleFile(
        uri: String,
        name: String,
        parent: String = "content://tree/root",
        selected: Boolean = true,
        modifiedMs: Long = 1704067200000L // 2024-01-01 UTC
    ) = FileItem(
        documentUri = uri,
        parentKey = parent,
        relativeFolder = "",
        originalName = name,
        sizeBytes = 1024L,
        lastModifiedMs = modifiedMs,
        mimeType = "image/jpeg",
        isSelected = selected
    )

    @Test
    fun combineMultipleRulesInOrder() {
        val files = listOf(
            sampleFile("u1", "  my  vacation photo.JPG"),
            sampleFile("u2", "  sunset   beach.JPG")
        )
        val rules = listOf(
            RenameRule.TrimSpaces(trimEdges = true, collapseMultiple = true, replaceWith = "_"),
            RenameRule.CaseChange(mode = CaseMode.LOWER, applyToExtension = true),
            RenameRule.Prefix(text = "trip_"),
            RenameRule.Suffix(text = "_raw"),
            RenameRule.AutoNumber(start = 1, step = 1, padding = 3, separator = "_", position = RulePosition.SUFFIX)
        )

        val previews = RenameEngine.computePreviews(files, rules)
        assertEquals("trip_my_vacation_photo_raw_001.jpg", previews[0].proposedName)
        assertEquals("trip_sunset_beach_raw_002.jpg", previews[1].proposedName)
        assertTrue(previews.none { it.hasError })
    }

    @Test
    fun replaceFullNameWithAndWithoutNumbering() {
        val files = listOf(
            sampleFile("u1", "IMG_9912.jpg"),
            sampleFile("u2", "DSC_4410.png")
        )
        val withNumbers = listOf(
            RenameRule.ReplaceName(newName = "Vacation", addNumbering = true, start = 1, step = 1, padding = 2, separator = "_")
        )
        val numPreviews = RenameEngine.computePreviews(files, withNumbers)
        assertEquals("Vacation_01.jpg", numPreviews[0].proposedName)
        assertEquals("Vacation_02.png", numPreviews[1].proposedName)
        assertTrue(numPreviews.none { it.hasError })

        val withoutNumbers = listOf(
            RenameRule.ReplaceName(newName = "Cover", addNumbering = false)
        )
        val singlePreview = RenameEngine.computePreviews(listOf(files[0]), withoutNumbers)
        assertEquals("Cover.jpg", singlePreview[0].proposedName)
        assertTrue(singlePreview.none { it.hasError })
    }

    @Test
    fun ruleOrderChangesOutput() {
        val files = listOf(sampleFile("u1", "photo.jpg"))
        val prefixThenUpper = listOf(
            RenameRule.Prefix(text = "img_"),
            RenameRule.CaseChange(mode = CaseMode.UPPER)
        )
        val upperThenPrefix = listOf(
            RenameRule.CaseChange(mode = CaseMode.UPPER),
            RenameRule.Prefix(text = "img_")
        )
        assertEquals("IMG_PHOTO.jpg", RenameEngine.computePreviews(files, prefixThenUpper)[0].proposedName)
        assertEquals("img_PHOTO.jpg", RenameEngine.computePreviews(files, upperThenPrefix)[0].proposedName)
    }

    @Test
    fun regexFindReplaceAndInvalidPatternBlocked() {
        val files = listOf(sampleFile("u1", "IMG_2025_001.jpg"))
        val validRegex = listOf(
            RenameRule.FindReplace(find = """IMG_(\d+)_""", replace = "PIC-$1-", useRegex = true)
        )
        assertEquals("PIC-2025-001.jpg", RenameEngine.computePreviews(files, validRegex)[0].proposedName)

        val badRegex = listOf(
            RenameRule.FindReplace(find = "[unclosed", replace = "x", useRegex = true)
        )
        val previews = RenameEngine.computePreviews(files, badRegex)
        assertTrue(previews[0].issues.any { it is ValidationIssue.InvalidRegex })
        assertNull(RenameEngine.buildPlan(previews, "Test", null, false))
    }

    @Test
    fun removeCharsDateAndExtensionRulesWork() {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            set(2025, Calendar.MARCH, 15, 10, 0, 0)
        }
        val files = listOf(sampleFile("u1", "clip (copy) 99.AVI", modifiedMs = cal.timeInMillis))
        val rules = listOf(
            RenameRule.RemoveChars(preset = RemovePreset.BRACKETS),
            RenameRule.RemoveChars(preset = RemovePreset.DIGITS),
            RenameRule.TrimSpaces(trimEdges = true, collapseMultiple = true),
            RenameRule.InsertDate(source = DateSource.FILE_MODIFIED, pattern = "yyyy-MM-dd", separator = "_", position = RulePosition.PREFIX),
            RenameRule.ChangeExtension(newExtension = ".mp4")
        )
        val preview = RenameEngine.computePreviews(files, rules)[0]
        assertEquals("2025-03-15_clip.mp4", preview.proposedName)
    }

    @Test
    fun validationBlocksDuplicatesInvalidCharsEmptyAndExistingCollisions() {
        val dupFiles = listOf(sampleFile("u1", "a.txt"), sampleFile("u2", "b.txt"))
        val dupPreviews = RenameEngine.computePreviews(
            dupFiles,
            listOf(RenameRule.AutoNumber(start = 1, step = 0, padding = 1, position = RulePosition.REPLACE_NAME))
        )
        assertTrue(dupPreviews.all { it.issues.contains(ValidationIssue.DuplicateTarget) })
        assertNull(RenameEngine.buildPlan(dupPreviews, "Dup", null, false))

        // Different parent folders should NOT collide
        val diffParentFiles = listOf(
            sampleFile("u1", "a.txt", parent = "folderA"),
            sampleFile("u2", "b.txt", parent = "folderB")
        )
        val diffPreviews = RenameEngine.computePreviews(
            diffParentFiles,
            listOf(RenameRule.AutoNumber(start = 1, step = 0, padding = 1, position = RulePosition.REPLACE_NAME))
        )
        assertTrue(diffPreviews.none { it.hasError })

        // Invalid characters blocked
        val badCharPreviews = RenameEngine.computePreviews(
            listOf(sampleFile("u1", "note.txt")),
            listOf(RenameRule.Prefix(text = "bad:name/"))
        )
        assertTrue(badCharPreviews[0].issues.any { it is ValidationIssue.InvalidCharacters })

        // Empty name blocked
        val emptyPreviews = RenameEngine.computePreviews(
            listOf(sampleFile("u1", "123.txt")),
            listOf(RenameRule.RemoveChars(preset = RemovePreset.DIGITS))
        )
        assertTrue(emptyPreviews[0].issues.contains(ValidationIssue.EmptyName))

        // Collision with unselected existing file blocked
        val collisionFiles = listOf(
            sampleFile("u1", "a.txt", selected = true),
            sampleFile("u2", "b.txt", selected = false)
        )
        val collisionPreviews = RenameEngine.computePreviews(
            collisionFiles,
            listOf(RenameRule.FindReplace(find = "a", replace = "b"))
        )
        assertTrue(collisionPreviews[0].issues.contains(ValidationIssue.ExistingCollision))
    }

    private class InMemoryGateway(
        initial: Map<String, Pair<String, String>>,
        private val failTargets: Set<String> = emptySet()
    ) : FileRenameGateway {
        // uri -> (parentKey, displayName)
        val store = initial.toMutableMap()

        override suspend fun getDisplayName(documentUri: String): String? = store[documentUri]?.second

        override suspend fun listSiblingNames(parentKey: String): Set<String> =
            store.values.filter { it.first == parentKey }.map { it.second }.toSet()

        override suspend fun renameDocument(documentUri: String, newDisplayName: String): RenameOpResult {
            val current = store[documentUri] ?: return RenameOpResult.Failure("Missing")
            if (newDisplayName in failTargets) {
                return RenameOpResult.Failure("Simulated write error")
            }
            val siblings = store.entries.filter { it.key != documentUri && it.value.first == current.first }
            if (siblings.any { it.value.second.equals(newDisplayName, ignoreCase = true) }) {
                return RenameOpResult.Failure("Would overwrite existing file")
            }
            store[documentUri] = current.first to newDisplayName
            return RenameOpResult.Success(documentUri)
        }
    }

    @Test
    fun swapAndUndoRestoreOriginalNamesSafely() = runTest {
        val gateway = InMemoryGateway(
            mapOf(
                "u1" to ("dir" to "a.txt"),
                "u2" to ("dir" to "b.txt")
            )
        )
        val files = listOf(
            sampleFile("u1", "a.txt", parent = "dir"),
            sampleFile("u2", "b.txt", parent = "dir")
        )
        // Swap a -> b, b -> a via regex backreference trick
        val previews = listOf(
            RenameEngine.computePreviews(files, emptyList())[0].copy(
                proposedName = "b.txt",
                isChanged = true,
                requiresTempSwap = true
            ),
            RenameEngine.computePreviews(files, emptyList())[1].copy(
                proposedName = "a.txt",
                isChanged = true,
                requiresTempSwap = true
            )
        )
        val plan = RenameEngine.buildPlan(previews, "SwapDir", null, false)
        assertNotNull(plan)
        assertEquals(2, plan!!.swapCount)

        val executor = BatchExecutor(gateway)
        val summary = executor.execute(plan.moves, isUndo = false) { _, _, _ -> }
        assertEquals(2, summary.succeeded)
        assertEquals(0, summary.failed)
        assertEquals("b.txt", gateway.store["u1"]?.second)
        assertEquals("a.txt", gateway.store["u2"]?.second)

        // Now reverse with Undo
        val reverseMoves = RenameEngine.buildReversePlan(
            summary.items.map {
                PlannedMove(
                    documentUri = it.finalUri,
                    parentKey = it.parentKey,
                    oldName = it.newName,
                    newName = it.oldName,
                    tempName = null,
                    requiresTempSwap = false
                )
            }
        )
        val undoSummary = executor.execute(reverseMoves, isUndo = true) { _, _, _ -> }
        assertEquals(2, undoSummary.succeeded)
        assertEquals("a.txt", gateway.store["u1"]?.second)
        assertEquals("b.txt", gateway.store["u2"]?.second)
        assertTrue(undoSummary.items.all { it.outcome == EntryOutcome.RESTORED })
    }

    @Test
    fun partialFailureContinuesSafelyWithRemainingFiles() = runTest {
        val gateway = InMemoryGateway(
            initial = mapOf(
                "u1" to ("dir" to "one.txt"),
                "u2" to ("dir" to "two.txt"),
                "u3" to ("dir" to "three.txt")
            ),
            failTargets = setOf("new_two.txt")
        )
        val moves = listOf(
            PlannedMove("u1", "dir", "one.txt", "new_one.txt", null, false),
            PlannedMove("u2", "dir", "two.txt", "new_two.txt", null, false),
            PlannedMove("u3", "dir", "three.txt", "new_three.txt", null, false)
        )
        val executor = BatchExecutor(gateway)
        val summary = executor.execute(moves, isUndo = false) { _, _, _ -> }

        assertEquals(2, summary.succeeded)
        assertEquals(1, summary.failed)
        assertEquals("new_one.txt", gateway.store["u1"]?.second)
        assertEquals("two.txt", gateway.store["u2"]?.second)
        assertEquals("new_three.txt", gateway.store["u3"]?.second)
    }
}
