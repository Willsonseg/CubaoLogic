package br.univali.cubaologic.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progresso")
data class ProgressoFase(
    @PrimaryKey
    val labirintoId: String,
    val menorPassos: Int,
    val concluidoEm: Long = System.currentTimeMillis()
)