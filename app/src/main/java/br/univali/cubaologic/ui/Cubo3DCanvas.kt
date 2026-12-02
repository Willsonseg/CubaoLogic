package br.univali.cubaologic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import br.univali.cubaologic.domain.CorCaminho
import br.univali.cubaologic.domain.Direcao
import br.univali.cubaologic.domain.EstadoJogo
import br.univali.cubaologic.domain.FaceCubo
import br.univali.cubaologic.domain.TipoNo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

// --- Estruturas matemáticas 3D para o Cubo ---

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
}

class MatrizRotacao3D(val m: FloatArray) {
    fun aplicar(v: Vec3): Vec3 = Vec3(
        x = m[0] * v.x + m[1] * v.y + m[2] * v.z,
        y = m[3] * v.x + m[4] * v.y + m[5] * v.z,
        z = m[6] * v.x + m[7] * v.y + m[8] * v.z
    )

    fun multiplicar(o: MatrizRotacao3D): MatrizRotacao3D {
        val r = FloatArray(9)
        for (linha in 0..2) {
            for (col in 0..2) {
                r[linha * 3 + col] =
                    m[linha * 3 + 0] * o.m[0 * 3 + col] +
                            m[linha * 3 + 1] * o.m[1 * 3 + col] +
                            m[linha * 3 + 2] * o.m[2 * 3 + col]
            }
        }
        return MatrizRotacao3D(r)
    }

    companion object {
        fun rotacaoX(rad: Float): MatrizRotacao3D {
            val c = cos(rad)
            val s = sin(rad)
            return MatrizRotacao3D(
                floatArrayOf(
                    1f, 0f, 0f,
                    0f, c, s,
                    0f, -s, c
                )
            )
        }

        fun rotacaoY(rad: Float): MatrizRotacao3D {
            val c = cos(rad)
            val s = sin(rad)
            return MatrizRotacao3D(
                floatArrayOf(
                    c, 0f, s,
                    0f, 1f, 0f,
                    -s, 0f, c
                )
            )
        }
    }
}

data class AngulosCamera(
    val yaw: Float = -0.22f,
    val pitch: Float = 0.20f
) {
    fun paraMatriz(): MatrizRotacao3D {
        return MatrizRotacao3D.rotacaoX(pitch)
            .multiplicar(MatrizRotacao3D.rotacaoY(yaw))
    }

    companion object {
        val LIMITE_PITCH = (PI / 2.0).toFloat()

        fun focarFace(face: FaceCubo): AngulosCamera {
            val meioPi = (PI / 2.0).toFloat()
            val pi = PI.toFloat()
            return when (face) {
                FaceCubo.FRENTE -> AngulosCamera(yaw = -0.22f, pitch = 0.20f)
                FaceCubo.DIREITA -> AngulosCamera(yaw = -meioPi - 0.22f, pitch = 0.20f)
                FaceCubo.TRAS -> AngulosCamera(yaw = pi - 0.22f, pitch = 0.20f)
                FaceCubo.ESQUERDA -> AngulosCamera(yaw = meioPi - 0.22f, pitch = 0.20f)
                FaceCubo.CIMA -> AngulosCamera(yaw = -0.22f, pitch = meioPi - 0.16f)
                FaceCubo.BAIXO -> AngulosCamera(yaw = -0.22f, pitch = -meioPi + 0.16f)
            }
        }
    }
}

private data class DefinicaoFace(
    val face: FaceCubo,
    val rotulo: String,
    val centro: Vec3,
    val eixoDireita: Vec3,
    val eixoBaixo: Vec3,
    val normal: Vec3,
    val corFundo: Color
)

private val FACES_CUBO = listOf(
    DefinicaoFace(FaceCubo.FRENTE, "FRENTE", Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, 1f), Color(0xFF1E293B)),
    DefinicaoFace(FaceCubo.DIREITA, "DIREITA", Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Color(0xFF243047)),
    DefinicaoFace(FaceCubo.TRAS, "TRÁS", Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, -1f), Color(0xFF1B2436)),
    DefinicaoFace(FaceCubo.ESQUERDA, "ESQUERDA", Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f), Vec3(-1f, 0f, 0f), Color(0xFF222C42)),
    DefinicaoFace(FaceCubo.CIMA, "CIMA", Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, -1f, 0f), Color(0xFF28354D)),
    DefinicaoFace(FaceCubo.BAIXO, "BAIXO", Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), Color(0xFF172030))
)

private const val DISTANCIA_CAMERA = 4.5f

private fun projetar(pontoRotacionado: Vec3, largura: Float, altura: Float): Offset {
    val focal = min(largura, altura) * 1.15f
    val escala = focal / (DISTANCIA_CAMERA - pontoRotacionado.z)
    return Offset(
        x = largura / 2f + pontoRotacionado.x * escala,
        y = altura / 2f + pontoRotacionado.y * escala
    )
}

private fun pontoNaFace(def: DefinicaoFace, u: Float, v: Float): Vec3 =
    def.centro + def.eixoDireita * u + def.eixoBaixo * v

private fun coordGrade(indice: Int, tamanhoGrade: Int): Float {
    if (tamanhoGrade <= 1) return 0f
    val margem = if (tamanhoGrade >= 4) 0.67f else 0.60f
    val passo = (margem * 2f) / (tamanhoGrade - 1)
    return -margem + indice * passo
}

/**
 * Desenha uma seta vetorial nítida e perfeitamente centralizada no ponto informado,
 * evitando desalinhamento de fontes Unicode em tamanhos pequenos.
 */
private fun DrawScope.desenharSeta(
    centro: Offset,
    direcao: Direcao,
    tamanho: Float,
    cor: Color,
    larguraTraco: Float = 3.2f
) {
    val dx = direcao.dx.toFloat()
    val dy = direcao.dy.toFloat()
    val inicio = Offset(centro.x - dx * tamanho, centro.y - dy * tamanho)
    val ponta = Offset(centro.x + dx * tamanho, centro.y + dy * tamanho)

    drawLine(
        color = cor,
        start = inicio,
        end = ponta,
        strokeWidth = larguraTraco,
        cap = StrokeCap.Round
    )

    val asa = tamanho * 0.85f
    val perpX = -dy
    val perpY = dx
    val asa1 = Offset(
        ponta.x - dx * asa + perpX * asa * 0.78f,
        ponta.y - dy * asa + perpY * asa * 0.78f
    )
    val asa2 = Offset(
        ponta.x - dx * asa - perpX * asa * 0.78f,
        ponta.y - dy * asa - perpY * asa * 0.78f
    )

    drawLine(color = cor, start = ponta, end = asa1, strokeWidth = larguraTraco, cap = StrokeCap.Round)
    drawLine(color = cor, start = ponta, end = asa2, strokeWidth = larguraTraco, cap = StrokeCap.Round)
}

fun corParaCompose(cor: CorCaminho): Color = when (cor) {
    CorCaminho.NEUTRA -> Color(0xFFE2E8F0)
    CorCaminho.AZUL -> Color(0xFF38BDF8)
    CorCaminho.VERMELHA -> Color(0xFFF87171)
    CorCaminho.AMARELA -> Color(0xFFFACC15)
}

fun setaDirecao(direcao: Direcao): String = when (direcao) {
    Direcao.NORTE -> "↑"
    Direcao.LESTE -> "→"
    Direcao.SUL -> "↓"
    Direcao.OESTE -> "←"
}

@Composable
fun Cubo3DInterativo(
    estado: EstadoJogo,
    angulosCamera: AngulosCamera,
    aoGirarCamera: (AngulosCamera) -> Unit,
    aoTocarNo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var tamanhoCanvas by remember { mutableStateOf(IntSize.Zero) }

    val estadoAtual by rememberUpdatedState(estado)
    val angulosAtuais by rememberUpdatedState(angulosCamera)
    val callbackGirar by rememberUpdatedState(aoGirarCamera)
    val callbackTocarNo by rememberUpdatedState(aoTocarNo)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { tamanhoCanvas = it }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val menorLado = min(tamanhoCanvas.width, tamanhoCanvas.height)
                        .coerceAtLeast(1)
                        .toFloat()

                    val fator = 3.2f / menorLado

                    val novoYaw = angulosAtuais.yaw + dragAmount.x * fator
                    val novoPitch = (angulosAtuais.pitch + dragAmount.y * fator)
                        .coerceIn(-AngulosCamera.LIMITE_PITCH, AngulosCamera.LIMITE_PITCH)

                    callbackGirar(AngulosCamera(yaw = novoYaw, pitch = novoPitch))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { toque ->
                    if (tamanhoCanvas.width == 0 || tamanhoCanvas.height == 0) return@detectTapGestures
                    val w = tamanhoCanvas.width.toFloat()
                    val h = tamanhoCanvas.height.toFloat()
                    val matrizAtual = angulosAtuais.paraMatriz()
                    val posCamera = Vec3(0f, 0f, DISTANCIA_CAMERA)

                    var noMaisProximoId: String? = null
                    val fatorRaioToque = if (estadoAtual.labirinto.tamanhoGrade >= 4) 0.068f else 0.085f
                    var menorDistancia = (min(w, h) * fatorRaioToque).coerceAtLeast(42f)

                    val facesVisiveis = FACES_CUBO.filter { def ->
                        val centroRot = matrizAtual.aplicar(def.centro)
                        val normalRot = matrizAtual.aplicar(def.normal)
                        normalRot.dot(posCamera - centroRot) > 0f
                    }

                    for (def in facesVisiveis) {
                        val nosDaFace = estadoAtual.labirinto.nos.filter { it.face == def.face }
                        for (no in nosDaFace) {
                            val u = coordGrade(no.x, estadoAtual.labirinto.tamanhoGrade)
                            val v = coordGrade(no.y, estadoAtual.labirinto.tamanhoGrade)
                            val posTela = projetar(
                                matrizAtual.aplicar(pontoNaFace(def, u, v)),
                                w,
                                h
                            )
                            val dist = hypot(toque.x - posTela.x, toque.y - posTela.y)
                            if (dist < menorDistancia) {
                                menorDistancia = dist
                                noMaisProximoId = no.id
                            }
                        }
                    }

                    if (noMaisProximoId != null) {
                        callbackTocarNo(noMaisProximoId)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val menorLado = min(w, h)
        val grade = estado.labirinto.tamanhoGrade

        // Ajusta o tamanho visual dos elementos para caber com folga em 3x3 e 4x4
        val raioNo = if (grade >= 4) {
            (menorLado * 0.028f).coerceIn(15f, 22f)
        } else {
            (menorLado * 0.038f).coerceIn(19f, 28f)
        }
        val raioPlaquinha = if (grade >= 4) {
            (menorLado * 0.021f).coerceIn(12f, 16f)
        } else {
            (menorLado * 0.026f).coerceIn(15f, 20f)
        }
        val larguraAresta = if (grade >= 4) 8f else 10f

        val matrizRotacao = angulosCamera.paraMatriz()
        val posCamera = Vec3(0f, 0f, DISTANCIA_CAMERA)
        val nosPorId = estado.labirinto.nos.associateBy { it.id }
        val noAtual = nosPorId[estado.noAtualId]

        val facesVisiveis = FACES_CUBO
            .map { def -> def to matrizRotacao.aplicar(def.centro) }
            .filter { (def, centroRot) ->
                val normalRot = matrizRotacao.aplicar(def.normal)
                normalRot.dot(posCamera - centroRot) > 0f
            }
            .sortedBy { it.second.z }

        for ((def, _) in facesVisiveis) {
            // CAMADA 1: Quadrado da face + rótulo de orientação no topo
            val cantos = listOf(
                pontoNaFace(def, -1f, -1f),
                pontoNaFace(def, 1f, -1f),
                pontoNaFace(def, 1f, 1f),
                pontoNaFace(def, -1f, 1f)
            ).map { projetar(matrizRotacao.aplicar(it), w, h) }

            val caminhoFace = Path().apply {
                moveTo(cantos[0].x, cantos[0].y)
                lineTo(cantos[1].x, cantos[1].y)
                lineTo(cantos[2].x, cantos[2].y)
                lineTo(cantos[3].x, cantos[3].y)
                close()
            }

            val intensidadeLuz = (matrizRotacao.aplicar(def.normal).z.coerceIn(0f, 1f) * 0.25f)
            val corIluminada = Color(
                red = (def.corFundo.red + intensidadeLuz * 0.4f).coerceAtMost(1f),
                green = (def.corFundo.green + intensidadeLuz * 0.4f).coerceAtMost(1f),
                blue = (def.corFundo.blue + intensidadeLuz * 0.5f).coerceAtMost(1f),
                alpha = 1f
            )

            drawPath(caminhoFace, color = corIluminada)
            drawPath(caminhoFace, color = Color(0xFF475569), style = Stroke(width = 3f))

            val normalZ = matrizRotacao.aplicar(def.normal).z
            if (normalZ > 0.45f) {
                val posRotulo = projetar(matrizRotacao.aplicar(pontoNaFace(def, 0f, -0.89f)), w, h)
                val rotuloMedido = textMeasurer.measure(
                    text = "N • ${def.rotulo}",
                    style = TextStyle(color = Color(0xFFCBD5E1), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                // Seta vetorial de Norte à esquerda do nome da face
                val centroSetaNorte = Offset(
                    x = posRotulo.x - rotuloMedido.size.width / 2f - 12f,
                    y = posRotulo.y
                )
                desenharSeta(
                    centro = centroSetaNorte,
                    direcao = Direcao.NORTE,
                    tamanho = 6.5f,
                    cor = Color(0xFF38BDF8),
                    larguraTraco = 2.6f
                )
                drawText(
                    textLayoutResult = rotuloMedido,
                    topLeft = Offset(posRotulo.x - rotuloMedido.size.width / 2f + 4f, posRotulo.y - rotuloMedido.size.height / 2f)
                )
            }

            val nosDaFace = estado.labirinto.nos.filter { it.face == def.face }
            val posicoesNos = nosDaFace.associate { no ->
                val u = coordGrade(no.x, grade)
                val v = coordGrade(no.y, grade)
                no.id to projetar(matrizRotacao.aplicar(pontoNaFace(def, u, v)), w, h)
            }

            // CAMADA 2: Linhas das passagens (arestas)
            for (aresta in estado.labirinto.arestas) {
                val p1 = posicoesNos[aresta.de] ?: continue
                val p2 = posicoesNos[aresta.para] ?: continue

                val bloqueadaOrientacao =
                    aresta.orientacaoExigida != null && aresta.orientacaoExigida != estado.orientacaoAtual
                val bloqueadaCor =
                    aresta.corExigida != null && aresta.corExigida != estado.corAtual

                val corLinha = when {
                    aresta.corExigida != null -> corParaCompose(aresta.corExigida)
                    bloqueadaOrientacao -> Color(0xFFEF4444)
                    aresta.orientacaoExigida != null -> Color(0xFF4ADE80)
                    else -> Color(0xFF64748B)
                }

                drawLine(
                    color = corLinha.copy(alpha = if (bloqueadaOrientacao || bloqueadaCor) 0.50f else 0.95f),
                    start = p1,
                    end = p2,
                    strokeWidth = larguraAresta,
                    cap = StrokeCap.Round
                )
            }

            // CAMADA 3: Rastro do percurso (desenhado ANTES das plaquinhas para nunca tampar os ícones)
            for (i in 0 until estado.rastro.size - 1) {
                val passoA = estado.rastro[i]
                val passoB = estado.rastro[i + 1]
                val pA = posicoesNos[passoA.noId] ?: continue
                val pB = posicoesNos[passoB.noId] ?: continue

                drawLine(
                    color = corParaCompose(passoA.cor),
                    start = pA,
                    end = pB,
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
            }

            // CAMADA 4: Plaquinhas de condição (gravidade e/ou cor) sempre por cima de arestas e rastro
            for (aresta in estado.labirinto.arestas) {
                val orientacaoReq = aresta.orientacaoExigida
                val corReq = aresta.corExigida
                if (orientacaoReq == null && corReq == null) continue

                val p1 = posicoesNos[aresta.de] ?: continue
                val p2 = posicoesNos[aresta.para] ?: continue
                val meio = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)

                val corSeta = when {
                    orientacaoReq == null -> Color.White
                    orientacaoReq == estado.orientacaoAtual -> Color(0xFF4ADE80)
                    else -> Color(0xFFF87171)
                }
                val corBorda = when {
                    corReq != null -> corParaCompose(corReq)
                    else -> corSeta
                }

                if (orientacaoReq != null && corReq != null) {
                    // Duas condições: desenha pílula larga com seta à esquerda e cor à direita
                    val larguraPilula = raioPlaquinha * 3.5f
                    val alturaPilula = raioPlaquinha * 2.0f
                    val topoEsq = Offset(meio.x - larguraPilula / 2f, meio.y - alturaPilula / 2f)
                    val canto = CornerRadius(alturaPilula / 2f, alturaPilula / 2f)

                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = topoEsq,
                        size = Size(larguraPilula, alturaPilula),
                        cornerRadius = canto
                    )
                    drawRoundRect(
                        color = corBorda,
                        topLeft = topoEsq,
                        size = Size(larguraPilula, alturaPilula),
                        cornerRadius = canto,
                        style = Stroke(width = 2.4f)
                    )

                    desenharSeta(
                        centro = Offset(meio.x - raioPlaquinha * 0.78f, meio.y),
                        direcao = orientacaoReq,
                        tamanho = raioPlaquinha * 0.45f,
                        cor = corSeta,
                        larguraTraco = 2.8f
                    )

                    val simboloCor = textMeasurer.measure(
                        text = corReq.simbolo,
                        style = TextStyle(
                            color = corParaCompose(corReq),
                            fontSize = if (grade >= 4) 11.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        textLayoutResult = simboloCor,
                        topLeft = Offset(
                            meio.x + raioPlaquinha * 0.75f - simboloCor.size.width / 2f,
                            meio.y - simboloCor.size.height / 2f
                        )
                    )
                } else {
                    // Condição única: círculo escuro com borda destacada
                    drawCircle(color = Color(0xFF0F172A), radius = raioPlaquinha, center = meio)
                    drawCircle(
                        color = corBorda,
                        radius = raioPlaquinha,
                        center = meio,
                        style = Stroke(width = 2.4f)
                    )

                    if (orientacaoReq != null) {
                        desenharSeta(
                            centro = meio,
                            direcao = orientacaoReq,
                            tamanho = raioPlaquinha * 0.48f,
                            cor = corSeta,
                            larguraTraco = 3.0f
                        )
                    } else if (corReq != null) {
                        val simboloCor = textMeasurer.measure(
                            text = corReq.simbolo,
                            style = TextStyle(
                                color = corParaCompose(corReq),
                                fontSize = if (grade >= 4) 12.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = simboloCor,
                            topLeft = Offset(
                                meio.x - simboloCor.size.width / 2f,
                                meio.y - simboloCor.size.height / 2f
                            )
                        )
                    }
                }
            }

            // CAMADA 5: Nós (salas) e anel do jogador
            for (no in nosDaFace) {
                val centro = posicoesNos[no.id] ?: continue
                val ehAtual = no.id == estado.noAtualId
                val ultimoPassoNo = estado.rastro.lastOrNull { it.noId == no.id }

                val portalProntoParaSalto =
                    noAtual?.tipo == TipoNo.PORTAL &&
                            no.tipo == TipoNo.PORTAL &&
                            no.id != noAtual.id &&
                            no.portalSimbolo == noAtual.portalSimbolo

                val corNo = when (no.tipo) {
                    TipoNo.SAIDA -> Color(0xFF22C55E)
                    TipoNo.PIVO_HORARIO, TipoNo.PIVO_ANTI_HORARIO -> Color(0xFFA855F7)
                    TipoNo.TROCA_COR -> corParaCompose(no.novaCor ?: CorCaminho.NEUTRA)
                    TipoNo.PORTAL -> if (portalProntoParaSalto) Color(0xFF2DD4BF) else Color(0xFF0EA5E9)
                    TipoNo.COMUM -> Color(0xFF334155)
                }

                if (portalProntoParaSalto) {
                    drawCircle(
                        color = Color(0xFF2DD4BF).copy(alpha = 0.35f),
                        radius = raioNo * 1.55f,
                        center = centro
                    )
                }

                drawCircle(color = corNo, radius = raioNo, center = centro)
                drawCircle(
                    color = Color.White.copy(alpha = 0.75f),
                    radius = raioNo,
                    center = centro,
                    style = Stroke(width = 2.2f)
                )

                val fonteNo = if (grade >= 4) 11.sp else 13.sp

                when (no.tipo) {
                    TipoNo.COMUM -> {
                        if (ultimoPassoNo != null) {
                            desenharSeta(
                                centro = centro,
                                direcao = ultimoPassoNo.orientacao,
                                tamanho = raioNo * 0.42f,
                                cor = Color.White,
                                larguraTraco = 2.8f
                            )
                        }
                    }
                    TipoNo.SAIDA -> {
                        val orientacaoSaida = no.orientacaoSaidaExigida
                        if (orientacaoSaida != null) {
                            // Estrela à esquerda + seta vetorial exigida à direita
                            val estrela = textMeasurer.measure(
                                text = "★",
                                style = TextStyle(color = Color.White, fontSize = fonteNo, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = estrela,
                                topLeft = Offset(
                                    centro.x - raioNo * 0.36f - estrela.size.width / 2f,
                                    centro.y - estrela.size.height / 2f
                                )
                            )
                            desenharSeta(
                                centro = Offset(centro.x + raioNo * 0.36f, centro.y),
                                direcao = orientacaoSaida,
                                tamanho = raioNo * 0.28f,
                                cor = Color(0xFF052E16),
                                larguraTraco = 2.8f
                            )
                        } else {
                            val estrela = textMeasurer.measure(
                                text = "★",
                                style = TextStyle(color = Color.White, fontSize = fonteNo, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = estrela,
                                topLeft = Offset(centro.x - estrela.size.width / 2f, centro.y - estrela.size.height / 2f)
                            )
                        }
                    }
                    else -> {
                        val simbolo = when (no.tipo) {
                            TipoNo.PIVO_HORARIO -> "↻"
                            TipoNo.PIVO_ANTI_HORARIO -> "↺"
                            TipoNo.TROCA_COR -> (no.novaCor ?: CorCaminho.NEUTRA).simbolo
                            TipoNo.PORTAL -> no.portalSimbolo ?: "◈"
                            else -> ""
                        }
                        if (simbolo.isNotEmpty()) {
                            val corTexto = if (no.tipo == TipoNo.TROCA_COR && no.novaCor == CorCaminho.AMARELA) {
                                Color(0xFF0F172A)
                            } else {
                                Color.White
                            }
                            val medido = textMeasurer.measure(
                                text = simbolo,
                                style = TextStyle(color = corTexto, fontSize = fonteNo, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = medido,
                                topLeft = Offset(centro.x - medido.size.width / 2f, centro.y - medido.size.height / 2f)
                            )
                        }
                    }
                }

                // Anel do jogador na posição atual
                if (ehAtual) {
                    drawCircle(
                        color = corParaCompose(estado.corAtual),
                        radius = raioNo + 6f,
                        center = centro,
                        style = Stroke(width = 5f)
                    )
                }
            }
        }
    }
}