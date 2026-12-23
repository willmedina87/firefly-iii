package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// --- Obsidiana & Champanhe (Private Banking Signature Palette) ---
val ChampagneGold = Color(0xFFD4AF6A)
val ChampagneLight = Color(0xFFEED297)
val ChampagneDeep = Color(0xFFA68240)
val ChampagneBronze = Color(0xFF8C6828)

val ObsidianBg = Color(0xFF0A0C10)
val ObsidianSurface = Color(0xFF131720)
val ObsidianSurfaceElevated = Color(0xFF191F2B)
val ObsidianSurfaceVariant = Color(0xFF1C2230)
val ObsidianHeroTop = Color(0xFF1B212E)
val ObsidianHeroMid = Color(0xFF131720)
val ObsidianHeroBottom = Color(0xFF0D1016)
val ObsidianHairline = Color(0xFF272E3D)
val ObsidianHairlineSubtle = Color(0xFF1E2430)

val DarkTextPrimary = Color(0xFFF3F5F8)
val DarkTextSecondary = Color(0xFF9AA4B4)

// --- Complementary Porcelain & Champagne (Light Theme) ---
val PorcelainBg = Color(0xFFF5F6F9)
val PorcelainSurface = Color(0xFFFFFFFF)
val PorcelainSurfaceVariant = Color(0xFFECEFF5)
val PorcelainOutline = Color(0xFFD4DAE6)
val PorcelainHairline = Color(0xFFE2E6F0)
val SlateInk = Color(0xFF11151E)
val SlateSecondary = Color(0xFF4B5568)
val SlateSubtle = Color(0xFF6B7588)

// --- Backward-compatible Brand Aliases mapped to Private Banking tokens ---
val EmeraldPrimary = ChampagneBronze
val EmeraldDark = Color(0xFF12161F)
val EmeraldBright = ChampagneGold
val EmeraldContainer = Color(0xFFF6ECDA)
val OnEmeraldContainer = Color(0xFF3E2C0B)

val FireflyAmber = ChampagneGold
val FireflyAmberLight = ChampagneLight
val FireflyAmberContainer = Color(0xFFF8EEDB)
val OnFireflyAmberContainer = Color(0xFF5D4315)

val SurfaceBackground = PorcelainBg
val SurfaceCard = PorcelainSurface
val SurfaceVariantSoft = PorcelainSurfaceVariant
val OutlineSubtle = PorcelainHairline

// Dark theme tokens
val DarkEmeraldPrimary = ChampagneGold
val DarkOnEmerald = Color(0xFF14110B)
val DarkEmeraldContainer = Color(0xFF2B2416)
val DarkOnEmeraldContainer = ChampagneLight
val DarkBackground = ObsidianBg
val DarkSurface = ObsidianSurface
val DarkSurfaceVariant = ObsidianSurfaceVariant
val DarkOutline = ObsidianHairline
val DarkOutlineVariant = ObsidianHairlineSubtle
val DarkAmberContainer = Color(0xFF2A2213)
val DarkOnAmberContainer = ChampagneLight
val DarkErrorContainer = Color(0xFF33151A)
val DarkOnErrorContainer = Color(0xFFFCA5A5)

// Semantic financial colors (refined, muted, high contrast)
val IncomeGreen = Color(0xFF16805B)
val IncomeGreenSoft = Color(0xFFE9F7F1)
val ExpenseCoral = Color(0xFFC94444)
val ExpenseCoralSoft = Color(0xFFFDF0F0)
val TransferBlue = Color(0xFF3266B5)
val TransferBlueSoft = Color(0xFFEEF4FC)

val DarkIncomeGreen = Color(0xFF52C992)
val DarkIncomeGreenSoft = Color(0xFF10241C)
val DarkExpenseCoral = Color(0xFFE86C6C)
val DarkExpenseCoralSoft = Color(0xFF2B1518)
val DarkTransferBlue = Color(0xFF70A5F0)
val DarkTransferBlueSoft = Color(0xFF142136)

val PresetColorPalette: List<Long> = listOf(
    0xFFD4AF6A, // Champanhe
    0xFF52C992, // Esmeralda Sóbrio
    0xFF5B8DEF, // Safira
    0xFF8B7AE8, // Ametista
    0xFFE86C6C, // Coral Refinado
    0xFFE59A54, // Cobre
    0xFF4FB3B3, // Petróleo
    0xFFC778A8, // Borgonha Suave
    0xFF8C9BAE, // Platina
    0xFFA68240  // Ouro Escovado
)
