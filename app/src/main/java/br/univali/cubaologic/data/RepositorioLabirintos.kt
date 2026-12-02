package br.univali.cubaologic.data

import android.content.Context
import br.univali.cubaologic.domain.Aresta
import br.univali.cubaologic.domain.CorCaminho
import br.univali.cubaologic.domain.Direcao
import br.univali.cubaologic.domain.FaceCubo
import br.univali.cubaologic.domain.Labirinto
import br.univali.cubaologic.domain.NoLabirinto
import br.univali.cubaologic.domain.TipoNo
import com.google.gson.Gson

/**
 * Classes espelho do JSON (DTOs).
 * Mantemos separadas do pacote domain para que o motor de regras
 * não dependa da biblioteca Gson.
 */
private data class LabirintoJson(
    val id: String,
    val titulo: String,
    val dificuldade: String,
    val ordem: Int,
    val tamanhoGrade: Int,
    val estadoInicial: EstadoInicialJson,
    val nos: List<NoJson>,
    val arestas: List<ArestaJson>
)

private data class EstadoInicialJson(
    val noId: String,
    val orientacao: String,
    val cor: String
)

private data class NoJson(
    val id: String,
    val face: String,
    val x: Int,
    val y: Int,
    val tipo: String? = null,
    val novaCor: String? = null,
    val portalSimbolo: String? = null,
    val orientacaoSaidaExigida: String? = null
)

private data class ArestaJson(
    val de: String,
    val para: String,
    val orientacaoExigida: String? = null,
    val corExigida: String? = null
)

class RepositorioLabirintos(private val context: Context) {

    private val gson = Gson()

    /**
     * Lê automaticamente todos os arquivos .json dentro de assets/labirintos/
     * e ordena por dificuldade e número da fase.
     */
    fun carregarTodos(): List<Labirinto> {
        val arquivos = context.assets.list("labirintos")
            ?.filter { it.endsWith(".json") }
            ?: emptyList()

        return arquivos
            .map { nomeArquivo -> carregarPorArquivo(nomeArquivo) }
            .sortedWith(compareBy({ pesoDificuldade(it.dificuldade) }, { it.ordem }))
    }

    fun carregarPorArquivo(nomeArquivo: String): Labirinto {
        val jsonTexto = context.assets
            .open("labirintos/$nomeArquivo")
            .bufferedReader()
            .use { it.readText() }

        return converterJsonParaLabirinto(jsonTexto)
    }

    private fun converterJsonParaLabirinto(jsonTexto: String): Labirinto {
        val dto = gson.fromJson(jsonTexto, LabirintoJson::class.java)

        return Labirinto(
            id = dto.id,
            titulo = dto.titulo,
            dificuldade = dto.dificuldade,
            ordem = dto.ordem,
            tamanhoGrade = dto.tamanhoGrade,
            noInicialId = dto.estadoInicial.noId,
            orientacaoInicial = Direcao.valueOf(dto.estadoInicial.orientacao),
            corInicial = CorCaminho.valueOf(dto.estadoInicial.cor),
            nos = dto.nos.map { no ->
                NoLabirinto(
                    id = no.id,
                    face = FaceCubo.valueOf(no.face),
                    x = no.x,
                    y = no.y,
                    tipo = no.tipo?.let { TipoNo.valueOf(it) } ?: TipoNo.COMUM,
                    novaCor = no.novaCor?.let { CorCaminho.valueOf(it) },
                    portalSimbolo = no.portalSimbolo,
                    orientacaoSaidaExigida = no.orientacaoSaidaExigida?.let { Direcao.valueOf(it) }
                )
            },
            arestas = dto.arestas.map { aresta ->
                Aresta(
                    de = aresta.de,
                    para = aresta.para,
                    orientacaoExigida = aresta.orientacaoExigida?.let { Direcao.valueOf(it) },
                    corExigida = aresta.corExigida?.let { CorCaminho.valueOf(it) }
                )
            }
        )
    }

    private fun pesoDificuldade(dificuldade: String): Int = when (dificuldade.uppercase()) {
        "INICIANTE" -> 1
        "INTERMEDIARIO" -> 2
        "AVANCADO" -> 3
        else -> 99
    }
}