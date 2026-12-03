package com.appplayer.music.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Dawn FM Five-Tone Palette ───────────────────────────────────────────────
// Color comes strictly from the five Dawn FM tones and abyssal tonal neutrals.

val DeepAbyss  = Color(0xFF0F4C6C) // Deep oceanic teal-blue — atmospheric glow & tonal containers
val SteelBlue  = Color(0xFF518EAC) // Mid-tone steel — subtle tints, borders, dial ticks
val MutedCyan  = Color(0xFF619CA9) // Muted cyan — tertiary hints, secondary badges
val PaleMist   = Color(0xFFA4C4D4) // Pale mist — secondary text, unselected/soft pills, glass rim
val SilverGray = Color(0xFFC8C8C8) // Silver-mist — primary action fills, active states, liked hearts

// ─── Abyssal Tonal Surfaces (derived from Deep Abyss) ────────────────────────
val AbyssNight            = Color(0xFF06131B) // Deepest canvas background
val AbyssSurface          = Color(0xFF0A1D28) // Base surface
val AbyssSurfaceContainer = Color(0xFF0F2736) // Solid tonal card / list item surface
val AbyssSurfaceHigh      = Color(0xFF163547) // Elevated tonal surface / dialogs / menus
val AbyssSurfaceHighest   = Color(0xFF1E445A) // Pressed / high tonal container

// ─── Ink & Text Hierarchy ────────────────────────────────────────────────────
val MistInkPrimary   = Color(0xFFEAF2F6) // High-emphasis text
val MistInkSecondary = PaleMist          // Secondary labels & artist names
val MistInkMuted     = MutedCyan         // Timestamps, hints, tertiary metadata
val AbyssOnSilver    = Color(0xFF061620) // Dark ink on SilverGray / PaleMist filled buttons

// ─── Liquid Glass Tokens ─────────────────────────────────────────────────────
val GlassFillTop       = Color(0xB80F4C6C) // Deep Abyss @ ~72% for convex top
val GlassFillMid       = Color(0xCC0A2230) // Tonal transition
val GlassFillBottom    = Color(0xDE06131B) // Abyss Night @ ~87% for crisp legibility
val GlassRimBright     = Color(0x7AA4C4D4) // Top-left specular catchlight (Pale Mist)
val GlassRimSoft       = Color(0x3D518EAC) // Mid rim (Steel Blue)
val GlassRimDeep       = Color(0x590F4C6C) // Bottom-right refraction (Deep Abyss)
val GlassTopHighlight  = Color(0x1FF0F7FA) // Inner convex refraction sheen

// ─── Restrained Status Tones (palette-harmonized) ────────────────────────────
val StatusMutedCoral   = Color(0xFFC98A8A) // Muted rose-mist for error text / destructive menu items
val StatusErrorSurface = Color(0xFF2B1C22)
val StatusPositive     = MutedCyan
