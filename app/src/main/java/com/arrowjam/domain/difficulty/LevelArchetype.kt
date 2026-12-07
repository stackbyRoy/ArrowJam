package com.arrowjam.domain.difficulty

/**
 * High-level archetype defining the core design emphasis of a generated level.
 */
enum class LevelArchetype(val displayName: String, val description: String) {
    ROUTING(
        displayName = "Routing",
        description = "Challenging escape corridors weaving around obstacles with curved arrows"
    ),
    ORDERING(
        displayName = "Ordering",
        description = "Strict sequential dependency chains where arrows unlock in precise sequence"
    ),
    BLOCKING(
        displayName = "Blocking",
        description = "Dense interlocking arrow clusters requiring systematic peeling from outer edges"
    ),
    DEPENDENCY(
        displayName = "Dependency",
        description = "Deep cascading domino chains where releasing key arrows triggers multi-clears"
    ),
    NAVIGATION(
        displayName = "Navigation",
        description = "Expansive scrollable boards with distinct puzzle sectors to explore"
    ),
    SPATIAL(
        displayName = "Spatial",
        description = "Dispersed clusters separated by natural obstacle barriers"
    ),
    MULTI_STAGE(
        displayName = "Multi-Stage",
        description = "Complex hybrid combining large board navigation, obstacles, and curved routing"
    )
}
