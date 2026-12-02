package br.univali.cubaologic.domain

fun mover(estado: EstadoJogo, direcao: Direcao): EstadoJogo {
    if (estado.concluido) return estado

    val noAtual = estado.labirinto.nos.find { it.id == estado.noAtualId }
        ?: return estado

    val destinoX = noAtual.x + direcao.dx
    val destinoY = noAtual.y + direcao.dy

    val noDestino = estado.labirinto.nos.find {
        it.face == noAtual.face && it.x == destinoX && it.y == destinoY
    } ?: return estado.copy(
        mensagemFeedback = "Não existe caminho nessa direção."
    )

    val aresta = estado.labirinto.arestas.find {
        (it.de == noAtual.id && it.para == noDestino.id) ||
                (it.de == noDestino.id && it.para == noAtual.id)
    } ?: return estado.copy(
        mensagemFeedback = "Há uma parede bloqueando esta passagem."
    )

    // Condição 1: Trava de Gravidade (R3b + R4)
    if (aresta.orientacaoExigida != null && aresta.orientacaoExigida != estado.orientacaoAtual) {
        return estado.copy(
            mensagemFeedback = "Trava de gravidade fechada: esta passagem abre quando a gravidade aponta para ${aresta.orientacaoExigida.rotulo}."
        )
    }

    // Condição 2: Caminho Colorido (R3b)
    if (aresta.corExigida != null && aresta.corExigida != estado.corAtual) {
        return estado.copy(
            mensagemFeedback = "Caminho bloqueado: exige a cor ${aresta.corExigida.rotulo} (${aresta.corExigida.simbolo}), mas você está ${estado.corAtual.rotulo}."
        )
    }
    val novaOrientacao = estado.orientacaoAtual
    val novaCor = if (noDestino.tipo == TipoNo.TROCA_COR && noDestino.novaCor != null) {
        noDestino.novaCor
    } else {
        estado.corAtual
    }

    // Verifica condição de saída (incluindo saída com orientação exigida nos níveis difíceis)
    var chegouNaSaida = false
    var feedback: String? = null

    if (noDestino.tipo == TipoNo.SAIDA) {
        val exigida = noDestino.orientacaoSaidaExigida
        if (exigida == null || novaOrientacao == exigida) {
            chegouNaSaida = true
        } else {
            feedback = "A saída só ativa quando a gravidade aponta para ${exigida.rotulo}."
        }
    }

    val novoPasso = PassoHistorico(
        noId = noDestino.id,
        orientacao = novaOrientacao,
        cor = novaCor
    )

    return estado.copy(
        noAtualId = noDestino.id,
        orientacaoAtual = novaOrientacao,
        corAtual = novaCor,
        rastro = estado.rastro + novoPasso,
        mensagemFeedback = feedback,
        concluido = chegouNaSaida
    )
}

fun atravessarPortal(estado: EstadoJogo, destinoNoId: String): EstadoJogo {
    if (estado.concluido) return estado

    val noAtual = estado.labirinto.nos.find { it.id == estado.noAtualId }
        ?: return estado

    if (noAtual.tipo != TipoNo.PORTAL) {
        return estado.copy(
            mensagemFeedback = "Você precisa estar sobre um portal para mudar de face."
        )
    }

    val noDestino = estado.labirinto.nos.find { it.id == destinoNoId }
        ?: return estado

    if (noDestino.id == noAtual.id ||
        noDestino.tipo != TipoNo.PORTAL ||
        noDestino.portalSimbolo != noAtual.portalSimbolo
    ) {
        return estado.copy(
            mensagemFeedback = "Você está no portal ${noAtual.portalSimbolo}. Gire o cubo e toque no outro portal ${noAtual.portalSimbolo} para atravessar."
        )
    }

    // Mantém a orientação de gravidade e a cor exatamente como estavam
    val novoPasso = PassoHistorico(
        noId = noDestino.id,
        orientacao = estado.orientacaoAtual,
        cor = estado.corAtual
    )

    return estado.copy(
        noAtualId = noDestino.id,
        rastro = estado.rastro + novoPasso,
        mensagemFeedback = null
    )
}

fun desfazer(estado: EstadoJogo): EstadoJogo {
    if (estado.rastro.size <= 1) return estado

    val novoRastro = estado.rastro.dropLast(1)
    val passoAnterior = novoRastro.last()

    return estado.copy(
        noAtualId = passoAnterior.noId,
        orientacaoAtual = passoAnterior.orientacao,
        corAtual = passoAnterior.cor,
        rastro = novoRastro,
        mensagemFeedback = null,
        concluido = false
    )
}
fun direcoesComPassagem(estado: EstadoJogo): Set<Direcao> {
    val noAtual = estado.labirinto.nos.find { it.id == estado.noAtualId }
        ?: return emptySet()

    return Direcao.entries.filter { direcao ->
        val destinoX = noAtual.x + direcao.dx
        val destinoY = noAtual.y + direcao.dy

        val noDestino = estado.labirinto.nos.find {
            it.face == noAtual.face && it.x == destinoX && it.y == destinoY
        } ?: return@filter false

        estado.labirinto.arestas.any {
            (it.de == noAtual.id && it.para == noDestino.id) ||
                    (it.de == noDestino.id && it.para == noAtual.id)
        }
    }.toSet()
}
fun girarNoLocal(estado: EstadoJogo): EstadoJogo {
    if (estado.concluido) return estado
    val noAtual = estado.labirinto.nos.find { it.id == estado.noAtualId } ?: return estado

    val ehCasaDeGiro = noAtual.tipo == TipoNo.PIVO_HORARIO || noAtual.tipo == TipoNo.PIVO_ANTI_HORARIO
    if (!ehCasaDeGiro) {
        return estado.copy(
            mensagemFeedback = "Você precisa estar em uma casa de Giro para mudar a direção."
        )
    }

    val novaOrientacao = when (estado.orientacaoAtual) {
        Direcao.NORTE -> Direcao.LESTE
        Direcao.LESTE -> Direcao.SUL
        Direcao.SUL -> Direcao.OESTE
        Direcao.OESTE -> Direcao.NORTE
    }

    return estado.copy(
        orientacaoAtual = novaOrientacao,
        mensagemFeedback = null
    )
}