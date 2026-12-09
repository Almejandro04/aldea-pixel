package com.example.menu2

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VillageControlsTest {
    @get:Rule val rule = ActivityScenarioRule(MainActivity::class.java)

    @Test fun periodAndExplicitHouseLightSurviveActivityRecreation() {
        onView(withId(R.id.time_button)).perform(click())
        onView(withText(R.string.night)).perform(click())
        onView(withId(R.id.phase)).check(matches(withText(R.string.night)))

        openFoxHouse()
        onView(withText(R.string.light_off)).perform(click())
        rule.scenario.onActivity {
            val scene = it.findViewById<VillageView>(R.id.village)
            assertEquals(Period.NIGHT, scene.period)
            assertFalse(scene.isLit(0))
            assertTrue(scene.isLit(1))
        }

        rule.scenario.recreate()
        onView(withId(R.id.phase)).check(matches(withText(R.string.night)))
        rule.scenario.onActivity {
            val scene = it.findViewById<VillageView>(R.id.village)
            assertEquals(Period.NIGHT, scene.period)
            assertFalse(scene.isLit(0))
            assertTrue(scene.isLit(1))
        }
        openFoxHouse()
        onView(withText(R.string.light_on)).check(matches(isDisplayed()))
    }

    @Test fun skyPreviewHasAnAccessibleActionAndRespectsPause() {
        rule.scenario.onActivity {
            val scene = it.findViewById<VillageView>(R.id.village)
            val node = scene.createAccessibilityNodeInfo()
            assertTrue(node.isFocusable)
            assertEquals(it.getString(R.string.sky_scene_label), node.contentDescription.toString())
            val action = node.actionList.firstOrNull { candidate ->
                candidate.label?.toString() == it.getString(R.string.sky_preview_action)
            }
            assertNotNull(action)
            scene.paused = false
            assertTrue(scene.performAccessibilityAction(action!!.id, null))
            scene.paused = true
            assertFalse(scene.performAccessibilityAction(action.id, null))
        }
    }

    private fun openFoxHouse() {
        onView(withId(R.id.house_button)).perform(click())
        onView(withText("Casa del zorro")).perform(click())
    }
}
