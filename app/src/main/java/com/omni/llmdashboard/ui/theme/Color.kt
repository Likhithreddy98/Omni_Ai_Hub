package com.omni.llmdashboard.ui.theme

import androidx.compose.ui.graphics.Color

// ── Warm Paper Palette (NexusAI v3) ────────────────────────────────────────
val Paper        = Color(0xFFF7F5F0)   // main background
val Paper2       = Color(0xFFF0EDE6)   // elevated surfaces
val Canvas       = Color(0xFFE2DFD8)   // outer canvas / dividers
val SurfaceWhite = Color(0xFFFFFFFF)   // card surfaces

// ── Ink Scale ───────────────────────────────────────────────────────────────
val Ink  = Color(0xFF0F0E0C)   // primary text / active nav / send button
val Ink2 = Color(0xFF2C2B28)   // strong secondary
val Ink3 = Color(0xFF5C5A55)   // mid-tone icons, secondary labels
val Ink4 = Color(0xFF9B9890)   // placeholder, timestamps, muted text
val Ink5 = Color(0xFFC8C5BE)   // disabled, pip off, scrollbar

// ── Rule / Border ───────────────────────────────────────────────────────────
val Rule  = Color(0xFFE8E5DF)  // default border / divider
val Rule2 = Color(0xFFF0EDE8)  // very subtle inner divider

// ── Provider Brand Colors ───────────────────────────────────────────────────
val GptHigh   = Color(0xFF10A37F)
val GptLight  = Color(0xFFE6F7F3)
val GptMid    = Color(0x1F10A37F)  // 12% opacity

val ClaudeHigh  = Color(0xFFD97859)
val ClaudeLight = Color(0xFFFBF0EB)
val ClaudeMid   = Color(0x1FD97859)

val GeminiHigh  = Color(0xFF4A8CF7)
val GeminiLight = Color(0xFFEEF3FE)
val GeminiMid   = Color(0x1F4A8CF7)

// ── Status ──────────────────────────────────────────────────────────────────
val StatusGreen     = Color(0xFF22C55E)
val StatusGreenGlow = Color(0x3322C55E)
val StatusAmber     = Color(0xFFF59E0B)
val StatusRed       = Color(0xFFEF4444)
val StatusRedLight  = Color(0xFFFEF2F2)

// ── Legacy aliases (keep existing code compiling) ────────────────────────────
val BackgroundDeep     = Paper
val BackgroundSurface  = Paper2
val BackgroundCard     = SurfaceWhite
val BackgroundElevated = Paper2
val AccentPrimary      = Ink
val AccentSecondary    = Ink3
val TextPrimary        = Ink
val TextSecondary      = Ink3
val TextMuted          = Ink4
val BorderSubtle       = Rule
val StatusSuccess      = StatusGreen
val StatusError        = StatusRed
val StatusWarning      = StatusAmber
