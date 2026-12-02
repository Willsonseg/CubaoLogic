package br.univali.cubaologic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.univali.cubaologic.domain.Labirinto

private data class InfoNivel(
    val chave: String,
    val nome: String,
    val descricao: String
)

private val NIVEIS = listOf(
    InfoNivel("INICIANTE", "Nível 1 • Iniciante", "Caminhos, passagens com seta e giros"),
    InfoNivel("INTERMEDIARIO", "Nível 2 • Intermediário", "Cores e portais entre os lados do cubo"),
    InfoNivel("AVANCADO", "Nível 3 • Avançado", "Cubo inteiro e planejamento de chegada")
)

@Composable
fun NiveisScreen(
    viewModel: JogoViewModel,
    aoAbrirLabirinto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val labirintos by viewModel.labirintos.collectAsStateWithLifecycle()
    val concluidos by viewModel.concluidos.collectAsStateWithLifecycle()
    val recordes by viewModel.recordes.collectAsStateWithLifecycle()
    val modoTeste by viewModel.modoTeste.collectAsStateWithLifecycle()

    var mostrarConfirmacaoZerar by remember { mutableStateOf(false) }
    var mostrarComoJogar by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Linha 1: Título + botão de ajuda (?)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CubãoLogic",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = { mostrarComoJogar = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("? Como jogar", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Linha 2: Progresso + ações (Modo Teste e Zerar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${concluidos.size} de ${labirintos.size} concluídos",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { viewModel.aoAlternarModoTeste() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (modoTeste) "Teste: ON" else "Teste: OFF",
                        color = if (modoTeste) Color(0xFFFACC15) else Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }

                if (concluidos.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { mostrarConfirmacaoZerar = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Zerar", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (labirintos.isEmpty()) {
            Text(
                text = "Nenhum labirinto encontrado em assets/labirintos/.",
                color = Color(0xFF94A3B8),
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (nivel in NIVEIS) {
                    val fasesDoNivel = labirintos.filter {
                        it.dificuldade.equals(nivel.chave, ignoreCase = true)
                    }
                    val nivelAberto = modoTeste || viewModel.nivelLiberado(nivel.chave, concluidos)
                    val feitasNoNivel = fasesDoNivel.count { it.id in concluidos }
                    val regraBloqueio = viewModel.regraDesbloqueioNivel(nivel.chave)

                    item(key = "cabecalho_${nivel.chave}") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = nivel.nome,
                                    color = if (nivelAberto) Color.White else Color(0xFF64748B),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$feitasNoNivel/${fasesDoNivel.size}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = if (!nivelAberto && regraBloqueio != null) {
                                    "Bloqueado • $regraBloqueio"
                                } else {
                                    nivel.descricao
                                },
                                color = if (nivelAberto) Color(0xFF94A3B8) else Color(0xFFF59E0B),
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (fasesDoNivel.isEmpty()) {
                        item(key = "vazio_${nivel.chave}") {
                            Text(
                                text = "Fases deste nível ainda não adicionadas.",
                                color = Color(0xFF475569),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    } else {
                        items(
                            items = fasesDoNivel,
                            key = { it.id }
                        ) { labirinto ->
                            val liberado = modoTeste || viewModel.labirintoLiberado(labirinto, concluidos)
                            val concluido = labirinto.id in concluidos
                            val menorPassos = recordes[labirinto.id]

                            CardFase(
                                labirinto = labirinto,
                                liberado = liberado,
                                concluido = concluido,
                                menorPassos = menorPassos,
                                aoClicar = {
                                    if (liberado) {
                                        aoAbrirLabirinto(labirinto.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarComoJogar) {
        DialogoComoJogar(aoFechar = { mostrarComoJogar = false })
    }

    if (mostrarConfirmacaoZerar) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacaoZerar = false },
            title = { Text("Zerar progresso?") },
            text = { Text("Todas as fases concluídas e recordes serão apagados e apenas a primeira fase ficará liberada.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.aoZerarProgresso()
                        mostrarConfirmacaoZerar = false
                    }
                ) {
                    Text("Zerar", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacaoZerar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CardFase(
    labirinto: Labirinto,
    liberado: Boolean,
    concluido: Boolean,
    menorPassos: Int?,
    aoClicar: () -> Unit
) {
    val corFundo = when {
        concluido -> Color(0xFF14532D)
        liberado -> Color(0xFF1E293B)
        else -> Color(0xFF131C2E)
    }

    val statusTexto = when {
        concluido -> "✓ Concluído"
        liberado -> "▶ Jogar"
        else -> "Bloqueado"
    }

    val corStatus = when {
        concluido -> Color(0xFF86EFAC)
        liberado -> Color(0xFF38BDF8)
        else -> Color(0xFF475569)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = corFundo),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = liberado, onClick = aoClicar)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${labirinto.ordem}. ${labirinto.titulo}",
                    color = if (liberado) Color.White else Color(0xFF64748B),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val totalFaces = labirinto.nos.map { it.face }.distinct().size
                val facesTexto = if (totalFaces == 1) "1 face" else "$totalFaces faces do cubo"
                val subtitulo = if (menorPassos != null) {
                    "$facesTexto • Recorde: $menorPassos passos"
                } else {
                    facesTexto
                }
                Text(
                    text = subtitulo,
                    color = if (concluido) Color(0xFFBBF7D0) else Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }

            Text(
                text = statusTexto,
                color = corStatus,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}