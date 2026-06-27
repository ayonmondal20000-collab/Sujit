package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MatchViewModel(private val repository: MatchRepository) : ViewModel() {

    private val _state = MutableStateFlow(LiveMatchState())
    val state: StateFlow<LiveMatchState> = _state.asStateFlow()

    // Database matches
    val matchHistory: StateFlow<List<MatchEntity>> = repository.allMatches
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // History stack for Undo functionality
    private val stateHistory = mutableListOf<LiveMatchState>()

    private fun pushHistory() {
        // Keep a copy of the current state before modifying it
        stateHistory.add(_state.value.copy())
        if (stateHistory.size > 20) {
            stateHistory.removeAt(0) // Limit undo depth
        }
    }

    fun startMatch(team1: String, team2: String, overs: Int) {
        val t1 = team1.ifBlank { "Team 1" }
        val t2 = team2.ifBlank { "Team 2" }
        val ov = if (overs <= 0) 5 else overs

        val initialInnings = InningsState(
            battingTeam = t1,
            bowlingTeam = t2,
            striker = PlayerState("Batter 1"),
            nonStriker = PlayerState("Batter 2"),
            bowler = BowlerState("Bowler 1"),
            matchLogs = listOf("Match started! $t1 won the toss and elected to bat.")
        )

        _state.value = LiveMatchState(
            screen = MatchScreen.SCORING,
            team1Name = t1,
            team2Name = t2,
            totalOvers = ov,
            currentInningsNum = 1,
            innings1 = initialInnings,
            innings2 = null,
            target = null
        )
        stateHistory.clear()
    }

    fun recordRuns(runs: Int) {
        val currentState = _state.value
        val innings = currentInnings() ?: return
        pushHistory()

        // If previous ball finished an over, reset the over history for visual cleanliness
        val isNewOver = innings.balls > 0 && innings.balls % 6 == 0 && innings.overHistory.size >= 6
        val cleanOverHistory = if (isNewOver) emptyList() else innings.overHistory

        // Update active batsman stats
        val updatedStriker = innings.striker.copy(
            runs = innings.striker.runs + runs,
            balls = innings.striker.balls + 1,
            fours = innings.striker.fours + if (runs == 4) 1 else 0,
            sixes = innings.striker.sixes + if (runs == 6) 1 else 0
        )

        // Update bowler stats
        val updatedBowler = innings.bowler.copy(
            balls = innings.bowler.balls + 1,
            runsConceded = innings.bowler.runsConceded + runs
        )

        // Swapping batsman for odd runs
        val shouldSwap = runs % 2 != 0
        var finalStriker = updatedStriker
        var finalNonStriker = innings.nonStriker

        if (shouldSwap) {
            finalStriker = innings.nonStriker
            finalNonStriker = updatedStriker
        }

        // Increment balls and runs
        val newBalls = innings.balls + 1
        val newRuns = innings.runs + runs
        val ballDesc = "${innings.oversString} (Ball ${innings.balls % 6 + 1}): $runs run(s)"

        // Check for over completion swap
        var finalOverHistory = cleanOverHistory + runs.toString()
        val isOverComplete = newBalls % 6 == 0

        if (isOverComplete && !isTargetMet(newRuns, currentState.target)) {
            // Swap striker and non-striker at end of over
            val temp = finalStriker
            finalStriker = finalNonStriker
            finalNonStriker = temp
        }

        val updatedInnings = innings.copy(
            runs = newRuns,
            balls = newBalls,
            striker = finalStriker,
            nonStriker = finalNonStriker,
            bowler = updatedBowler,
            overHistory = finalOverHistory,
            matchLogs = listOf(ballDesc) + innings.matchLogs
        )

        updateInningsState(updatedInnings)
        checkInningsEnd()
    }

    fun recordWide() {
        val innings = currentInnings() ?: return
        pushHistory()

        val isNewOver = innings.balls > 0 && innings.balls % 6 == 0 && innings.overHistory.size >= 6
        val cleanOverHistory = if (isNewOver) emptyList() else innings.overHistory

        val newRuns = innings.runs + 1
        val newExtras = innings.extras + 1
        val updatedBowler = innings.bowler.copy(
            runsConceded = innings.bowler.runsConceded + 1
        )

        val ballDesc = "Extras: Wide ball"
        val updatedInnings = innings.copy(
            runs = newRuns,
            extras = newExtras,
            bowler = updatedBowler,
            overHistory = cleanOverHistory + "Wd",
            matchLogs = listOf(ballDesc) + innings.matchLogs
        )

        updateInningsState(updatedInnings)
        checkInningsEnd()
    }

    fun recordNoBall(batsmanRuns: Int) {
        val innings = currentInnings() ?: return
        pushHistory()

        val isNewOver = innings.balls > 0 && innings.balls % 6 == 0 && innings.overHistory.size >= 6
        val cleanOverHistory = if (isNewOver) emptyList() else innings.overHistory

        // Batsman gets credited for runs scored off the bat, balls don't increase for batsman
        val updatedStriker = innings.striker.copy(
            runs = innings.striker.runs + batsmanRuns,
            fours = innings.striker.fours + if (batsmanRuns == 4) 1 else 0,
            sixes = innings.striker.sixes + if (batsmanRuns == 6) 1 else 0
        )

        val totalRunsThisBall = batsmanRuns + 1 // batsman runs + 1 no ball run
        val newRuns = innings.runs + totalRunsThisBall
        val newExtras = innings.extras + 1

        val updatedBowler = innings.bowler.copy(
            runsConceded = innings.bowler.runsConceded + totalRunsThisBall
        )

        // Swap batsmen if runs off the bat are odd
        val shouldSwap = batsmanRuns % 2 != 0
        var finalStriker = updatedStriker
        var finalNonStriker = innings.nonStriker

        if (shouldSwap) {
            finalStriker = innings.nonStriker
            finalNonStriker = updatedStriker
        }

        val ballDesc = "Extras: No Ball + $batsmanRuns run(s)"
        val updatedInnings = innings.copy(
            runs = newRuns,
            extras = newExtras,
            striker = finalStriker,
            nonStriker = finalNonStriker,
            bowler = updatedBowler,
            overHistory = cleanOverHistory + "Nb",
            matchLogs = listOf(ballDesc) + innings.matchLogs
        )

        updateInningsState(updatedInnings)
        checkInningsEnd()
    }

    fun recordWicket() {
        val currentState = _state.value
        val innings = currentInnings() ?: return
        pushHistory()

        val isNewOver = innings.balls > 0 && innings.balls % 6 == 0 && innings.overHistory.size >= 6
        val cleanOverHistory = if (isNewOver) emptyList() else innings.overHistory

        val newWickets = innings.wickets + 1
        val newBalls = innings.balls + 1

        // Update bowler stats
        val updatedBowler = innings.bowler.copy(
            balls = innings.bowler.balls + 1,
            wickets = innings.bowler.wickets + 1
        )

        // Striker is OUT! Update batsman stats (current striker gets retired)
        val retiredStriker = innings.striker.copy(
            balls = innings.striker.balls + 1
        )

        val ballDesc = "${innings.oversString} (Ball ${innings.balls % 6 + 1}): WICKET! OUT!"

        // Over history
        var finalOverHistory = cleanOverHistory + "W"
        val isOverComplete = newBalls % 6 == 0

        // Get new batsman name
        val nextBatsmanName = "Batter ${newWickets + 2}"
        var finalStriker = PlayerState(nextBatsmanName)
        var finalNonStriker = innings.nonStriker

        if (isOverComplete && !isTargetMet(innings.runs, currentState.target)) {
            // Swap striker and non-striker ends at the completion of an over
            val temp = finalStriker
            finalStriker = finalNonStriker
            finalNonStriker = temp
        }

        val updatedInnings = innings.copy(
            wickets = newWickets,
            balls = newBalls,
            striker = finalStriker,
            nonStriker = finalNonStriker,
            bowler = updatedBowler,
            overHistory = finalOverHistory,
            matchLogs = listOf(ballDesc, "Retired Batter: ${retiredStriker.name} (${retiredStriker.runs} off ${retiredStriker.balls})") + innings.matchLogs
        )

        updateInningsState(updatedInnings)
        checkInningsEnd()
    }

    fun recordBye(runs: Int) {
        val currentState = _state.value
        val innings = currentInnings() ?: return
        pushHistory()

        val isNewOver = innings.balls > 0 && innings.balls % 6 == 0 && innings.overHistory.size >= 6
        val cleanOverHistory = if (isNewOver) emptyList() else innings.overHistory

        // Balls increase for batsman and bowler but batsman doesn't get runs, bowler doesn't get runs conceded
        val updatedStriker = innings.striker.copy(
            balls = innings.striker.balls + 1
        )

        val updatedBowler = innings.bowler.copy(
            balls = innings.bowler.balls + 1
        )

        val newRuns = innings.runs + runs
        val newExtras = innings.extras + runs
        val newBalls = innings.balls + 1

        // Swap batsmen if byes are odd
        val shouldSwap = runs % 2 != 0
        var finalStriker = updatedStriker
        var finalNonStriker = innings.nonStriker

        if (shouldSwap) {
            finalStriker = innings.nonStriker
            finalNonStriker = updatedStriker
        }

        val ballDesc = "${innings.oversString} (Ball ${innings.balls % 6 + 1}): $runs Bye(s)/Leg-Bye(s)"

        var finalOverHistory = cleanOverHistory + "${runs}B"
        val isOverComplete = newBalls % 6 == 0

        if (isOverComplete && !isTargetMet(newRuns, currentState.target)) {
            val temp = finalStriker
            finalStriker = finalNonStriker
            finalNonStriker = temp
        }

        val updatedInnings = innings.copy(
            runs = newRuns,
            extras = newExtras,
            balls = newBalls,
            striker = finalStriker,
            nonStriker = finalNonStriker,
            bowler = updatedBowler,
            overHistory = finalOverHistory,
            matchLogs = listOf(ballDesc) + innings.matchLogs
        )

        updateInningsState(updatedInnings)
        checkInningsEnd()
    }

    fun changeBowler(name: String) {
        val innings = currentInnings() ?: return
        pushHistory()
        val updatedInnings = innings.copy(
            bowler = BowlerState(name.ifBlank { "Bowler" }),
            overHistory = emptyList() // clear current over history for the new bowler
        )
        updateInningsState(updatedInnings)
    }

    fun updateStrikerName(name: String) {
        val innings = currentInnings() ?: return
        val updatedInnings = innings.copy(striker = innings.striker.copy(name = name))
        updateInningsState(updatedInnings)
    }

    fun updateNonStrikerName(name: String) {
        val innings = currentInnings() ?: return
        val updatedInnings = innings.copy(nonStriker = innings.nonStriker.copy(name = name))
        updateInningsState(updatedInnings)
    }

    fun updateBowlerName(name: String) {
        val innings = currentInnings() ?: return
        val updatedInnings = innings.copy(bowler = innings.bowler.copy(name = name))
        updateInningsState(updatedInnings)
    }

    fun undoLastBall() {
        if (stateHistory.isNotEmpty()) {
            _state.value = stateHistory.removeAt(stateHistory.size - 1)
        }
    }

    fun showHome() {
        _state.value = _state.value.copy(screen = MatchScreen.HOME)
    }

    fun showSetup() {
        _state.value = LiveMatchState(screen = MatchScreen.SETUP)
    }

    fun resetMatch() {
        _state.value = LiveMatchState(screen = MatchScreen.HOME)
        stateHistory.clear()
    }

    private fun currentInnings(): InningsState? {
        val currentState = _state.value
        return if (currentState.currentInningsNum == 1) currentState.innings1 else currentState.innings2
    }

    private fun updateInningsState(innings: InningsState) {
        val currentState = _state.value
        if (currentState.currentInningsNum == 1) {
            _state.value = currentState.copy(innings1 = innings)
        } else {
            _state.value = currentState.copy(innings2 = innings)
        }
    }

    private fun isTargetMet(currentRuns: Int, target: Int?): Boolean {
        return target != null && currentRuns >= target
    }

    private fun checkInningsEnd() {
        val currentState = _state.value
        val innings = currentInnings() ?: return
        val maxBalls = currentState.totalOvers * 6

        if (currentState.currentInningsNum == 1) {
            // Innings 1 ends if wickets == 10 OR balls reached limit
            if (innings.wickets >= 10 || innings.balls >= maxBalls) {
                // Transition to Innings 2
                val targetRuns = innings.runs + 1
                val innings2Batting = currentState.team2Name
                val innings2Bowling = currentState.team1Name

                val initialInnings2 = InningsState(
                    battingTeam = innings2Batting,
                    bowlingTeam = innings2Bowling,
                    striker = PlayerState("Batter 1"),
                    nonStriker = PlayerState("Batter 2"),
                    bowler = BowlerState("Bowler 1"),
                    matchLogs = listOf("Innings 1 complete! ${innings.battingTeam} scored ${innings.runs}/${innings.wickets}. Target is $targetRuns runs.")
                )

                _state.value = currentState.copy(
                    currentInningsNum = 2,
                    innings2 = initialInnings2,
                    target = targetRuns
                )
            }
        } else {
            // Innings 2 (chase) ends if:
            // 1. Target met
            // 2. All out
            // 3. Balls completed
            val target = currentState.target ?: return
            val reachedTarget = innings.runs >= target
            val allOut = innings.wickets >= 10
            val oversCompleted = innings.balls >= maxBalls

            if (reachedTarget || allOut || oversCompleted) {
                // Match complete! Determine winner
                val winner: String
                val resultText: String

                if (innings.runs >= target) {
                    winner = currentState.team2Name
                    val wicketsLeft = 10 - innings.wickets
                    resultText = "$winner won by $wicketsLeft wicket(s)!"
                } else {
                    val targetRuns = target - 1
                    if (innings.runs == targetRuns) {
                        winner = "Tie"
                        resultText = "Match Tied! Both teams scored $targetRuns runs."
                    } else {
                        winner = currentState.team1Name
                        val runsDiff = target - 1 - innings.runs
                        resultText = "$winner won by $runsDiff run(s)!"
                    }
                }

                _state.value = currentState.copy(
                    screen = MatchScreen.SUMMARY,
                    winner = winner,
                    resultText = resultText,
                    isSaved = false
                )

                // Save to DB immediately in background
                saveMatchToDb()
            }
        }
    }

    private fun saveMatchToDb() {
        val currentState = _state.value
        val i1 = currentState.innings1 ?: return
        val i2 = currentState.innings2

        viewModelScope.launch {
            val matchEntity = MatchEntity(
                team1Name = currentState.team1Name,
                team2Name = currentState.team2Name,
                totalOvers = currentState.totalOvers,
                team1Runs = i1.runs,
                team1Wickets = i1.wickets,
                team1Balls = i1.balls,
                team2Runs = i2?.runs ?: 0,
                team2Wickets = i2?.wickets ?: 0,
                team2Balls = i2?.balls ?: 0,
                winner = currentState.winner,
                resultText = currentState.resultText
            )
            repository.insertMatch(matchEntity)
            _state.value = _state.value.copy(isSaved = true)
        }
    }

    fun deleteMatch(match: MatchEntity) {
        viewModelScope.launch {
            repository.deleteMatch(match)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllMatches()
        }
    }
}

class MatchViewModelFactory(private val repository: MatchRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MatchViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MatchViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
