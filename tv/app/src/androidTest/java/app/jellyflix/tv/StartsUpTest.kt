package app.jellyflix.tv

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The app starts on a device: the activity opens, the first screen draws and nothing crashes on the way. It is the test that a build which
 * compiles and passes its unit tests can still fail (a missing resource, a start-up crash, a screen that does not compose), and it needs no
 * server: a TV with no account saved opens on the sign-in screen.
 */
@RunWith(AndroidJUnit4::class)
class StartsUpTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun startFromNothing() {
        // No account, no server address, no choices: what a TV that has just been given the app looks like.
        context.deleteSharedPreferences("session")
    }

    @Test
    fun aTvWithNoAccountOpensOnTheSignInScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(timeoutMillis = 15_000) {
                compose.onAllNodesWithTextCompat(context.getString(R.string.signin_tagline)).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(context.getString(R.string.signin_tagline)).assertExists()
        }
    }

    @Test
    fun theAppSurvivesBeingOpenedAndClosedAgain() {
        repeat(2) {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                compose.waitUntil(timeoutMillis = 15_000) {
                    compose.onAllNodesWithTextCompat(context.getString(R.string.signin_tagline)).fetchSemanticsNodes().isNotEmpty()
                }
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
                scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            }
        }
    }
}

private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTextCompat(text: String) =
    onAllNodes(androidx.compose.ui.test.hasText(text))
