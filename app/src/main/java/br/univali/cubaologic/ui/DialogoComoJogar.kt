package br.univali.cubaologic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DialogoComoJogar(
    aoFechar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = aoFechar,
        containerColor = Color(0xFF1E293B),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Text(
                text = "Como Jogar • CubãoLogic",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Arraste na tela para girar o cubo em 3D. Use os botões direcionais ou toque em uma casa vizinha para andar até a chegada.",
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )

                ItemLegenda(
                    simbolo = "★",
                    cor = Color(0xFF22C55E),
                    titulo = "Chegada",
                    descricao = "Objetivo da fase. Se tiver uma seta junto, exige chegar com aquela Direção."
                )

                ItemLegenda(
                    simbolo = "↻",
                    cor = Color(0xFFA855F7),
                    titulo = "Giro",
                    descricao = "Pare nesta casa e toque nela (ou no botão Girar ↻) para girar sua Direção em 90°."
                )

                ItemLegenda(
                    simbolo = "→",
                    cor = Color(0xFFEF4444),
                    titulo = "Passagem com Seta",
                    descricao = "Só abre quando sua Direção atual é igual à seta (verde = aberta, vermelha = trancada)."
                )

                ItemLegenda(
                    simbolo = "●",
                    cor = Color(0xFF38BDF8),
                    titulo = "Cores (● Azul • ▲ Vermelho • ■ Amarelo)",
                    descricao = "Salas coloridas mudam sua Cor Atual. Passagens coloridas exigem estar naquela cor."
                )

                ItemLegenda(
                    simbolo = "A",
                    cor = Color(0xFF0EA5E9),
                    titulo = "Portais",
                    descricao = "Pare sobre um portal, gire o cubo até achar o par com a mesma letra e toque nele para saltar."
                )
            }
        },
        confirmButton = {
            TextButton(onClick = aoFechar) {
                Text("Entendi", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ItemLegenda(
    simbolo: String,
    cor: Color,
    titulo: String,
    descricao: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(cor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = simbolo,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = descricao,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }
    }
}