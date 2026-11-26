package com.theoforger.lumi.core

import kotlinx.serialization.json.Json

/**
 * Shared JSON configuration for everything Lumi persists. Unknown keys are ignored so older
 * builds can read files written by newer ones, and defaults are always written so files are
 * self-describing.
 */
internal val LumiJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}
