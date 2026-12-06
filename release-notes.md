# NeuroTube v1.6.8

**Release date:** 2026-12-06

Removes the remaining Music Explore API/state and unused Explore/Categories preferences and string resources.

## Changes

- **Removed Music Explore API & state:** Deleted `ExplorePage`, `YouTube.explore()`, `InnertubeMusicService.fetchExplore()`, and `MusicUiState.explorePage`.
- **Cleaned up unused preferences & strings:** Removed `CATEGORIES_IS_LIST_VIEW` from `PlayerPreferences` and unused `nav_explore` / `settings_categories_nav_tab_title` / `content_settings_explore_region_picker_*` strings across locales.
