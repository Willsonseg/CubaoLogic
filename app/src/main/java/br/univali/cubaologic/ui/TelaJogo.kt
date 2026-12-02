package br.univali.cubaologic.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.univali.cubaologic.domain.Direcao
import br.univali.cubaologic.domain.EstadoJogo
import br.univali.cubaologic.domain.FaceCubo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import br.univali.cubaologic.domain.TipoNo

@Composable
fun TelaJogo(
    viewModel: JogoViewModel,
    aoVoltar: () -> Unit,
    aoProximaFase: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Requisito R4: consome o único estado imutável via collectAsStateWithLifecycle()
    val estado by viewModel.estadoJogo.collectAsStateWithLifecycle()

    val escopo = rememberCoroutineScope()
    var angulosCamera by remember {
        mutableStateOf(AngulosCamera.focarFace(FaceCubo.FRENTE))
    }
    var jobAnimacao by remember { mutableStateOf<Job?>(null) }
    var mostrarComoJogar by remember { mutableStateOf(false) }

    fun animarParaFace(face: FaceCubo) {
        val alvo = AngulosCamera.focarFace(face)
        jobAnimacao?.cancel()
        jobAnimacao = escopo.launch {
            val inicioYaw = angulosCamera.yaw
            val inicioPitch = angulosCamera.pitch

            val doisPi = (2.0 * PI).toFloat()
            var deltaYaw = (alvo.yaw - inicioYaw) % doisPi
            if (deltaYaw > PI) deltaYaw -= doisPi
            if (deltaYaw < -PI) deltaYaw += doisPi
            val deltaPitch = alvo.pitch - inicioPitch

            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360)
            ) { progresso, _ ->
                angulosCamera = AngulosCamera(
                    yaw = inicioYaw + deltaYaw * progresso,
                    pitch = inicioPitch + deltaPitch * progresso
                )
            }
        }
    }

    val jogo = estado

    // Foca a face inicial sempre que uma fase nova é carregada
    LaunchedEffect(jogo?.labirinto?.id) {
        if (jogo != null) {
            val faceInicial = jogo.labirinto.nos
                .find { it.id == jogo.labirinto.noInicialId }?.face ?: FaceCubo.FRENTE
            angulosCamera = AngulosCamera.focarFace(faceInicial)
        }
    }

    if (jogo == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Labirinto não encontrado.", color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = aoVoltar) {
                    Text("Voltar aos Níveis", color = Color.White)
                }
            }
        }
        return
    }

    val faceAtual = jogo.labirinto.nos.find { it.id == jogo.noAtualId }?.face ?: FaceCubo.FRENTE
    val proximoId = viewModel.proximoLabirintoId(jogo.labirinto.id)
    val aoReiniciarComFoco = {
        viewModel.aoReiniciar()
        val faceInicial = jogo.labirinto.nos
            .find { it.id == jogo.labirinto.noInicialId }?.face ?: FaceCubo.FRENTE
        animarParaFace(faceInicial)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .safeDrawingPadding()
            .padding(14.dp)
    ) {
        val emPaisagem = maxWidth > maxHeight

        if (emPaisagem) {
            // --- MODO PAISAGEM (deitado): Cubo grande à esquerda, HUD e controles à direita ---
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Cubo3DInterativo(
                        estado = jogo,
                        angulosCamera = angulosCamera,
                        aoGirarCamera = { novosAngulos ->
                            jobAnimacao?.cancel()
                            angulosCamera = novosAngulos
                        },
                        aoTocarNo = { noId -> viewModel.aoTocarNo(noId) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        CabecalhoJogo(
                            titulo = jogo.labirinto.titulo,
                            subtitulo = "${jogo.labirinto.dificuldade} • ${faceAtual.name} • ${jogo.rastro.size - 1} passos",
                            aoVoltar = aoVoltar,
                            aoAbrirAjuda = { mostrarComoJogar = true },
                            aoFocar = { animarParaFace(faceAtual) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ChipsEstado(jogo = jogo)
                        BannerFeedback(
                            jogo = jogo,
                            proximoId = proximoId,
                            aoProximaFase = aoProximaFase,
                            aoVoltar = aoVoltar
                        )
                    }

                    ControlesInferiores(
                        jogo = jogo,
                        aoGirar = { viewModel.aoGirar() },
                        aoReiniciar = aoReiniciarComFoco,
                        aoMover = { viewModel.aoMover(it) }
                    )
                }
            }
        } else {
            // --- MODO RETRATO (em pé): Leiaute vertical padrão ---
            Column(modifier = Modifier.fillMaxSize()) {
                CabecalhoJogo(
                    titulo = jogo.labirinto.titulo,
                    subtitulo = "${jogo.labirinto.dificuldade} • ${faceAtual.name} • ${jogo.rastro.size - 1} passos",
                    aoVoltar = aoVoltar,
                    aoAbrirAjuda = { mostrarComoJogar = true },
                    aoFocar = { animarParaFace(faceAtual) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ChipsEstado(jogo = jogo)

                BannerFeedback(
                    jogo = jogo,
                    proximoId = proximoId,
                    aoProximaFase = aoProximaFase,
                    aoVoltar = aoVoltar
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Cubo3DInterativo(
                        estado = jogo,
                        angulosCamera = angulosCamera,
                        aoGirarCamera = { novosAngulos ->
                            jobAnimacao?.cancel()
                            angulosCamera = novosAngulos
                        },
                        aoTocarNo = { noId -> viewModel.aoTocarNo(noId) }
                    )
                }

                ControlesInferiores(
                    jogo = jogo,
                    aoGirar = { viewModel.aoGirar() },
                    aoReiniciar = aoReiniciarComFoco,
                    aoMover = { viewModel.aoMover(it) }
                )
            }
        }
    }

    if (mostrarComoJogar) {
        DialogoComoJogar(aoFechar = { mostrarComoJogar = false })
    }
}

@Composable
private fun CabecalhoJogo(
    titulo: String,
    subtitulo: String,
    aoVoltar: () -> Unit,
    aoAbrirAjuda: () -> Unit,
    aoFocar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = aoVoltar,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("←", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitulo,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        OutlinedButton(
            onClick = aoAbrirAjuda,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("?", color = Color(0xFF38BDF8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.width(6.dp))

        OutlinedButton(
            onClick = aoFocar,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("Focar", color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ChipsEstado(jogo: EstadoJogo) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("DIREÇÃO", color = Color(0xFF94A3B8), fontSize = 10.sp)
                Text(
                    text = jogo.orientacaoAtual.rotulo,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(corParaCompose(jogo.corAtual))
                )
                Column {
                    Text("COR ATUAL", color = Color(0xFF94A3B8), fontSize = 10.sp)
                    Text(
                        text = "${jogo.corAtual.rotulo} ${jogo.corAtual.simbolo}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerFeedback(
    jogo: EstadoJogo,
    proximoId: String?,
    aoProximaFase: (String) -> Unit,
    aoVoltar: () -> Unit
) {
    if (jogo.concluido) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14532D)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Concluído em ${jogo.rastro.size - 1} passos!",
                    color = Color(0xFFBBF7D0),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                if (proximoId != null) {
                    Button(
                        onClick = { aoProximaFase(proximoId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                    ) {
                        Text("Próxima →", color = Color(0xFF052E16), fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(onClick = aoVoltar) {
                        Text("Níveis", color = Color(0xFFBBF7D0))
                    }
                }
            }
        }
    } else if (jogo.mensagemFeedback != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = jogo.mensagemFeedback,
                color = Color(0xFFFECACA),
                fontSize = 13.sp,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun ControlesInferiores(
    jogo: EstadoJogo,
    aoGirar: () -> Unit,
    aoReiniciar: () -> Unit,
    aoMover: (Direcao) -> Unit
) {
    val noAtual = jogo.labirinto.nos.find { it.id == jogo.noAtualId }
    val podeGirar = !jogo.concluido &&
            (noAtual?.tipo == TipoNo.PIVO_HORARIO || noAtual?.tipo == TipoNo.PIVO_ANTI_HORARIO)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = aoGirar,
                enabled = podeGirar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFA855F7),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF1E293B),
                    disabledContentColor = Color(0xFF475569)
                )
            ) {
                Text("Girar ↻", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(onClick = aoReiniciar) {
                Text("Reiniciar", color = Color.White)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BotaoDirecao(
                texto = "↑",
                habilitado = !jogo.concluido,
                aoClicar = { aoMover(Direcao.NORTE) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDirecao(
                    texto = "←",
                    habilitado = !jogo.concluido,
                    aoClicar = { aoMover(Direcao.OESTE) }
                )
                BotaoDirecao(
                    texto = "↓",
                    habilitado = !jogo.concluido,
                    aoClicar = { aoMover(Direcao.SUL) }
                )
                BotaoDirecao(
                    texto = "→",
                    habilitado = !jogo.concluido,
                    aoClicar = { aoMover(Direcao.LESTE) }
                )
            }
        }
    }
}

@Composable
private fun BotaoDirecao(
    texto: String,
    habilitado: Boolean,
    aoClicar: () -> Unit
) {
    Button(
        onClick = aoClicar,
        enabled = habilitado,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2563EB),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF1E293B),
            disabledContentColor = Color(0xFF475569)
        )
    ) {
        Text(
            text = texto,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}