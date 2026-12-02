package br.univali.cubaologic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.lifecycle.viewmodel.compose.viewModel
import br.univali.cubaologic.data.CubaoDatabase
import br.univali.cubaologic.data.ProgressoRepository
import br.univali.cubaologic.data.RepositorioLabirintos
import br.univali.cubaologic.ui.AppCubaoLogic
import br.univali.cubaologic.ui.JogoViewModel
import br.univali.cubaologic.ui.JogoViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repositorioLabirintos = RepositorioLabirintos(applicationContext)
        val banco = CubaoDatabase.obter(applicationContext)
        val repositorioProgresso = ProgressoRepository(banco.progressoDao())
        val factory = JogoViewModelFactory(repositorioLabirintos, repositorioProgresso)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val vm: JogoViewModel = viewModel(factory = factory)
                AppCubaoLogic(viewModel = vm)
            }
        }
    }
}