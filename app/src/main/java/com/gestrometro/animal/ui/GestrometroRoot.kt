package com.gestrometro.animal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import com.gestrometro.animal.data.Idioma
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gestrometro.animal.actualizacion.ActualizacionViewModel
import com.gestrometro.animal.BuildConfig
import androidx.compose.runtime.LaunchedEffect
import com.gestrometro.animal.Estadisticas
import com.gestrometro.animal.MainViewModel
import com.gestrometro.animal.R
import kotlinx.coroutines.launch

enum class Pantalla(@StringRes val titulo: Int) {
    CALCULADORA(R.string.pant_calculadora),
    ANIMALES(R.string.pant_animales),
    CONTROL(R.string.pant_control),
    CONFIG(R.string.pant_config),
    COMENTARIOS(R.string.pant_comentarios),
    DONAR(R.string.pant_donar),
    FORMULARIO(R.string.pant_formulario),
    LEGAL(R.string.pant_legal),
    FICHA(R.string.pant_animales)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestrometroRoot(vm: MainViewModel = viewModel()) {
    var pantalla by rememberSaveable { mutableStateOf(Pantalla.CALCULADORA) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val alcance = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val contextoApp = LocalContext.current
    val textoCambios = stringResource(R.string.root_cambios_guardados)
    val textoGuardado = stringResource(R.string.root_animal_guardado)
    val calc by vm.calc.collectAsStateWithLifecycle()
    val animales by vm.animales.collectAsStateWithLifecycle()
    val estadisticas by vm.estadisticas.collectAsStateWithLifecycle()
    var animalAbiertoId by rememberSaveable { mutableStateOf<Long?>(null) }
    val ciclos by vm.ciclos.collectAsStateWithLifecycle()
    val partos by vm.partos.collectAsStateWithLifecycle()
    var dialogoImprimir by rememberSaveable { mutableStateOf(false) }
    var pdfControles by rememberSaveable { mutableStateOf(true) }
    var pdfMontas by rememberSaveable { mutableStateOf(true) }
    var pdfPartos by rememberSaveable { mutableStateOf(true) }
    var pdfNotas by rememberSaveable { mutableStateOf(true) }
    var filtroLista by rememberSaveable { mutableStateOf(FiltroAnimales.TODOS) }
    val colorTema by vm.colorTema.collectAsStateWithLifecycle()
    val modoTema by vm.modoTema.collectAsStateWithLifecycle()
    val controles by vm.controles.collectAsStateWithLifecycle()
    val actualizador: ActualizacionViewModel = viewModel()
    LaunchedEffect(Unit) { actualizador.buscar(manual = false) }
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val editando by vm.editando.collectAsStateWithLifecycle()
    val calcEdicion by vm.calcEdicion.collectAsStateWithLifecycle()

    // Sale del formulario: si se estaba editando vuelve a la lista, si no a la calculadora.
    fun salirDelFormulario() {
        if (editando != null) {
            vm.terminarEdicion()
            pantalla = Pantalla.ANIMALES
        } else {
            pantalla = Pantalla.CALCULADORA
        }
    }

    BackHandler(enabled = drawerState.isOpen) { alcance.launch { drawerState.close() } }
    BackHandler(enabled = pantalla == Pantalla.FORMULARIO && drawerState.isClosed) { salirDelFormulario() }
    BackHandler(enabled = pantalla == Pantalla.LEGAL && drawerState.isClosed) { pantalla = Pantalla.CONFIG }
    BackHandler(enabled = pantalla == Pantalla.FICHA && drawerState.isClosed) { pantalla = Pantalla.ANIMALES }
    BackHandler(
        enabled = pantalla != Pantalla.CALCULADORA && pantalla != Pantalla.FORMULARIO &&
            pantalla != Pantalla.LEGAL && pantalla != Pantalla.FICHA && drawerState.isClosed
    ) {
        pantalla = Pantalla.CALCULADORA
    }

    fun ir(destino: Pantalla) {
        pantalla = destino
        alcance.launch { drawerState.close() }
    }

    val especiePdf = animales.firstOrNull { it.id == animalAbiertoId }?.let { nombreEspecieUi(it.especie) }.orEmpty()
    val guardarPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val animalPdf = animales.firstOrNull { it.id == animalAbiertoId }
        if (uri != null && animalPdf != null) {
            val opciones = OpcionesFicha(pdfControles, pdfMontas, pdfPartos, pdfNotas)
            val mensaje = try {
                contextoApp.contentResolver.openOutputStream(uri, "wt").use { salida ->
                    FichaPdf.escribir(
                        contextoApp, requireNotNull(salida), animalPdf, especiePdf,
                        controles, ciclos, partos, opciones
                    )
                }
                contextoApp.getString(R.string.pr_guardado)
            } catch (e: Throwable) {
                contextoApp.getString(R.string.pr_error, e.javaClass.simpleName)
            }
            android.widget.Toast.makeText(contextoApp, mensaje, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    if (dialogoImprimir) {
        val animalImp = animales.firstOrNull { it.id == animalAbiertoId }
        if (animalImp == null) dialogoImprimir = false else {
            AlertDialog(
                onDismissRequest = { dialogoImprimir = false },
                title = { Text(stringResource(R.string.pr_dlg_titulo, animalImp.titulo)) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(stringResource(R.string.pr_dlg_texto), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.pr_dlg_incluir), style = MaterialTheme.typography.labelLarge)
                        OpcionPdf(stringResource(R.string.ficha_cuidados), pdfControles) { pdfControles = it }
                        OpcionPdf(stringResource(R.string.pr_sec_montas), pdfMontas) { pdfMontas = it }
                        OpcionPdf(stringResource(R.string.ficha_partos), pdfPartos) { pdfPartos = it }
                        OpcionPdf(stringResource(R.string.pr_sec_obs), pdfNotas) { pdfNotas = it }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        dialogoImprimir = false
                        val nombre = contextoApp.getString(R.string.pr_nombre_doc, animalImp.titulo)
                            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
                        guardarPdf.launch("$nombre.pdf")
                    }) { Text(stringResource(R.string.pr_dlg_boton)) }
                },
                dismissButton = { TextButton(onClick = { dialogoImprimir = false }) { Text(stringResource(R.string.animales_cancelar)) } }
            )
        }
    }

    if (BuildConfig.ACTUALIZADOR) DialogoActualizacion(actualizador)

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = pantalla != Pantalla.FORMULARIO && pantalla != Pantalla.LEGAL && pantalla != Pantalla.FICHA,
        drawerContent = {
            ModalDrawerSheet {
                CabeceraMenu(estadisticas) { filtro ->
                    filtroLista = filtro
                    ir(Pantalla.ANIMALES)
                }
                Spacer(Modifier.height(8.dp))
                listOf(Pantalla.CALCULADORA, Pantalla.ANIMALES, Pantalla.CONTROL, Pantalla.CONFIG).forEach { p ->
                    NavigationDrawerItem(
                        label = { Text(stringResource(p.titulo)) },
                        selected = pantalla == p,
                        onClick = {
                            if (p == Pantalla.ANIMALES) filtroLista = FiltroAnimales.TODOS
                            ir(p)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                if (BuildConfig.ACTUALIZADOR) {
                    // Solo en la versión fuera de Google Play (la de Play no pide donaciones).
                    NavigationDrawerItem(
                        label = { Text(stringResource(Pantalla.COMENTARIOS.titulo)) },
                        selected = pantalla == Pantalla.COMENTARIOS,
                        onClick = { ir(Pantalla.COMENTARIOS) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(Pantalla.DONAR.titulo)) },
                        selected = pantalla == Pantalla.DONAR,
                        onClick = { ir(Pantalla.DONAR) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            // Respeta barras del sistema, recortes de pantalla y teclado (sin solapamientos).
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (pantalla == Pantalla.FORMULARIO && editando != null) stringResource(R.string.pant_editar)
                            else if (pantalla == Pantalla.FICHA) (animales.firstOrNull { it.id == animalAbiertoId }?.titulo ?: stringResource(pantalla.titulo))
                            else stringResource(pantalla.titulo),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (pantalla == Pantalla.FORMULARIO || pantalla == Pantalla.LEGAL || pantalla == Pantalla.FICHA) {
                            IconButton(onClick = {
                                if (pantalla == Pantalla.LEGAL) pantalla = Pantalla.CONFIG
                                else if (pantalla == Pantalla.FICHA) pantalla = Pantalla.ANIMALES
                                else salirDelFormulario()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.root_volver))
                            }
                        } else {
                            IconButton(onClick = { alcance.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.root_abrir_menu))
                            }
                        }
                    },
                    actions = {
                        if (pantalla == Pantalla.FICHA) {
                            IconButton(onClick = { dialogoImprimir = true }) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = stringResource(R.string.pr_boton_cd))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        ) { padding ->
            val modificador = Modifier.padding(padding)
            when (pantalla) {
                Pantalla.CALCULADORA -> CalculadoraScreen(
                    calc = calc,
                    animales = animales,
                    onCambioCalc = vm::actualizarCalc,
                    onGuardarEnRebano = { pantalla = Pantalla.FORMULARIO },
                    onRegistroRapido = vm::registrarRapido,
                    onAlternarRecordatorio = vm::alternarRecordatorio,
                    modifier = modificador
                )

                Pantalla.FORMULARIO -> FormularioScreen(
                    calc = if (editando != null) calcEdicion else calc,
                    onCambioCalc = if (editando != null) vm::actualizarCalcEdicion else vm::actualizarCalc,
                    editar = editando,
                    onGuardar = { animal ->
                        if (editando != null) {
                            vm.actualizarAnimal(animal) {
                                pantalla = Pantalla.ANIMALES
                                alcance.launch { snackbar.showSnackbar(textoCambios) }
                            }
                        } else {
                            vm.guardarAnimal(animal) {
                                pantalla = Pantalla.ANIMALES
                                alcance.launch { snackbar.showSnackbar(textoGuardado) }
                            }
                        }
                    },
                    modifier = modificador
                )

                Pantalla.ANIMALES -> AnimalesScreen(
                    animales = animales,
                    filtro = filtroLista,
                    onFiltro = { filtroLista = it },
                    onAlternarRecordatorio = vm::alternarRecordatorio,
                    onMarcarParida = vm::marcarParida,
                    onEliminar = vm::eliminar,
                    partos = partos,
                    onParto = vm::registrarParto,
                    onAbrir = { animal ->
                        animalAbiertoId = animal.id
                        pantalla = Pantalla.FICHA
                    },
                    onEditar = { animal ->
                        vm.iniciarEdicion(animal)
                        pantalla = Pantalla.FORMULARIO
                    },
                    modifier = modificador
                )

                Pantalla.FICHA -> {
                    val abierto = animales.firstOrNull { it.id == animalAbiertoId }
                    if (abierto == null) {
                        pantalla = Pantalla.ANIMALES
                    } else {
                        FichaAnimalScreen(
                            animal = abierto,
                            controles = controles,
                            ciclos = ciclos,
                            partos = partos,
                            onParto = { fecha, m, h, x, n -> vm.registrarParto(abierto, fecha, m, h, x, n) },
                            onMarcar = { clave, fecha -> vm.marcarControl(abierto.id, clave, fecha) },
                            onQuitar = { clave -> vm.quitarControl(abierto.id, clave) },
                            onRepitioCelo = { fecha -> vm.repitioCelo(abierto, fecha) },
                            onNuevaMonta = { fecha, tipo, con -> vm.registrarNuevaMonta(abierto, fecha, tipo, con) },
                            modifier = modificador
                        )
                    }
                }

                Pantalla.CONTROL -> ControlVeterinarioScreen(
                    animales = animales,
                    controles = controles,
                    onMarcar = vm::marcarControl,
                    onQuitar = vm::quitarControl,
                    modifier = modificador
                )
                Pantalla.CONFIG -> ConfigScreen(
                    onReprogramar = vm::reprogramarAlertas,
                    onAbrirLegal = { pantalla = Pantalla.LEGAL },
                    colorActual = colorTema,
                    onCambiarColor = vm::cambiarColorTema,
                    modoActual = modoTema,
                    onCambiarModo = vm::cambiarModoTema,
                    idiomaActual = Idioma.elegido(contextoApp),
                    onCambiarIdioma = { codigo ->
                        Idioma.guardar(contextoApp, codigo)
                        (contextoApp as? Activity)?.recreate()
                    },
                    ocupado = ocupado,
                    onExportar = vm::exportarExcel,
                    onImportar = vm::importarExcel,
                    modifier = modificador
                )

                Pantalla.COMENTARIOS -> ComentariosScreen(modifier = modificador)
                Pantalla.DONAR -> DonacionesScreen(modifier = modificador)

                Pantalla.LEGAL -> LegalScreen(onBorrarTodo = vm::borrarTodosLosRegistros, modifier = modificador)
            }
        }
    }
}

@Composable
private fun CabeceraMenu(estadisticas: Estadisticas, onEstadistica: (FiltroAnimales) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.logo_gestrometro),
                contentDescription = stringResource(R.string.root_logo),
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                "Gestrómetro Animal",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Estadistica(stringResource(R.string.root_stat_animales), estadisticas.total) { onEstadistica(FiltroAnimales.TODOS) }
            Estadistica(stringResource(R.string.root_stat_gestacion), estadisticas.enGestacion) { onEstadistica(FiltroAnimales.GESTANDO) }
            Estadistica(stringResource(R.string.root_stat_paridas), estadisticas.paridas) { onEstadistica(FiltroAnimales.PARIDAS) }
        }
    }
}

@Composable
private fun Estadistica(etiqueta: String, valor: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.root_ver, etiqueta), onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            "$valor",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(etiqueta, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
    }
}

/** Fila con casilla para elegir una sección del PDF. */
@Composable
private fun OpcionPdf(texto: String, marcada: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = marcada, role = Role.Checkbox, onValueChange = onCambio)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null)
        Spacer(Modifier.size(12.dp))
        Text(texto)
    }
}
