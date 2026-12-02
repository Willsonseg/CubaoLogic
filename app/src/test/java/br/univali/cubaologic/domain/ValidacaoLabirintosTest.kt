package br.univali.cubaologic.domain

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.ArrayDeque
import kotlin.math.abs

class ValidacaoLabirintosTest {

    // DTOs locais espelhando o formato JSON da pasta assets/labirintos/
    private data class JsonLabirinto(
        val id: String,
        val titulo: String,
        val dificuldade: String,
        val ordem: Int,
        val tamanhoGrade: Int,
        val estadoInicial: JsonEstadoInicial,
        val nos: List<JsonNo>,
        val arestas: List<JsonAresta>
    )

    private data class JsonEstadoInicial(
        val noId: String,
        val orientacao: String,
        val cor: String
    )

    private data class JsonNo(
        val id: String,
        val face: String,
        val x: Int,
        val y: Int,
        val tipo: String,
        val novaCor: String? = null,
        val portalSimbolo: String? = null,
        val orientacaoSaidaExigida: String? = null
    )

    private data class JsonAresta(
        val de: String,
        val para: String,
        val orientacaoExigida: String? = null,
        val corExigida: String? = null
    )

    private data class EstadoBfs(
        val noId: String,
        val orientacao: String,
        val cor: String
    )

    private fun carregarTodosOsJsons(): List<JsonLabirinto> {
        val pasta = listOf(
            File("src/main/assets/labirintos"),
            File("app/src/main/assets/labirintos")
        ).firstOrNull { it.exists() && it.isDirectory }

        assertNotNull(
            "Pasta assets/labirintos não encontrada a partir de ${File(".").absolutePath}",
            pasta
        )

        val arquivos = pasta!!.listFiles { f -> f.extension == "json" }
            ?.sortedBy { it.name }
            ?: emptyList()

        val gson = Gson()
        return arquivos.map { arquivo ->
            gson.fromJson(arquivo.readText(), JsonLabirinto::class.java)
        }
    }

    private fun girarHorario(orientacao: String): String = when (orientacao) {
        "NORTE" -> "LESTE"
        "LESTE" -> "SUL"
        "SUL" -> "OESTE"
        "OESTE" -> "NORTE"
        else -> error("Orientação inválida: $orientacao")
    }

    private fun menorCaminhoBfs(lab: JsonLabirinto): Int? {
        val nosPorId = lab.nos.associateBy { it.id }
        val inicio = EstadoBfs(
            noId = lab.estadoInicial.noId,
            orientacao = lab.estadoInicial.orientacao,
            cor = lab.estadoInicial.cor
        )

        val fila = ArrayDeque<Pair<EstadoBfs, Int>>()
        val visitados = mutableSetOf<EstadoBfs>()

        fila.add(inicio to 0)
        visitados.add(inicio)

        while (fila.isNotEmpty()) {
            val (atual, passos) = fila.removeFirst()
            val noAtual = nosPorId[atual.noId] ?: continue

            // 1. Tenta andar por todas as arestas ligadas ao nó atual
            val arestasConectadas = lab.arestas.filter {
                it.de == atual.noId || it.para == atual.noId
            }

            for (aresta in arestasConectadas) {
                if (aresta.orientacaoExigida != null && aresta.orientacaoExigida != atual.orientacao) {
                    continue
                }
                if (aresta.corExigida != null && aresta.corExigida != atual.cor) {
                    continue
                }

                val destinoId = if (aresta.de == atual.noId) aresta.para else aresta.de
                val noDestino = nosPorId[destinoId] ?: continue

                val novaOrientacao = atual.orientacao
                var novaCor = atual.cor

                when (noDestino.tipo) {
                    "TROCA_COR" -> novaCor = noDestino.novaCor ?: novaCor
                    "SAIDA" -> {
                        val exige = noDestino.orientacaoSaidaExigida
                        if (exige == null || exige == novaOrientacao) {
                            return passos + 1
                        }
                    }
                }

                val proximo = EstadoBfs(destinoId, novaOrientacao, novaCor)
                if (visitados.add(proximo)) {
                    fila.add(proximo to (passos + 1))
                }
            }

            // 2. Se estiver sobre um portal, tenta saltar para o par com o mesmo símbolo
            if (noAtual.tipo == "PORTAL" && noAtual.portalSimbolo != null) {
                val portaisDestino = lab.nos.filter {
                    it.tipo == "PORTAL" &&
                            it.id != noAtual.id &&
                            it.portalSimbolo == noAtual.portalSimbolo
                }
                for (portal in portaisDestino) {
                    val proximo = EstadoBfs(portal.id, atual.orientacao, atual.cor)
                    if (visitados.add(proximo)) {
                        fila.add(proximo to (passos + 1))
                    }
                }
            }

            // 3. Se estiver sobre uma casa de Giro, pode girar a direção em 90° no lugar
            if (noAtual.tipo == "PIVO_HORARIO" || noAtual.tipo == "PIVO_ANTI_HORARIO") {
                val proximo = EstadoBfs(atual.noId, girarHorario(atual.orientacao), atual.cor)
                if (visitados.add(proximo)) {
                    fila.add(proximo to (passos + 1))
                }
            }
        }

        return null
    }

    @Test
    fun `1 - existem 12 labirintos distribuidos igualmente nos 3 niveis`() {
        val labirintos = carregarTodosOsJsons()

        assertTrue("Esperado pelo menos 12 fases, encontrado ${labirintos.size}", labirintos.size >= 12)
        assertEquals("IDs duplicados encontrados", labirintos.size, labirintos.map { it.id }.distinct().size)

        val porNivel = labirintos.groupBy { it.dificuldade.uppercase() }
        assertTrue("Faltam fases no INICIANTE", (porNivel["INICIANTE"]?.size ?: 0) >= 4)
        assertTrue("Faltam fases no INTERMEDIARIO", (porNivel["INTERMEDIARIO"]?.size ?: 0) >= 4)
        assertTrue("Faltam fases no AVANCADO", (porNivel["AVANCADO"]?.size ?: 0) >= 4)
    }

    @Test
    fun `2 - estrutura de nos, arestas e portais e valida em todas as fases`() {
        val labirintos = carregarTodosOsJsons()

        for (lab in labirintos) {
            val nosPorId = lab.nos.associateBy { it.id }

            assertEquals("Nós com ID duplicado em ${lab.id}", lab.nos.size, nosPorId.size)
            assertTrue("Nó inicial inválido em ${lab.id}", lab.estadoInicial.noId in nosPorId)
            assertTrue("Fase ${lab.id} não possui nó SAIDA", lab.nos.any { it.tipo == "SAIDA" })

            // Confere coordenadas dentro da grade e sem sobreposição na mesma face
            val posicoes = mutableSetOf<Triple<String, Int, Int>>()
            for (no in lab.nos) {
                assertTrue(
                    "Coordenada fora da grade em ${lab.id}/${no.id}",
                    no.x in 0 until lab.tamanhoGrade && no.y in 0 until lab.tamanhoGrade
                )
                assertTrue(
                    "Dois nós na mesma posição em ${lab.id}/${no.id}",
                    posicoes.add(Triple(no.face, no.x, no.y))
                )
                if (no.tipo == "TROCA_COR") {
                    assertNotNull("TROCA_COR sem novaCor em ${lab.id}/${no.id}", no.novaCor)
                }
                if (no.tipo == "PORTAL") {
                    assertNotNull("PORTAL sem símbolo em ${lab.id}/${no.id}", no.portalSimbolo)
                    val temPar = lab.nos.any {
                        it.tipo == "PORTAL" && it.id != no.id && it.portalSimbolo == no.portalSimbolo
                    }
                    assertTrue("Portal ${no.portalSimbolo} sem par em ${lab.id}", temPar)
                }
            }

            // Confere que toda aresta liga nós existentes, na mesma face e vizinhos ortogonais
            for (aresta in lab.arestas) {
                val n1 = nosPorId[aresta.de]
                val n2 = nosPorId[aresta.para]
                assertNotNull("Aresta aponta para nó inexistente '${aresta.de}' em ${lab.id}", n1)
                assertNotNull("Aresta aponta para nó inexistente '${aresta.para}' em ${lab.id}", n2)
                assertEquals("Aresta cruza faces sem portal em ${lab.id}", n1!!.face, n2!!.face)

                val dist = abs(n1.x - n2.x) + abs(n1.y - n2.y)
                assertEquals("Aresta não ortogonal (${aresta.de}-${aresta.para}) em ${lab.id}", 1, dist)
            }
        }
    }

    @Test
    fun `3 - todos os 12 labirintos possuem solucao valida (BFS)`() {
        val labirintos = carregarTodosOsJsons()

        for (lab in labirintos) {
            val passosMinimos = menorCaminhoBfs(lab)
            assertNotNull("O labirinto '${lab.id}' (${lab.titulo}) NÃO tem solução!", passosMinimos)
            println("OK -> ${lab.id} (${lab.titulo}): solução ótima em $passosMinimos passos")
        }
    }
}