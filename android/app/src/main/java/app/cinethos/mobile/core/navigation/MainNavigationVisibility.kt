package app.cinethos.mobile.core.navigation

/**
 * Returns whether the primary destination and its bottom navigation are visible.
 * Secondary destinations take precedence over the primary navigation surface.
 */
fun isPrimaryNavigationDestination(
    hasSelectedMedia: Boolean,
    hasSelectedSearchDestination: Boolean,
    hasSelectedExploreShelf: Boolean,
    hasSelectedHomeCollection: Boolean,
    hasSelectedAuxiliaryPage: Boolean,
    isSearchOpen: Boolean
): Boolean =
    !hasSelectedMedia &&
        !hasSelectedSearchDestination &&
        !hasSelectedExploreShelf &&
        !hasSelectedHomeCollection &&
        !hasSelectedAuxiliaryPage &&
        !isSearchOpen
