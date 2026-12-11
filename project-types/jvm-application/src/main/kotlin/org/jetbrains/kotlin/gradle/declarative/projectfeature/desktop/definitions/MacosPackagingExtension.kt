package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested
import org.gradle.features.binding.BuildModel
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

@Suppress("UnstableApiUsage")
public interface MacosPackagingExtension : PlatformPackagingExtension<MacosPlatformDistribution, BuildModel.None> {

    public val minimumMacosVersion: Property<String>

    public val category: Property<MacosApplicationCategory>

    @get:Nested
    public val signing: MacosSigningExtension
}

public enum class MacosPlatformDistribution(override val format: TargetFormat) : DesktopPlatformDistribution {
    dmg(TargetFormat.Dmg), pkg(TargetFormat.Pkg)
}

// The categories model the official App Store categories: https://developer.apple.com/documentation/bundleresources/information-property-list/lsapplicationcategorytype
public enum class MacosApplicationCategory {
    business,
    developer_tools,
    education,
    entertainment,
    finance,
    games,
    action_games,
    adventure_games,
    arcade_games,
    board_games,
    card_games,
    casino_games,
    dice_games,
    educational_games,
    family_games,
    kids_games,
    music_games,
    puzzle_games,
    racing_games,
    role_playing_games,
    simulation_games,
    sports_games,
    strategy_games,
    trivia_games,
    word_games,
    graphics_design,
    healtcare_fitness,
    lifestyle,
    medical,
    music,
    news,
    photography,
    productivity,
    reference,
    social_networking,
    sports,
    travel,
    utilities,
    video,
    weather;

    public val rawName: String get() = "public.app_category.$name"
}