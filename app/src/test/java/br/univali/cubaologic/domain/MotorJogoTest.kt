package br.univali.cubaologic.domain

import org.junit.Assert.*
import org.junit.Test

class MotorJogoTest {

    private fun criarLabirintoTeste(): Labirinto {
        return Labirinto(
            id = "teste_01",
            titulo = "Labirinto de Teste",
            dificuldade = "INICIANTE",
            ordem = 1,
            tamanhoGrade = 3,
            noInicialId = "f1_0_0",
            orientacaoInicial = Direcao.NORTE,
            corInicial = CorCaminho.NEUTRA,
            nos = listOf(
                NoLabirinto("f1_0_0", FaceCubo.FRENTE, 0, 0, TipoNo.COMUM),
                NoLabirinto("f1_1_0", FaceCubo.FRENTE, 1, 0, TipoNo.COMUM),
                NoLabirinto("f1_0_1", FaceCubo.FRENTE, 0, 1, TipoNo.PIVO_HORARIO),
                NoLabirinto("f1_1_1", FaceCubo.FRENTE, 1, 1, TipoNo.TROCA_COR, novaCor = CorCaminho.AZUL),
                NoLabirinto("f1_2_1", FaceCubo.FRENTE, 2, 1, TipoNo.PORTAL, portalSimbolo = "◈"),
                NoLabirinto("f2_0_0", FaceCubo.DIREITA, 0, 0, TipoNo.PORTAL, portalSimbolo = "◈")
            ),
            arestas = listOf(
                // Passagem livre
                Aresta("f1_0_0", "f1_0_1"),
                // Passagem bloqueada por orientação (só abre em LESTE)
                Aresta("f1_0_0", "f1_1_0", orientacaoExigida = Direcao.LESTE),
                // Passagem após o pivô (só abre em LESTE)
                Aresta("f1_0_1", "f1_1_1", orientacaoExigida = Direcao.LESTE),
                Aresta("f1_1_1", "f1_2_1")
            )
        )
    }

    @Test
    fun `1 - movimento valido avanca o jogador e registra rastro`() {
        val estadoInicial = EstadoJogo.iniciar(criarLabirintoTeste())

        val novoEstado = mover(estadoInicial, Direcao.SUL)

        assertEquals("f1_0_1", novoEstado.noAtualId)
        assertEquals(2, novoEstado.rastro.size)
        assertNull(novoEstado.mensagemFeedback)
    }

    @Test
    fun `2 - movimento bloqueado por orientacao mantem posicao e exibe motivo`() {
        val estadoInicial = EstadoJogo.iniciar(criarLabirintoTeste()) // orientação NORTE

        val resultado = mover(estadoInicial, Direcao.LESTE) // exige LESTE

        assertEquals("f1_0_0", resultado.noAtualId)
        assertNotNull(resultado.mensagemFeedback)
        assertTrue(resultado.mensagemFeedback!!.contains("Leste"))
    }

    @Test
    fun `3 - pivo de giro muda orientacao e destrava passagem antes fechada`() {
        val estadoInicial = EstadoJogo.iniciar(criarLabirintoTeste()) // NORTE

        // Desce para o pivô horário -> orientação vira LESTE
        val aposPivo = mover(estadoInicial, Direcao.SUL)
        assertEquals(Direcao.LESTE, aposPivo.orientacaoAtual)

        // Agora consegue atravessar a passagem que exige LESTE
        val aposPassagem = mover(aposPivo, Direcao.LESTE)
        assertEquals("f1_1_1", aposPassagem.noAtualId)
        assertEquals(CorCaminho.AZUL, aposPassagem.corAtual)
    }

    @Test
    fun `4 - atravessar portal muda de face mantendo orientacao e cor`() {
        val inicial = EstadoJogo.iniciar(criarLabirintoTeste())
        val noPivo = mover(inicial, Direcao.SUL)       // vira LESTE
        val naCor = mover(noPivo, Direcao.LESTE)       // vira AZUL
        val noPortal = mover(naCor, Direcao.LESTE)     // chega no portal ◈ da FRENTE

        val naOutraFace = atravessarPortal(noPortal, "f2_0_0")

        assertEquals("f2_0_0", naOutraFace.noAtualId)
        assertEquals(Direcao.LESTE, naOutraFace.orientacaoAtual)
        assertEquals(CorCaminho.AZUL, naOutraFace.corAtual)
    }
    @Test
    fun `5 - direcoesComPassagem inclui passagem trancada e ignora paredes`() {
        val estadoInicial = EstadoJogo.iniciar(criarLabirintoTeste())

        // Em f1_0_0 existem arestas para SUL (livre) e LESTE (trancada por orientação).
        // NORTE e OESTE não têm caminho.
        val direcoes = direcoesComPassagem(estadoInicial)

        assertEquals(setOf(Direcao.SUL, Direcao.LESTE), direcoes)
    }
}