package com.example.menu2

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VillageOptionsRegressionTest {
    @get:Rule val rule = ActivityScenarioRule(MainActivity::class.java)

    @Test fun optionsRetainsPauseAfterActivityRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        rule.scenario.onActivity { it.findViewById<VillageView>(R.id.village).paused = false }
        openActionBarOverflowOrOptionsMenu(context)
        onView(withText(R.string.pause_motion)).perform(click())
        rule.scenario.onActivity {
            assertTrue(it.findViewById<VillageView>(R.id.village).paused)
        }
        rule.scenario.recreate()
        openActionBarOverflowOrOptionsMenu(context)
        onView(withText(R.string.resume_motion)).check(matches(isDisplayed()))
    }
}