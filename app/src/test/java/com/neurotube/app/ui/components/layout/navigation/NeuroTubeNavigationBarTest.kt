package com.neurotube.app.ui.components.layout.navigation

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.neurotube.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp")
class NeuroTubeNavigationBarTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val selections = mutableListOf<NeuroTubeTab>()

    private fun label(tab: NeuroTubeTab) = context.getString(tab.labelRes)

    private fun setBar(
        tabs: List<NeuroTubeTab>,
        selected: NeuroTubeTab,
    ) {
        rule.setContent {
            MaterialTheme {
                NeuroTubeNavigationBar(tabs = tabs, selectedTab = selected, onTabSelected = { selections += it })
            }
        }
    }

    @Test
    fun `the selected tab is announced as selected and the others are not`() {
        setBar(NeuroTubeTab.entries.take(5), selected = NeuroTubeTab.Music)

        rule.onNodeWithText(label(NeuroTubeTab.Music)).assertIsSelected()
        rule.onNodeWithText(label(NeuroTubeTab.Home)).assertIsNotSelected()
    }

    @Test
    fun `each tab is announced once`() {
        setBar(NeuroTubeTab.entries.take(5), selected = NeuroTubeTab.Home)

        rule
            .onNodeWithText(label(NeuroTubeTab.Home))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun `five tabs fit the bar without an overflow`() {
        setBar(NeuroTubeTab.entries.take(5), selected = NeuroTubeTab.Home)

        rule.onAllNodesWithText(context.getString(R.string.nav_more)).assertCountEquals(0)
    }

    @Test
    fun `tabs past the fourth move behind More and still navigate`() {
        setBar(NeuroTubeTab.entries, selected = NeuroTubeTab.Home)

        rule.onAllNodesWithText(label(NeuroTubeTab.Library)).assertCountEquals(0)
        rule.onNodeWithText(context.getString(R.string.nav_more)).performClick()
        rule.onNodeWithText(label(NeuroTubeTab.Explore)).performClick()

        assertThat(selections).containsExactly(NeuroTubeTab.Explore)
    }

    @Test
    fun `More reads as selected while an overflow tab is current`() {
        setBar(NeuroTubeTab.entries, selected = NeuroTubeTab.Search)

        rule.onNodeWithText(context.getString(R.string.nav_more)).assertIsSelected()
    }
}
