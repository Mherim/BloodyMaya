package com.bgbridge.model

enum class TrendArrow(val symbol: String, val displayName: String) {
    NONE("", "None"),
    DOUBLE_UP("⇈", "Rising Fast"),
    SINGLE_UP("↑", "Rising"),
    FORTY_FIVE_UP("↗", "Rising Slowly"),
    FLAT("→", "Stable"),
    FORTY_FIVE_DOWN("↘", "Falling Slowly"),
    SINGLE_DOWN("↓", "Falling"),
    DOUBLE_DOWN("⇊", "Falling Fast"),
    NOT_COMPUTABLE("?", "Unknown"),
    RATE_OUT_OF_RANGE("⚠", "Out of Range");

    companion object {
        fun fromSymbol(symbol: String): TrendArrow {
            return entries.find { it.symbol == symbol } ?: NONE
        }

        fun fromText(text: String): TrendArrow {
            return when {
                text.contains("⇈") || text.contains("double up") -> DOUBLE_UP
                text.contains("↑") || text.contains("single up") -> SINGLE_UP
                text.contains("↗") || text.contains("forty five up") -> FORTY_FIVE_UP
                text.contains("→") || text.contains("flat") -> FLAT
                text.contains("↘") || text.contains("forty five down") -> FORTY_FIVE_DOWN
                text.contains("↓") || text.contains("single down") -> SINGLE_DOWN
                text.contains("⇊") || text.contains("double down") -> DOUBLE_DOWN
                else -> NONE
            }
        }
    }
}
