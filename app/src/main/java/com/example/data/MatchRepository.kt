package com.example.data

import kotlinx.coroutines.flow.Flow

class MatchRepository(private val matchDao: MatchDao) {
    val allMatches: Flow<List<MatchEntity>> = matchDao.getAllMatches()

    suspend fun insertMatch(match: MatchEntity) {
        matchDao.insertMatch(match)
    }

    suspend fun deleteMatch(match: MatchEntity) {
        matchDao.deleteMatch(match)
    }

    suspend fun clearAllMatches() {
        matchDao.clearAllMatches()
    }
}
