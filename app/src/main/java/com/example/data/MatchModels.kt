package com.example.data

data class PlayerState(
    val name: String,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0
) {
    val strikeRate: Double
        get() = if (balls > 0) (runs.toDouble() / balls * 100) else 0.0
}

data class BowlerState(
    val name: String,
    val balls: Int = 0, // only valid delivery balls (no wide / no-ball)
    val runsConceded: Int = 0,
    val wickets: Int = 0
) {
    val oversString: String
        get() = "${balls / 6}.${balls % 6}"

    val economy: Double
        get() {
            val overs = balls.toDouble() / 6
            return if (overs > 0) (runsConceded.toDouble() / overs) else 0.0
        }
}

data class InningsState(
    val battingTeam: String,
    val bowlingTeam: String,
    val runs: Int = 0,
    val wickets: Int = 0,
    val balls: Int = 0,
    val extras: Int = 0, // total extras (wides, no balls, byes, etc.)
    val striker: PlayerState,
    val nonStriker: PlayerState,
    val bowler: BowlerState,
    val overHistory: List<String> = emptyList(), // e.g. ["1", "4", "Wd", "W", "6"]
    val matchLogs: List<String> = emptyList() // list of commentary strings
) {
    val oversString: String
        get() = "${balls / 6}.${balls % 6}"

    val runRate: Double
        get() {
            val overs = balls.toDouble() / 6
            return if (overs > 0) (runs.toDouble() / overs) else 0.0
        }
}

enum class MatchScreen {
    HOME,
    SETUP,
    SCORING,
    SUMMARY
}

data class LiveMatchState(
    val screen: MatchScreen = MatchScreen.HOME,
    val team1Name: String = "Team 1",
    val team2Name: String = "Team 2",
    val totalOvers: Int = 5,
    val currentInningsNum: Int = 1, // 1 = Team 1 batting, 2 = Team 2 batting
    val innings1: InningsState? = null,
    val innings2: InningsState? = null,
    val target: Int? = null, // Set for innings 2
    val resultText: String = "",
    val winner: String = "",
    val isSaved: Boolean = false
)
