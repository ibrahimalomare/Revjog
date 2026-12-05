package hu.revjog.game.engine.simulation

import hu.revjog.game.engine.ai.AiEngine
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.rules.RevjogEngine
import kotlin.math.abs
import kotlin.random.Random

/**
 * Reproducible automated simulation runner for mathematical balance & AI verification.
 */
data class SimulationStats(
    val roundsPlayed: Int,
    val seed: Long,
    val lightDifficulty: AiDifficulty,
    val darkDifficulty: AiDifficulty,
    val firstProposerWins: Int,
    val secondPlayerWins: Int,
    val draws: Int,
    val zeroScoreGames: Int,
    val avgLightScore: Double,
    val avgDarkScore: Double,
    val avgAbsScoreDiff: Double,
    val avgDecisionTimeMs: Double,
    val totalDurationMs: Long
)

object SimulationRunner {

    fun runSingleRoundSimulation(
        rounds: Int,
        lightDifficulty: AiDifficulty,
        darkDifficulty: AiDifficulty,
        seed: Long = 1526L
    ): SimulationStats {
        val rng = Random(seed)
        val lightAi = AiEngine(Random(rng.nextLong()))
        val darkAi = AiEngine(Random(rng.nextLong()))

        var firstWins = 0
        var secondWins = 0
        var draws = 0
        var zeroScoreGames = 0
        var sumLight = 0L
        var sumDark = 0L
        var sumAbsDiff = 0L
        var totalDecisions = 0L
        var totalDecisionNs = 0L

        val startWall = System.currentTimeMillis()

        repeat(rounds) {
            var state = RevjogEngine.createNewMatch(
                matchFormat = MatchFormat.SINGLE_ROUND,
                startingProposer = PlayerColor.LIGHT
            )
            while (!state.isRoundFinished) {
                val proposerAi = if (state.proposer == PlayerColor.LIGHT) lightAi else darkAi
                val proposerDiff = if (state.proposer == PlayerColor.LIGHT) lightDifficulty else darkDifficulty
                val t0 = System.nanoTime()
                val proposal = proposerAi.chooseProposal(state, proposerDiff)
                totalDecisionNs += (System.nanoTime() - t0)
                totalDecisions++
                state = RevjogEngine.propose(state, proposal.first, proposal.second).getOrThrow()

                val allocAi = if (state.allocator == PlayerColor.LIGHT) lightAi else darkAi
                val allocDiff = if (state.allocator == PlayerColor.LIGHT) lightDifficulty else darkDifficulty
                val t1 = System.nanoTime()
                val allocPos = allocAi.chooseAllocation(state, allocDiff)
                totalDecisionNs += (System.nanoTime() - t1)
                totalDecisions++
                state = RevjogEngine.allocate(state, allocPos).getOrThrow()
            }

            val l = state.scoreSummary.lightScore
            val d = state.scoreSummary.darkScore
            sumLight += l
            sumDark += d
            sumAbsDiff += abs(l - d)
            if (l == 0 && d == 0) zeroScoreGames++
            when {
                l > d -> firstWins++
                d > l -> secondWins++
                else -> draws++
            }
        }

        val elapsed = System.currentTimeMillis() - startWall
        return SimulationStats(
            roundsPlayed = rounds,
            seed = seed,
            lightDifficulty = lightDifficulty,
            darkDifficulty = darkDifficulty,
            firstProposerWins = firstWins,
            secondPlayerWins = secondWins,
            draws = draws,
            zeroScoreGames = zeroScoreGames,
            avgLightScore = sumLight.toDouble() / rounds,
            avgDarkScore = sumDark.toDouble() / rounds,
            avgAbsScoreDiff = sumAbsDiff.toDouble() / rounds,
            avgDecisionTimeMs = (totalDecisionNs / 1_000_000.0) / totalDecisions,
            totalDurationMs = elapsed
        )
    }
}
