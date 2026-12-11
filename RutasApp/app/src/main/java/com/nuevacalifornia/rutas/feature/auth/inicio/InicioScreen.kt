package com.nuevacalifornia.rutas.feature.auth.inicio

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonPrimario
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme

@Composable
fun InicioScreen(onEmpezar: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = stringResource(R.string.logo_descripcion),
                modifier = Modifier.size(180.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.inicio_titulo),
                style = MaterialTheme.typography.headlineMedium,
                color = RutasTheme.marca.tituloVerde,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.inicio_subtitulo),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(40.dp))
            BotonPrimario(texto = stringResource(R.string.inicio_empezar), onClick = onEmpezar)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InicioPreview() {
    RutasTheme { InicioScreen(onEmpezar = {}) }
}
