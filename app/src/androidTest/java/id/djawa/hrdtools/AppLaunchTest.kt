package id.djawa.hrdtools

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertExists
import org.junit.Rule
import org.junit.Test

class AppLaunchTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun appLaunches(){rule.onNodeWithText("Sinergi HRD",substring=true).assertExists()}
}
