package br.univali.cubaologic.data

import kotlinx.coroutines.flow.Flow

class ProgressoRepository(
    private val dao: ProgressoDao
) {
    val progresso: Flow<List<ProgressoFase>> = dao.listarTodos()

    suspend fun registrarConclusao(labirintoId: String, passos: Int) {
        val existente = dao.buscarPorId(labirintoId)
        val melhor = if (existente != null) {
            minOf(existente.menorPassos, passos)
        } else {
            passos
        }
        dao.salvar(
            ProgressoFase(
                labirintoId = labirintoId,
                menorPassos = melhor
            )
        )
    }

    suspend fun zerarTudo() {
        dao.apagarTudo()
    }
}