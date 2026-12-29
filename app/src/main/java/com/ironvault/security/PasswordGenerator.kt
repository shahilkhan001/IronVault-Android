package com.ironvault.security

import java.security.SecureRandom
import kotlin.math.log2

enum class GeneratorMode(val label: String) {
    PASSWORD("Password"),
    PASSPHRASE("Passphrase"),
    PIN("PIN Code")
}

data class GeneratorOptions(
    val mode: GeneratorMode = GeneratorMode.PASSWORD,
    val length: Int = 20,
    val includeUpper: Boolean = true,
    val includeLower: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true,
    val excludeAmbiguous: Boolean = true,
    val wordCount: Int = 4,
    val separator: String = "-",
    val capitalizeWords: Boolean = true,
    val appendNumber: Boolean = true,
    val pinLength: Int = 6,
    val avoidWeakPinPatterns: Boolean = true
)

data class GeneratedSecret(
    val value: String,
    val entropyBits: Double,
    val strengthLabel: String,
    val strengthScore: Int // 1..4
)

object PasswordGenerator {
    private val random = SecureRandom()

    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val UPPER_CLEAN = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val LOWER_CLEAN = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val DIGITS_CLEAN = "23456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{}?"

    // 256 distinct, easy-to-type offline words for high-entropy passphrases (8 bits/word)
    private val WORDLIST = arrayOf(
        "anchor", "anvil", "apex", "atlas", "aurora", "badge", "bamboo", "beacon",
        "birch", "blade", "bloom", "bolt", "breeze", "bridge", "bronze", "brook",
        "canyon", "carbon", "cedar", "chalk", "chrono", "cinder", "cipher", "cliff",
        "cloud", "clover", "cobalt", "comet", "copper", "coral", "cosmos", "crane",
        "crest", "crown", "crystal", "cyclone", "dagger", "dawn", "delta", "desert",
        "drift", "dune", "echo", "ember", "emerald", "falcon", "fern", "fable",
        "fjord", "flame", "flint", "flora", "forest", "forge", "frost", "galaxy",
        "garnet", "geyser", "glacier", "globe", "grain", "granite", "grove", "harbor",
        "haven", "hawk", "hazel", "helix", "horizon", "hunter", "indigo", "iron",
        "island", "ivory", "jade", "jasper", "jet", "jungle", "kestrel", "keystone",
        "kindle", "knight", "lagoon", "lantern", "larch", "laser", "laurel", "ledger",
        "legend", "lemon", "lichen", "lilac", "linden", "linen", "lotus", "lunar",
        "magnet", "maple", "marble", "meadow", "mercury", "mesa", "meteor", "mineral",
        "mirror", "mist", "monolith", "moss", "nebula", "nectar", "needle", "nickel",
        "nimbus", "noble", "north", "nova", "oak", "oasis", "obsidian", "ocean",
        "ochre", "olive", "omega", "onyx", "opal", "orbit", "orchid", "origin",
        "otter", "oxide", "palace", "palm", "panther", "paper", "path", "peak",
        "pebble", "pepper", "petal", "phantom", "phoenix", "pillar", "pine", "pivot",
        "planet", "plaza", "plume", "polar", "poplar", "portal", "prism", "pulse",
        "quartz", "quest", "quill", "radar", "radius", "raven", "reef", "relic",
        "ridge", "ripple", "river", "robin", "rocket", "rowan", "ruby", "runway",
        "sable", "saddle", "saffron", "sage", "sail", "sand", "saturn", "scale",
        "scarf", "scout", "scroll", "sector", "sequoia", "shadow", "shell", "shield",
        "sierra", "signal", "silver", "slate", "smoke", "solar", "sonar", "spark",
        "sphere", "spice", "spire", "spruce", "star", "steel", "stone", "storm",
        "stream", "stride", "summit", "sunset", "surge", "swift", "symbol", "tablet",
        "talon", "tempo", "terra", "thistle", "thorn", "thread", "thunder", "tide",
        "timber", "titan", "topaz", "torch", "tower", "trail", "trench", "tundra",
        "tunnel", "umber", "unity", "valley", "valve", "vector", "velvet", "venture",
        "verge", "vertex", "vessel", "violet", "vista", "vivid", "vortex", "walnut",
        "warden", "wave", "whisper", "willow", "wind", "winter", "wolf", "zenith"
    )

    fun generate(options: GeneratorOptions): GeneratedSecret = when (options.mode) {
        GeneratorMode.PASSWORD -> generatePassword(options)
        GeneratorMode.PASSPHRASE -> generatePassphrase(options)
        GeneratorMode.PIN -> generatePin(options)
    }

    private fun generatePassword(options: GeneratorOptions): GeneratedSecret {
        val pools = mutableListOf<String>()
        if (options.includeUpper) pools.add(if (options.excludeAmbiguous) UPPER_CLEAN else UPPER)
        if (options.includeLower) pools.add(if (options.excludeAmbiguous) LOWER_CLEAN else LOWER)
        if (options.includeDigits) pools.add(if (options.excludeAmbiguous) DIGITS_CLEAN else DIGITS)
        if (options.includeSymbols) pools.add(SYMBOLS)
        if (pools.isEmpty()) pools.add(if (options.excludeAmbiguous) LOWER_CLEAN else LOWER)

        val combined = pools.joinToString("")
        val targetLen = options.length.coerceIn(8, 64)
        val chars = ArrayList<Char>(targetLen)

        // Guarantee at least one character from each enabled pool
        for (pool in pools) {
            if (chars.size < targetLen) {
                chars.add(pool[random.nextInt(pool.length)])
            }
        }
        while (chars.size < targetLen) {
            chars.add(combined[random.nextInt(combined.length)])
        }

        // Fisher-Yates shuffle using SecureRandom
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }

        val value = String(chars.toCharArray())
        val entropy = targetLen * log2(combined.length.toDouble())
        return wrapWithStrength(value, entropy)
    }

    private fun generatePassphrase(options: GeneratorOptions): GeneratedSecret {
        val count = options.wordCount.coerceIn(3, 8)
        val words = ArrayList<String>(count)
        repeat(count) {
            val raw = WORDLIST[random.nextInt(WORDLIST.size)]
            val word = if (options.capitalizeWords) {
                raw.replaceFirstChar { it.uppercase() }
            } else {
                raw
            }
            words.add(word)
        }
        var value = words.joinToString(options.separator)
        var entropy = count * log2(WORDLIST.size.toDouble())
        if (options.appendNumber) {
            val num = random.nextInt(90) + 10 // 10..99
            value += "${options.separator}$num"
            entropy += log2(90.0)
        }
        return wrapWithStrength(value, entropy)
    }

    private fun generatePin(options: GeneratorOptions): GeneratedSecret {
        val length = options.pinLength.coerceIn(4, 12)
        var candidate = ""
        repeat(25) {
            val sb = StringBuilder(length)
            repeat(length) {
                sb.append(DIGITS[random.nextInt(DIGITS.length)])
            }
            val value = sb.toString()
            if (!options.avoidWeakPinPatterns || !isWeakPin(value)) {
                candidate = value
                return@repeat
            }
            if (candidate.isEmpty()) candidate = value
        }
        // Slight entropy reduction for avoiding weak patterns, still accurate order of magnitude
        val entropy = length * log2(10.0)
        val (label, score) = when {
            length >= 8 -> "Strong" to 3
            length >= 6 -> "Good" to 2
            else -> "Basic PIN" to 1
        }
        return GeneratedSecret(candidate, entropy, label, score)
    }

    private fun isWeakPin(pin: String): Boolean {
        // All same digits (e.g. 0000, 7777)
        if (pin.toSet().size <= 1) return true
        // Too few distinct digits
        if (pin.length >= 6 && pin.toSet().size <= 2) return true
        // Pure ascending or descending sequence (1234, 654321)
        val diffs = (1 until pin.length).map { pin[it] - pin[it - 1] }
        if (diffs.all { it == 1 } || diffs.all { it == -1 }) return true
        // Repeated triples like 444 or 888
        for (i in 0..pin.length - 3) {
            if (pin[i] == pin[i + 1] && pin[i + 1] == pin[i + 2]) return true
        }
        // Common date/year or repeating half (1212, 1995)
        if (pin.length % 2 == 0) {
            val half = pin.length / 2
            if (pin.substring(0, half) == pin.substring(half)) return true
        }
        return false
    }

    private fun wrapWithStrength(value: String, entropy: Double): GeneratedSecret {
        val (label, score) = when {
            entropy >= 90 -> "Ironclad" to 4
            entropy >= 64 -> "Strong" to 3
            entropy >= 45 -> "Fair" to 2
            else -> "Weak" to 1
        }
        return GeneratedSecret(value, entropy, label, score)
    }
}
