package com.theoforger.lumi.core.settings

import androidx.compose.runtime.Immutable
import com.theoforger.lumi.core.haptics.HapticsLevel
import kotlinx.serialization.Serializable

/**
 * The single typed settings object (PLAN §6). Grows section by section as milestones land.
 *
 * Changing the shape of this class in a way that old files can't be decoded into (renames, type
 * changes, moved fields) requires bumping [SettingsSchema.CURRENT_VERSION] and adding a migration.
 * Adding a field with a default does not.
 */
@Immutable
@Serializable
data class Settings(
    val version: Int = SettingsSchema.CURRENT_VERSION,
    /** `null` means automatic: chosen from the device's actuator capability. */
    val haptics: HapticsLevel? = null,
    /**
     * Lumi's first-run baseline (epoch millis). Apps installed before this are never shown as
     * "new". `0` until recorded on the first launch.
     */
    val firstRunAt: Long = 0L
)
