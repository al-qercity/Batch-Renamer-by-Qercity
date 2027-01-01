package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CaseMode
import com.example.domain.DateSource
import com.example.domain.RemovePreset
import com.example.domain.RenameRule
import com.example.domain.RuleJsonCodec
import com.example.domain.RulePosition
import com.example.ui.components.StyledRuleInput
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BatchRenamerTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BatchRenamerRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun verifyPackageMetadataAndNoInternetPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Batch Renamer by Qercity", appName)
        assertEquals("1", BuildConfig.VERSION_NAME)
        assertEquals(1, BuildConfig.VERSION_CODE)
        assertEquals("com.alqercity.batchrenamer", BuildConfig.APPLICATION_ID)

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "INTERNET permission must NOT be requested",
            permissions.contains(android.Manifest.permission.INTERNET)
        )
        assertFalse(
            "MANAGE_EXTERNAL_STORAGE permission must NOT be requested",
            permissions.contains("android.permission.MANAGE_EXTERNAL_STORAGE")
        )
    }

    @Test
    fun settingsThemeToggleSwitchesAndShowsDonateAndVersion() {
        var darkState by mutableStateOf(false)
        var toastMsg: String? = null

        composeRule.setContent {
            BatchRenamerTheme(darkTheme = darkState) {
                SettingsScreen(
                    isDarkMode = darkState,
                    onToggleDarkMode = { darkState = it },
                    onShowMessage = { toastMsg = it },
                    bottomBarSpacer = 88.dp
                )
            }
        }
        composeRule.waitForIdle()

        // Donate button and version "1" must be visible
        composeRule.onNodeWithTag("donate_button").assertIsDisplayed()
        composeRule.onNodeWithText("Donate").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_version_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1").performScrollTo().assertIsDisplayed()

        // Light mode default -> toggle to Dark mode
        assertFalse(darkState)
        composeRule.onNodeWithTag("dark_mode_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(darkState)

        // Toggle back to Light mode
        composeRule.onNodeWithTag("dark_mode_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(darkState)

        // Donate tap safely handles missing browser in test environment
        composeRule.onNodeWithTag("donate_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(toastMsg == null || toastMsg.orEmpty().isNotBlank())
    }

    @Test
    fun ruleJsonCodecRoundTripPreservesAllRuleTypes() {
        val original = listOf(
            RenameRule.ReplaceName(newName = "Trip", addNumbering = true, start = 5, step = 2, padding = 3, separator = "-"),
            RenameRule.Prefix(text = "pre_"),
            RenameRule.Suffix(text = "_suf"),
            RenameRule.FindReplace(find = "old", replace = "new", useRegex = true, caseSensitive = true, replaceAll = false),
            RenameRule.AutoNumber(start = 10, step = 5, padding = 3, separator = "-", position = RulePosition.PREFIX),
            RenameRule.CaseChange(mode = CaseMode.TITLE, applyToExtension = true),
            RenameRule.RemoveChars(characters = "_-", preset = RemovePreset.CUSTOM),
            RenameRule.TrimSpaces(trimEdges = true, collapseMultiple = true, replaceWith = "_"),
            RenameRule.InsertDate(source = DateSource.TODAY, pattern = "yyyyMMdd", separator = "-", position = RulePosition.SUFFIX),
            RenameRule.ChangeExtension(newExtension = "webp", lowerCaseOnly = false)
        )
        val json = RuleJsonCodec.encode(original)
        val decoded = RuleJsonCodec.decode(json)
        assertEquals(original.size, decoded.size)
        val rep = decoded[0] as RenameRule.ReplaceName
        assertEquals("Trip", rep.newName)
        assertEquals(5, rep.start)
        assertEquals("pre_", (decoded[1] as RenameRule.Prefix).text)
        assertEquals("new", (decoded[3] as RenameRule.FindReplace).replace)
        assertEquals(10, (decoded[4] as RenameRule.AutoNumber).start)
        assertEquals(CaseMode.TITLE, (decoded[5] as RenameRule.CaseChange).mode)
        assertEquals("webp", (decoded[9] as RenameRule.ChangeExtension).newExtension)
    }

    @Test
    fun prefixInputIgnoresStaleEchoAndKeepsCursorAtEnd() {
        var parentValue by mutableStateOf("")
        val emitted = mutableListOf<String>()

        composeRule.setContent {
            BatchRenamerTheme(darkTheme = false) {
                StyledRuleInput(
                    value = parentValue,
                    onValueChange = { emitted.add(it) },
                    label = "Text to add at the start",
                    testTag = "input_prefix"
                )
            }
        }
        composeRule.waitForIdle()

        // Simulate rapid typing before parent async StateFlow emits the updates
        composeRule.onNodeWithTag("input_prefix").performTextInput("T")
        composeRule.onNodeWithTag("input_prefix").performTextInput("r")
        composeRule.onNodeWithTag("input_prefix").performTextInput("i")
        composeRule.onNodeWithTag("input_prefix").performTextInput("p")
        composeRule.waitForIdle()

        // Now deliver a stale intermediate echo ("Tr") — must NOT revert text or jump cursor
        parentValue = "Tr"
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_prefix").performTextInput("_")
        composeRule.waitForIdle()

        assertEquals(listOf("T", "Tr", "Tri", "Trip", "Trip_"), emitted)
        composeRule.onNodeWithTag("input_prefix").assertTextEquals("Text to add at the start", "Trip_")
    }
}
