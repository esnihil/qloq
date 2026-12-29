package io.github.esnihil.qloq.qloq.onboarding

/**
 * Pure gating decision for first-run Qloq Setup onboarding.
 *
 * Guarantees:
 * - Already-configured upgraders (`isNotConfigured == false`) are never blocked.
 * - Users who skipped or completed onboarding (`hasCompletedOnboarding == true`) stay skipped.
 * - Explicit launch intents (Share, Process Text, Translate, Media Creation, Shortcuts) are never hijacked.
 */
fun shouldShowOnboarding(
    isNotConfigured: Boolean,
    hasCompletedOnboarding: Boolean,
    hasExplicitLaunchIntent: Boolean,
): Boolean = isNotConfigured && !hasCompletedOnboarding && !hasExplicitLaunchIntent
