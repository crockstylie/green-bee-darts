package fr.antoinehory.greenbeedarts.data.multiplayer

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Harnais de tests loopback bout en bout hôte ↔ 2 clients (joueur + tableau d'affichage)
 * via [InMemoryMultiplayerHub] et [InMemoryMultiplayerTransport] sans appareil physique.
 */
class MultiplayerLoopbackTest {

    private fun newScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Test
    fun pinRejectsWrongCodeAndAcceptsValidCode() = runBlocking {
        val hub = InMemoryMultiplayerHub()
        val hostScope = newScope()
        val clientScope = newScope()
        try {
            val host = MultiplayerSessionController(
                transport = InMemoryMultiplayerTransport("ep-host", hub),
                scope = hostScope,
                peerIdProvider = { "host-1" },
            )
            val client = MultiplayerSessionController(
                transport = InMemoryMultiplayerTransport("ep-c1", hub),
                scope = clientScope,
                peerIdProvider = { "p-2" },
            )

            host.startHosting(
                hostPlayerName = "Crock",
                sessionType = PlaySessionType.VIRTUAL_DARTS,
                rules = DartRulesConfig.quick501(),
                tableName = "Table Clover",
                pin = "4821",
            )
            client.startDiscovery()
            val table = client.state.value.discoveredTables.first()

            // Mauvais PIN -> refusé
            client.joinTable(table, "Sean", "0000", PeerRole.PLAYER)
            assertEquals("INVALID_PIN", client.state.value.joinRejectedReason)
            assertEquals(MultiplayerPhase.DISCOVERING, client.state.value.phase)
            assertEquals(1, host.state.value.session?.peers?.size)

            // Bon PIN -> accepté + roster mis à jour
            client.joinTable(table, "Sean", "4821", PeerRole.PLAYER)
            assertEquals(MultiplayerPhase.WAITING_IN_LOBBY, client.state.value.phase)
            assertNull(client.state.value.joinRejectedReason)
            assertEquals(2, host.state.value.session?.peers?.size)
            assertEquals(2, client.state.value.session?.peers?.size)
        } finally {
            hostScope.cancel()
            clientScope.cancel()
        }
    }

    @Test
    fun virtualMatchSyncsCanonicalThrowAndUndoAcrossHostPlayerAndSpectator() = runBlocking {
        val hub = InMemoryMultiplayerHub()
        val hostScope = newScope()
        val playerScope = newScope()
        val specScope = newScope()
        try {
            val host = MultiplayerSessionController(
                transport = InMemoryMultiplayerTransport("ep-host", hub),
                scope = hostScope,
                peerIdProvider = { "host-1" },
            )
            val player = MultiplayerSessionController(
                transport = InMemoryMultiplayerTransport("ep-p2", hub),
                scope = playerScope,
                peerIdProvider = { "p-2" },
            )
            val spectator = MultiplayerSessionController(
                transport = InMemoryMultiplayerTransport("ep-spec", hub),
                scope = specScope,
                peerIdProvider = { "spec-1" },
            )

            val clientThrows = mutableListOf<CanonicalThrowNotification>()
            val specThrows = mutableListOf<CanonicalThrowNotification>()
            playerScope.launch { player.canonicalThrows.collect { clientThrows.add(it) } }
            specScope.launch { spectator.canonicalThrows.collect { specThrows.add(it) } }

            host.startHosting(
                hostPlayerName = "Crock",
                sessionType = PlaySessionType.VIRTUAL_DARTS,
                rules = DartRulesConfig.quick501(),
                tableName = "Table Beenness",
                pin = "1904",
            )
            player.startDiscovery()
            spectator.startDiscovery()

            player.joinTable(player.state.value.discoveredTables.first(), "Sean", "1904", PeerRole.PLAYER)
            spectator.joinTable(spectator.state.value.discoveredTables.first(), "Pub TV", "1904", PeerRole.SPECTATOR_SCOREBOARD)

            val started = host.startMatch("match-mp-1")
            assertTrue(started.isSuccess)

            // Le spectateur ne joue pas et reste en lecture seule
            assertEquals(2, host.state.value.matchState?.players?.size)
            assertFalse(spectator.state.value.canLocalControlInput)
            assertTrue(spectator.state.value.isSpectator)
            assertTrue(host.state.value.canLocalControlInput)
            assertFalse(player.state.value.canLocalControlInput)

            // Les pairs distants sont marqués REMOTE sur l'hôte (anti-triche succès)
            assertEquals(PlayerType.HUMAN, host.state.value.matchState?.players?.get(0)?.type)
            assertEquals(PlayerType.REMOTE, host.state.value.matchState?.players?.get(1)?.type)

            // L'hôte lance 1 fléchette : courbe 2.5D canonique identique chez les 3 pairs
            host.submitVirtualThrow(ThrowInput(aimX = 0f, aimY = -0.58f, power01 = 0.60f, seed = 42L))
            assertEquals(1, clientThrows.size)
            assertEquals(1, specThrows.size)
            assertEquals(clientThrows.first().impact, specThrows.first().impact)
            assertEquals(
                host.state.value.matchState?.players?.get(0)?.score,
                player.state.value.matchState?.players?.get(0)?.score,
            )
            assertEquals(
                host.state.value.matchState?.players?.get(0)?.score,
                spectator.state.value.matchState?.players?.get(0)?.score,
            )

            // Undo autoritaire synchronise les 3 appareils
            host.undoLastThrow()
            assertEquals(501, host.state.value.matchState?.players?.get(0)?.score)
            assertEquals(501, player.state.value.matchState?.players?.get(0)?.score)
            assertEquals(501, spectator.state.value.matchState?.players?.get(0)?.score)

            // Fin de volée -> tour du client Sean qui soumet un ThrowVectorCommand
            host.advanceVisit()
            assertFalse(host.state.value.canLocalControlInput)
            assertTrue(player.state.value.canLocalControlInput)

            player.submitVirtualThrow(ThrowInput(aimX = 0.0f, aimY = -0.58f, power01 = 0.60f, seed = 77L))
            assertEquals(2, clientThrows.size)
            assertEquals(2, specThrows.size)
            assertEquals(
                host.state.value.matchState?.players?.get(1)?.score,
                player.state.value.matchState?.players?.get(1)?.score,
            )
        } finally {
            hostScope.cancel()
            playerScope.cancel()
            specScope.cancel()
        }
    }

    @Test
    fun scorerPassChalkReactionsAndDisconnectResilience() = runBlocking {
        var nowMs = 10_000L
        val hub = InMemoryMultiplayerHub()
        val hostTransport = InMemoryMultiplayerTransport("ep-host", hub)
        val clientTransport = InMemoryMultiplayerTransport("ep-p2", hub)
        val hostScope = newScope()
        val clientScope = newScope()
        try {
            val host = MultiplayerSessionController(
                transport = hostTransport,
                scope = hostScope,
                clockMs = { nowMs },
                peerIdProvider = { "host-1" },
            )
            val client = MultiplayerSessionController(
                transport = clientTransport,
                scope = clientScope,
                clockMs = { nowMs },
                peerIdProvider = { "p-2" },
            )

            val hostReactions = mutableListOf<MultiplayerCommand.PubReactionEvent>()
            val clientReactions = mutableListOf<MultiplayerCommand.PubReactionEvent>()
            hostScope.launch { host.reactionEvents.collect { hostReactions.add(it) } }
            clientScope.launch { client.reactionEvents.collect { clientReactions.add(it) } }

            host.startHosting(
                hostPlayerName = "Crock",
                sessionType = PlaySessionType.REAL_BOARD_SCORER,
                rules = DartRulesConfig.quick501(),
                tableName = "Table Harp",
                pin = "2468",
            )
            client.startDiscovery()
            client.joinTable(client.state.value.discoveredTables.first(), "Sean", "2468", PeerRole.PLAYER)
            host.startMatch("match-scorer-1")

            // L'hôte a la craie et saisit un Triple 20
            assertTrue(host.state.value.hasChalk)
            assertFalse(client.state.value.hasChalk)
            host.submitScorerHit(DartSegment(20, RingType.TRIPLE), 0f, -0.58f)
            assertEquals(441, host.state.value.matchState?.players?.get(0)?.score)
            assertEquals(441, client.state.value.matchState?.players?.get(0)?.score)

            // Passage de la craie en 1 tap
            host.passChalk("p-2")
            assertFalse(host.state.value.hasChalk)
            assertTrue(client.state.value.hasChalk)

            // L'hôte ne peut plus saisir ; le client saisit un Single 20
            host.submitScorerHit(DartSegment(20, RingType.SINGLE_OUTER), 0f, -0.75f)
            assertEquals(441, host.state.value.matchState?.players?.get(0)?.score)
            client.submitScorerHit(DartSegment(20, RingType.SINGLE_OUTER), 0f, -0.75f)
            assertEquals(421, host.state.value.matchState?.players?.get(0)?.score)
            assertEquals(421, client.state.value.matchState?.players?.get(0)?.score)

            // Réaction conviviale sous-bock + anti-spam cooldown
            client.sendReaction(PubReactionKind.SLAINTE)
            client.sendReaction(PubReactionKind.NICE) // ignorée car < 1200ms
            assertEquals(1, hostReactions.size)
            assertEquals(PubReactionKind.SLAINTE, hostReactions.first().kind)
            assertEquals(1, clientReactions.size)

            // Avance au tour de Sean puis simule une déconnexion
            client.advanceVisit()
            assertEquals("p-2", host.state.value.matchState?.currentPlayer?.id)
            hostTransport.simulateDropFrom("ep-p2")

            // La craie revient automatiquement à l'hôte + statut RECONNECTING côté client
            assertTrue(host.state.value.hasChalk)
            assertTrue(host.state.value.isCurrentPlayerDisconnected())
            assertEquals(MultiplayerPhase.RECONNECTING, client.state.value.phase)

            // Après > 15s, l'hôte détecte la déconnexion prolongée et peut passer le tour
            nowMs += 16_000L
            assertTrue(host.state.value.hasStaleDisconnectedPeer(nowMs))
            host.skipDisconnectedTurn()
            assertEquals("host-1", host.state.value.matchState?.currentPlayer?.id)

            // Le client choisit de continuer localement sans perdre son score
            val fallback = client.switchToLocalPassAndPlay()
            assertNotNull(fallback)
            assertEquals(421, fallback?.players?.get(0)?.score)
            assertTrue(fallback?.players?.all { it.type == PlayerType.HUMAN } == true)
            assertEquals(MultiplayerPhase.IDLE, client.state.value.phase)
        } finally {
            hostScope.cancel()
            clientScope.cancel()
        }
    }
}
