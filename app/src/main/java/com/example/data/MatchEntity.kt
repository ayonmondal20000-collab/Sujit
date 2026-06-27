package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val team1Name: String,
    val team2Name: String,
    val totalOvers: Int,
    val team1Runs: Int,
    val team1Wickets: Int,
    val team1Balls: Int,
    val team2Runs: Int,
    val team2Wickets: Int,
    val team2Balls: Int,
    val winner: String,
    val resultText: String,
    val timestamp: Long = System.currentTimeMillis()
)
