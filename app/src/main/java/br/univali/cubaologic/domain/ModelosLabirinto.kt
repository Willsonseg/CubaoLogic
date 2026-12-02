package br.univali.cubaologic.domain

enum class FaceCubo { FRENTE, DIREITA, TRAS, ESQUERDA, CIMA, BAIXO }

enum class Direcao(val dx: Int, val dy: Int, val rotulo: String) {
    NORTE(0, -1, "Norte (↑)"),
    LESTE(1, 0, "Leste (→)"),
    SUL(0, 1, "Sul (↓)"),
    OESTE(-1, 0, "Oeste (←)");

    fun girarHorario(): Direcao = when (this) {
        NORTE -> LESTE
        LESTE -> SUL
        SUL -> OESTE
        OESTE -> NORTE
    }

    fun girarAntiHorario(): Direcao = when (this) {
        NORTE -> OESTE
        OESTE -> SUL
        SUL -> LESTE
        LESTE -> NORTE
    }
}

enum class CorCaminho(val rotulo: String, val simbolo: String) {
    NEUTRA("Neutra", "○"),
    AZUL("Azul", "●"),
    VERMELHA("Vermelha", "▲"),
    AMARELA("Amarela", "■")
}

enum class TipoNo {
    COMUM,
    SAIDA,
    PIVO_HORARIO,
    PIVO_ANTI_HORARIO,
    TROCA_COR,
    PORTAL
}

data class NoLabirinto(
    val id: String,
    val face: FaceCubo,
    val x: Int,
    val y: Int,
    val tipo: TipoNo = TipoNo.COMUM,
    val novaCor: CorCaminho? = null,
    val portalSimbolo: String? = null,
    val orientacaoSaidaExigida: Direcao? = null
)

data class Aresta(
    val de: String,
    val para: String,
    val orientacaoExigida: Direcao? = null,
    val corExigida: CorCaminho? = null
)

data class Labirinto(
    val id: String,
    val titulo: String,
    val dificuldade: String,
    val ordem: Int,
    val tamanhoGrade: Int,
    val noInicialId: String,
    val orientacaoInicial: Direcao,
    val corInicial: CorCaminho,
    val nos: List<NoLabirinto>,
    val arestas: List<Aresta>
)

/**
 * Registra cada passo do rastro (R3c) e permite o Desfazer (R3a).
 */
data class PassoHistorico(
    val noId: String,
    val orientacao: Direcao,
    val cor: CorCaminho
)

/**
 * Único objeto de estado imutável exposto pelo ViewModel via StateFlow (R4).
 */
data class EstadoJogo(
    val labirinto: Labirinto,
    val noAtualId: String,
    val orientacaoAtual: Direcao,
    val corAtual: CorCaminho,
    val rastro: List<PassoHistorico>,
    val mensagemFeedback: String? = null,
    val concluido: Boolean = false
) {
    companion object {
        fun iniciar(labirinto: Labirinto): EstadoJogo {
            val passoInicial = PassoHistorico(
                noId = labirinto.noInicialId,
                orientacao = labirinto.orientacaoInicial,
                cor = labirinto.corInicial
            )
            return EstadoJogo(
                labirinto = labirinto,
                noAtualId = labirinto.noInicialId,
                orientacaoAtual = labirinto.orientacaoInicial,
                corAtual = labirinto.corInicial,
                rastro = listOf(passoInicial)
            )
        }
    }
}