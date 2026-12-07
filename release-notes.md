# NeuroTube v1.6.9

**Release date:** 2026-12-07

Removes the NeuroTube Recap card from Library and The Explorer persona card from Settings.

## Changes

- **Removed NeuroTube Recap from Library:** Deleted the `RecapEntryCard` recap card and `RecapPeriod`/recap-readiness wiring from `LibraryScreen`, plus `onOpenRecap` navigation argument.
- **Removed The Explorer persona from Settings:** Deleted the `persona` entry from `HomeIndex`, `PersonaEntryCard` from the settings home list, `persona` state from `SettingsHomeState`/`SettingsHomeViewModel`, and the `refreshPersona`/`NeuroEngine.getPersona` call.
- **Bumped version to v1.6.9.**

---

# NeuroTube v1.6.8

**Release date:** 2026-12-06

Removes the remaining Music Explore API/state and unused Explore/Categories preferences and string resources.

## Changes

- **Removed Music Explore API & state:** Deleted `ExplorePage`, `YouTube.explore()`, `InnertubeMusicService.fetchExplore()`, and `MusicUiState.explorePage`.
- **Cleaned up unused preferences & strings:** Removed `CATEGORIES_IS_LIST_VIEW` from `PlayerPreferences` and unused `nav_explore` / `settings_categories_nav_tab_title` / `content_settings_explore_region_picker_*` strings across locales.
