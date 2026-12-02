package br.univali.cubaologic.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun AppCubaoLogic(viewModel: JogoViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "niveis") {
        composable("niveis") {
            NiveisScreen(
                viewModel = viewModel,
                aoAbrirLabirinto = { id ->
                    viewModel.aoSelecionarLabirinto(id, forcarReinicio = true)
                    navController.navigate("jogo/$id")
                }
            )
        }

        composable(
            route = "jogo/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: ""
            viewModel.aoSelecionarLabirinto(id, forcarReinicio = false)

            TelaJogo(
                viewModel = viewModel,
                aoVoltar = { navController.popBackStack() },
                aoProximaFase = { proximoId ->
                    viewModel.aoSelecionarLabirinto(proximoId, forcarReinicio = true)
                    navController.navigate("jogo/$proximoId") {
                        popUpTo("niveis")
                    }
                }
            )
        }
    }
}