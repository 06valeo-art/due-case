package it.duecase.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import it.duecase.app.ui.*
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DueCaseTheme {
                val sotto = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                CompositionLocalProvider(LocalBarraSotto provides sotto) { App() }
            }
        }
    }
}

@Composable
fun App(vm: AppVm = viewModel()) {
    val ctx = LocalContext.current
    LaunchedEffect(vm.avviso) {
        vm.avviso?.let {
            Toast.makeText(ctx, it, Toast.LENGTH_LONG).show()
            vm.avviso = null
        }
    }
    vm.errore?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.errore = null }, containerColor = Color.White,
            title = { Text("Qualcosa non ha funzionato", fontFamily = Nunito, fontWeight = FontWeight.Black) },
            text = { androidx.compose.foundation.text.selection.SelectionContainer { Text(msg, fontFamily = Nunito) } },
            confirmButton = { TextButton(onClick = { vm.errore = null }) { Text("Ok", fontFamily = Nunito, fontWeight = FontWeight.Black, color = Ink) } },
        )
    }
    when (vm.stato) {
        Stato.Caricamento -> SchermoAttesa()
        Stato.NoConfig -> SchermoNoConfig()
        Stato.Ospite -> SchermoAccesso(vm)
        Stato.SenzaFamiglia -> SchermoFamiglia(vm)
        Stato.Errore -> SchermoErrore(vm)
        Stato.Pronto -> Principale(vm)
    }
}

private data class Voce(val nome: String, val icona: ImageVector)

private val VOCI = listOf(
    Voce("Calendario", Icons.Rounded.CalendarMonth),
    Voce("Spese", Icons.Rounded.AccountBalanceWallet),
    Voce("Messaggi", Icons.AutoMirrored.Rounded.Chat),
    Voce("Album", Icons.Rounded.PhotoLibrary),
    Voce("Figli", Icons.Rounded.FamilyRestroom),
)

@Composable
private fun Principale(vm: AppVm) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var giorno by remember { mutableStateOf<LocalDate?>(null) }
    var impostazioni by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.ricarica() }
    LaunchedEffect(vm.fam?.coloreA, vm.fam?.coloreB) {
        Colori.a = parseColore(vm.fam?.coloreA, Papa)
        Colori.b = parseColore(vm.fam?.coloreB, Mamma)
    }

    val badge = listOf(
        0,
        vm.spese.count { it.stato == "attesa" && it.autore != vm.me },
        vm.nonLetti(),
        0,
        vm.documenti.count { d -> d.scadenza?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.let { !it.isAfter(LocalDate.now().plusDays(30)) } == true },
    )

    Scaffold(
        containerColor = Fondo,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                VOCI.forEachIndexed { i, v ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = {
                            BadgedBox(badge = { if (badge[i] > 0) Badge(containerColor = Sole, contentColor = Ink) { Text(badge[i].toString(), fontFamily = Nunito, fontWeight = FontWeight.Black) } }) {
                                Icon(v.icona, v.nome)
                            }
                        },
                        label = { Text(v.nome, fontFamily = Nunito, fontWeight = if (tab == i) FontWeight.Black else FontWeight.ExtraBold, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Ink, selectedTextColor = Ink, indicatorColor = Pesca,
                            unselectedIconColor = Grigio, unselectedTextColor = Grigio,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> TabCalendario(vm, { giorno = it }, { impostazioni = true })
                1 -> TabSpese(vm)
                2 -> TabMessaggi(vm)
                3 -> TabAlbum(vm)
                else -> TabFigli(vm)
            }
        }
    }
    giorno?.let { SchermoGiorno(vm, it) { giorno = null } }
    if (impostazioni) SchermoImpostazioni(vm) { impostazioni = false }
    vm.nuovoCodice?.let { DialogCodice(it) { vm.nuovoCodice = null } }
}
