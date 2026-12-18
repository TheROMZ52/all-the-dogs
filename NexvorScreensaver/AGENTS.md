# Nexvor Screensaver — Android TV implementation rules

These are project-specific agent instructions for future development. Read them before changing the settings UI, ambient renderer, weather stack or Android manifest.

## Project posture

- Keep the existing native Kotlin Android Views, DreamService and custom Canvas renderer unless a measured requirement justifies a migration.
- Do not introduce Compose, DI frameworks or network libraries for cosmetic reasons.
- Preserve the Android TV target, landscape behavior, current package ID and existing preference keys unless a migration includes compatibility handling.
- Treat the TV as a ten-foot interface, not a phone UI stretched to landscape.

## Remote-first interaction

- Every action must be reachable with D-pad Up, Down, Left, Right and OK; Back must dismiss dialogs and exit previews predictably.
- Every actionable row must be focusable, have a clear focused state and a sufficiently large target (at least 48dp high).
- Never rely on hover, pointer gestures or tiny icon-only controls.
- Group controls into predictable columns and keep directional navigation aligned with visual layout.
- Keep the primary action near the beginning of the focus order.
- Test long scrolls and modal dialogs with the physical remote.

## Visual and localization rules

- Use the existing Nexvor midnight/aurora palette; avoid generic stock dashboard styling.
- Keep Persian labels RTL and use readable system sans-serif fallbacks. Keep Latin branding and technical identifiers LTR.
- Use clear contrast and type sizes legible from across a room.
- Every data region must have loading, populated, stale/offline and error states.
- Motion must be subtle and user-disableable; avoid constant high-intensity animation.
- Confirm layout at the TV's effective density and in both 16:9 preview and actual DreamService rendering.

## Weather rules

- Runama Weather remains the primary provider.
- Respect its ten-minute cache guidance and avoid retry loops or button-triggered request storms.
- Use Open-Meteo only as a fallback; clearly identify the provider on screen.
- Keep same-city cached data visible if both providers fail, mark it stale, and show a useful error in settings.
- Never display invented values. Missing humidity, apparent temperature or wind speed must remain omitted.
- Network calls must remain off the UI thread, have timeouts and release HttpURLConnection resources.

## Verification

- Run gradle assembleDebug after changes.
- Inspect GitHub Actions logs if the build fails; do not report a successful build until the workflow says success.
- Verify install, app launch, preview, DreamService activation, D-pad focus, image permissions and weather on the physical TV.
- Check memory use and stability during a long screensaver session.

## Skill references used

- Mobile UI design: https://github.com/RubenGlez/mobile-design
- Android/Kotlin development and testing: https://github.com/rcosteira79/android-skills
- Android TV remote interaction: https://github.com/ventic/ventic/tree/main/.claude/skills/tv-remote-ui
- Android platform guidance: https://github.com/android/skills

Use these as reference material, not as dependencies. Follow upstream licenses and re-check their current contents when relying on a specific rule.
