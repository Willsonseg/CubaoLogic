package br.univali.cubaologic.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressoDao {

    @Query("SELECT * FROM progresso")
    fun listarTodos(): Flow<List<ProgressoFase>>

    @Query("SELECT * FROM progresso WHERE labirintoId = :id")
    suspend fun buscarPorId(id: String): ProgressoFase?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(progresso: ProgressoFase)

    @Query("DELETE FROM progresso")
    suspend fun apagarTudo()
}