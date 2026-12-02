package br.univali.cubaologic.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.univali.cubaologic.data.ProgressoRepository
import br.univali.cubaologic.data.RepositorioLabirintos
import br.univali.cubaologic.domain.Direcao
import br.univali.cubaologic.domain.EstadoJogo
import br.univali.cubaologic.domain.Labirinto
import br.univali.cubaologic.domain.TipoNo
import br.univali.cubaologic.domain.atravessarPortal
import br.univali.cubaologic.domain.desfazer
import br.univali.cubaologic.domain.mover
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import br.univali.cubaologic.domain.girarNoLocal

class JogoViewModel(
    private val repositorio: RepositorioLabirintos,
    private val progressoRepo: ProgressoRepository
) : ViewModel() {

    // Lista com todos os labirintos lidos de assets/labirintos/
    private val _labirintos = MutableStateFlow<List<Labirinto>>(emptyList())
    val labirintos: StateFlow<List<Labirinto>> = _labirintos.asStateFlow()

    // IDs dos labirintos concluídos vindos diretamente do Room via Flow -> StateFlow
    val concluidos: StateFlow<Set<String>> = progressoRepo.progresso
        .map { lista -> lista.map { it.labirintoId }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    // Menor número de passos registrado no Room por labirinto
    val recordes = progressoRepo.progresso
        .map { lista -> lista.associate { it.labirintoId to it.menorPassos } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
    )

    // Modo temporário para testar qualquer fase livremente
    // (antes da entrega final, basta trocar para false ou remover)
    private val _modoTeste = MutableStateFlow(false)
    val modoTeste: StateFlow<Boolean> = _modoTeste.asStateFlow()

    // Único objeto de estado imutável do jogo atual (Requisito R4)
    private val _estadoJogo = MutableStateFlow<EstadoJogo?>(null)
    val estadoJogo: StateFlow<EstadoJogo?> = _estadoJogo.asStateFlow()

    init {
        carregarLabirintos()
    }

    private fun carregarLabirintos() {
        val lista = repositorio.carregarTodos()
        _labirintos.value = lista

        val primeiro = lista.firstOrNull()
        if (primeiro != null) {
            _estadoJogo.value = EstadoJogo.iniciar(primeiro)
        }
    }

    fun aoAlternarModoTeste() {
        _modoTeste.update { !it }
    }

    private fun atualizarEstado(transformar: (EstadoJogo) -> EstadoJogo) {
        val atual = _estadoJogo.value ?: return
        val novo = transformar(atual)
        _estadoJogo.value = novo
        if (novo.concluido) {
            val passos = (novo.rastro.size - 1).coerceAtLeast(1)
            viewModelScope.launch {
                progressoRepo.registrarConclusao(novo.labirinto.id, passos)
            }
        }
    }

    fun aoMover(direcao: Direcao) {
        atualizarEstado { atual -> mover(atual, direcao) }
    }

    fun aoGirar() {
        atualizarEstado { atual -> girarNoLocal(atual) }
    }

    fun aoTocarNo(noDestinoId: String) {
        atualizarEstado { atual ->
            if (atual.concluido) return@atualizarEstado atual

            val noAtual = atual.labirinto.nos.find { it.id == atual.noAtualId }
                ?: return@atualizarEstado atual
            val noDestino = atual.labirinto.nos.find { it.id == noDestinoId }
                ?: return@atualizarEstado atual

            if (noAtual.id == noDestino.id) {
                val ehGiro = noAtual.tipo == TipoNo.PIVO_HORARIO || noAtual.tipo == TipoNo.PIVO_ANTI_HORARIO
                return@atualizarEstado if (ehGiro) girarNoLocal(atual) else atual
            }

            if (noAtual.face == noDestino.face) {
                val dx = noDestino.x - noAtual.x
                val dy = noDestino.y - noAtual.y
                val direcao = Direcao.entries.find { it.dx == dx && it.dy == dy }

                when {
                    direcao != null -> mover(atual, direcao)
                    noAtual.tipo == TipoNo.PORTAL && noDestino.tipo == TipoNo.PORTAL ->
                        atravessarPortal(atual, noDestinoId)
                    else -> atual.copy(
                        mensagemFeedback = "Toque em uma casa vizinha para andar até lá."
                    )
                }
            } else {
                atravessarPortal(atual, noDestinoId)
            }
        }
    }

    fun aoDesfazer() {
        _estadoJogo.update { atual ->
            atual?.let { desfazer(it) }
        }
    }

    fun aoReiniciar() {
        _estadoJogo.update { atual ->
            atual?.let { EstadoJogo.iniciar(it.labirinto) }
        }
    }

    fun aoSelecionarLabirinto(labirintoId: String, forcarReinicio: Boolean = false) {
        val escolhido = _labirintos.value.find { it.id == labirintoId } ?: return
        val atual = _estadoJogo.value
        if (forcarReinicio || atual == null || atual.labirinto.id != labirintoId) {
            _estadoJogo.value = EstadoJogo.iniciar(escolhido)
        }
    }

    /**
     * Apaga todos os registros de conclusão no Room (Requisito R6).
     */
    fun aoZerarProgresso() {
        viewModelScope.launch {
            progressoRepo.zerarTudo()
        }
    }

    // --- Regras de desbloqueio por nível e ordem (Requisito R1) ---

    fun nivelLiberado(dificuldade: String, idsConcluidos: Set<String>): Boolean {
        return when (dificuldade.uppercase()) {
            "INICIANTE" -> true
            "INTERMEDIARIO" -> todosDoNivelConcluidos("INICIANTE", idsConcluidos)
            "AVANCADO" -> todosDoNivelConcluidos("INTERMEDIARIO", idsConcluidos)
            else -> true
        }
    }

    fun regraDesbloqueioNivel(dificuldade: String): String? {
        return when (dificuldade.uppercase()) {
            "INTERMEDIARIO" -> "Conclua todas as fases do nível Iniciante para liberar."
            "AVANCADO" -> "Conclua todas as fases do nível Intermediário para liberar."
            else -> null
        }
    }

    fun labirintoLiberado(labirinto: Labirinto, idsConcluidos: Set<String>): Boolean {
        if (!nivelLiberado(labirinto.dificuldade, idsConcluidos)) return false
        val doNivel = _labirintos.value.filter {
            it.dificuldade.equals(labirinto.dificuldade, ignoreCase = true)
        }
        val indice = doNivel.indexOfFirst { it.id == labirinto.id }
        if (indice <= 0) return true
        val anterior = doNivel[indice - 1]
        return anterior.id in idsConcluidos
    }

    fun proximoLabirintoId(atualId: String): String? {
        val lista = _labirintos.value
        val indice = lista.indexOfFirst { it.id == atualId }
        if (indice == -1 || indice + 1 >= lista.size) return null
        return lista[indice + 1].id
    }

    private fun todosDoNivelConcluidos(dificuldade: String, idsConcluidos: Set<String>): Boolean {
        val doNivel = _labirintos.value.filter {
            it.dificuldade.equals(dificuldade, ignoreCase = true)
        }
        return doNivel.isNotEmpty() && doNivel.all { it.id in idsConcluidos }
    }
}

class JogoViewModelFactory(
    private val repositorio: RepositorioLabirintos,
    private val progressoRepo: ProgressoRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JogoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return JogoViewModel(repositorio, progressoRepo) as T
        }
        throw IllegalArgumentException("ViewModel desconhecido: ${modelClass.name}")
    }
}