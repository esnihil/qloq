package io.github.esnihil.qloq.qloq.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingGateTest {
    @Test
    fun `fresh unconfigured install without explicit intent shows onboarding`() {
        assertTrue(
            shouldShowOnboarding(
                isNotConfigured = true,
                hasCompletedOnboarding = false,
                hasExplicitLaunchIntent = false,
            )
        )
    }

    @Test
    fun `already configured upgrader never sees onboarding`() {
        assertFalse(
            shouldShowOnboarding(
                isNotConfigured = false,
                hasCompletedOnboarding = false,
                hasExplicitLaunchIntent = false,
            )
        )
    }

    @Test
    fun `skipped or completed fresh install stays skipped`() {
        assertFalse(
            shouldShowOnboarding(
                isNotConfigured = true,
                hasCompletedOnboarding = true,
                hasExplicitLaunchIntent = false,
            )
        )
    }

    @Test
    fun `explicit launch intent is never hijacked by onboarding`() {
        assertFalse(
            shouldShowOnboarding(
                isNotConfigured = true,
                hasCompletedOnboarding = false,
                hasExplicitLaunchIntent = true,
            )
        )
    }

    @Test
    fun `configured user with completed flag and explicit intent returns false`() {
        assertFalse(
            shouldShowOnboarding(
                isNotConfigured = false,
                hasCompletedOnboarding = true,
                hasExplicitLaunchIntent = true,
            )
        )
    }
}
