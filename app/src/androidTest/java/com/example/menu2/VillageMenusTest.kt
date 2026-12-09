package com.example.menu2

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VillageMenusTest {
    @get:Rule val activity = ActivityScenarioRule(MainActivity::class.java)

    @Test fun popupChangesPeriod() {
        onView(withId(R.id.time_button)).perform(click())
        onView(withText(R.string.night)).perform(click())
        onView(withId(R.id.phase)).check(matches(withText(R.string.night)))
        activity.scenario.recreate()
        onView(withId(R.id.phase)).check(matches(withText(R.string.night)))
    }

    @Test fun contextActionTogglesChosenHouse() {
        onView(withId(R.id.house_button)).perform(click())
        onView(withText("Casa del zorro")).perform(click())
        onView(withText(R.string.light_on)).perform(click())
        onView(withId(R.id.house_button)).perform(click())
        onView(withText("Casa del zorro")).perform(click())
        onView(withText(R.string.light_off)).perform(click())
    }
}
