package com.gestrometro.animal.domain

import java.time.LocalDate

/**
 * Cuidado o control veterinario sugerido durante la gestación.
 * [desdeMonta] = días tras la monta; si no, días antes del parto.
 */
data class Hito(val nombre: String, val detalle: String, val dias: Int, val desdeMonta: Boolean) {
    fun fecha(monta: LocalDate, partoPromedio: LocalDate): LocalDate =
        if (desdeMonta) monta.plusDays(dias.toLong()) else partoPromedio.minusDays(dias.toLong())

    fun descripcion(): String =
        if (desdeMonta) "~$dias días tras la monta" else "~$dias días antes del parto"

    /** Identificador estable para guardar si ya se realizó (no cambia mientras no cambie el nombre). */
    val clave: String
        get() = claveDeNombre(nombre)
}

/** Convierte el nombre de un control en un identificador estable (minúsculas y guiones bajos). */
fun claveDeNombre(nombre: String): String =
    nombre.lowercase().replace(Regex("[^a-z0-9áéíóúñ]+"), "_").trim('_')

data class PerfilGestacion(
    val id: String,
    val nombre: String,
    val emoji: String,
    val promedio: Int,
    val minimo: Int,
    val maximo: Int,
    val hitos: List<Hito>
)

object Especies {

    const val ID_PERSONALIZADA = "personalizada"

    private fun desde(nombre: String, dias: Int, detalle: String) = Hito(nombre, detalle, dias, true)
    private fun antes(nombre: String, dias: Int, detalle: String) = Hito(nombre, detalle, dias, false)

    val catalogo: List<PerfilGestacion> = listOf(
        PerfilGestacion(
            "vaca", "Vaca", "🐄", 283, 279, 290,
            listOf(
                desde("Vigilar el retorno a celo", 21, "Si vuelve a mostrar celo, probablemente no quedó preñada: avisa al veterinario."),
                desde("Chequeo de preñez (palpación o ecografía)", 45, "Confirma la gestación y descarta pérdidas tempranas."),
                desde("Control de condición corporal y plan de alimentación", 100, "Debe mantener buena condición; evita que engorde o adelgace de más."),
                desde("Vacunación y desparasitación de la gestación", 150, "Según el calendario de tu zona (reproductivas, clostridiales, parásitos); consulta al veterinario."),
                antes("Secado de la vaca (si es lechera)", 60, "Dejar de ordeñar para que la ubre descanse y el ternero se desarrolle."),
                antes("Suplemento mineral y vitamínico de preparto", 30, "Calcio, fósforo, magnesio, selenio y vitamina E según la dieta."),
                antes("Preparto: dieta y vigilancia", 21, "Separar del lote, bajar el estrés y revisar la ubre y el apetito."),
                antes("Pasar al potrero o área de parición", 7, "Lugar limpio, seco, tranquilo y fácil de vigilar."),
                antes("Vigilar signos de parto", 2, "Ubre llena, vulva hinchada, inquietud y ligamentos sueltos: revisa varias veces al día.")
            )
        ),
        PerfilGestacion(
            "caballo", "Caballo (Yegua)", "🐎", 340, 320, 365,
            listOf(
                desde("Primer chequeo de preñez (ecografía)", 15, "Confirma la preñez y descarta gemelos, que son de riesgo."),
                desde("Segundo chequeo de preñez", 45, "Verifica que el embrión siga vivo y se desarrolle bien."),
                desde("Vacuna contra rinoneumonía (mes 5)", 150, "Previene el aborto por herpesvirus equino; se repite en los meses 7 y 9."),
                desde("Vacuna contra rinoneumonía (mes 7)", 210, "Segunda dosis del esquema de rinoneumonía."),
                desde("Vacuna contra rinoneumonía (mes 9)", 270, "Tercera dosis del esquema de rinoneumonía."),
                antes("Vacunación y desparasitación preparto", 30, "Tétanos, influenza y desparasitación para pasar defensas al potro por el calostro."),
                antes("Ajustar la alimentación del último tercio", 60, "Más energía y proteína, con minerales; sin excesos."),
                antes("Área de parto limpia y vigilancia estrecha", 14, "Box o potrero limpio, con buena luz y vigilancia diaria."),
                antes("Vigilar signos de parto", 3, "Ubre llena, cera en las tetillas y relajación de la grupa.")
            )
        ),
        PerfilGestacion(
            "burra", "Burra", "🐴", 374, 365, 395,
            listOf(
                desde("Primer chequeo de preñez (ecografía)", 15, "Confirma la preñez y descarta gemelos."),
                desde("Segundo chequeo de preñez", 45, "Verifica que el embrión siga vivo y se desarrolle bien."),
                desde("Vacuna contra rinoneumonía (mes 5)", 150, "Previene el aborto por herpesvirus; se repite en los meses 7 y 9."),
                desde("Vacuna contra rinoneumonía (mes 7)", 210, "Segunda dosis del esquema."),
                desde("Vacuna contra rinoneumonía (mes 9)", 270, "Tercera dosis del esquema."),
                antes("Vacunación y desparasitación preparto", 30, "Tétanos, influenza y desparasitación antes del parto."),
                antes("Ajustar la alimentación del último tercio", 60, "Buen forraje y minerales; evita el exceso de grano."),
                antes("Área de parto limpia y vigilancia estrecha", 14, "Lugar limpio y tranquilo con vigilancia diaria."),
                antes("Vigilar signos de parto", 3, "Ubre llena, cera en las tetillas y inquietud.")
            )
        ),
        PerfilGestacion(
            "cerda", "Cerda", "🐖", 114, 112, 116,
            listOf(
                desde("Vigilar el retorno a celo", 21, "Si repite celo, no quedó preñada."),
                desde("Chequeo de preñez (ecografía)", 28, "Confirma la gestación."),
                desde("Desparasitación de la gestación", 60, "Interna y externa, según indique el veterinario."),
                desde("Aumentar la ración (último tercio)", 85, "Más alimento para el crecimiento de los lechones; sin dejarla engordar."),
                antes("Vacunación preparto", 21, "Contra las enfermedades que causan diarrea en lechones y problemas reproductivos."),
                antes("Pasar a la maternidad limpia y desinfectada", 7, "Lavar y desinfectar la paridera antes de entrar; baño a la cerda."),
                antes("Ajustar la ración y dar fibra", 3, "Alimento más ligero para evitar el estreñimiento al parir."),
                antes("Vigilar signos de parto", 1, "Inquietud, armado de nido y salida de leche.")
            )
        ),
        PerfilGestacion(
            "oveja", "Oveja", "🐑", 147, 144, 152,
            listOf(
                desde("Chequeo de preñez (ecografía)", 45, "Confirma la gestación y cuenta las crías."),
                desde("Desparasitación de la gestación", 90, "Según el conteo de parásitos y la indicación del veterinario."),
                antes("Refuerzo alimenticio del último tercio", 42, "Más energía y proteína: las crías crecen sobre todo al final."),
                antes("Vacunación preparto", 30, "Clostridiales y otras según tu zona, para proteger a las crías por el calostro."),
                antes("Preparar el área de parición", 7, "Corral limpio, seco, con cama y protegido del viento."),
                antes("Vigilar signos de parto", 2, "Inquietud, ubre llena y se aparta del rebaño.")
            )
        ),
        PerfilGestacion(
            "cabra", "Cabra / Chiva", "🐐", 150, 145, 155,
            listOf(
                desde("Chequeo de preñez (ecografía)", 45, "Confirma la gestación y cuenta las crías."),
                desde("Desparasitación de la gestación", 90, "Según el conteo de parásitos y la indicación del veterinario."),
                antes("Refuerzo alimenticio del último tercio", 42, "Más energía y proteína, con minerales."),
                antes("Vacunación preparto", 30, "Clostridiales y otras según tu zona."),
                antes("Secado (si es lechera)", 60, "Dejar de ordeñar para que descanse antes del parto."),
                antes("Preparar el área de parición", 7, "Corral limpio, seco y con cama."),
                antes("Vigilar signos de parto", 2, "Inquietud, ubre llena y ligamentos sueltos.")
            )
        ),
        PerfilGestacion(
            "coneja", "Coneja", "🐇", 31, 28, 35,
            listOf(
                desde("Palpación de preñez", 12, "Se sienten las crías como pequeñas bolitas en el abdomen."),
                desde("Aumentar el alimento", 18, "Más alimento de buena calidad y agua fresca siempre."),
                antes("Colocar el nidal con material", 3, "Caja con paja o heno limpio; ella lo cubre con su pelo."),
                antes("Vigilar el parto", 1, "Deja a la coneja tranquila y revisa sin molestar.")
            )
        ),
        PerfilGestacion(
            "perra", "Perra", "🐕", 63, 58, 68,
            listOf(
                desde("Ecografía de confirmación", 28, "Confirma la gestación y ve si los cachorros están vivos."),
                desde("Desparasitación segura en gestación", 40, "Usa solo el producto y el esquema que indique el veterinario."),
                desde("Cambiar a alimento de cachorro", 35, "Más calorías y proteína; sube la ración poco a poco."),
                desde("Radiografía para contar cachorros", 50, "Permite saber cuántos nacerán y detectar problemas."),
                antes("Preparar el área de parto", 7, "Caja de parto limpia, tibia y tranquila."),
                antes("Tomar la temperatura rectal", 3, "Si baja de 37,5 °C, el parto ocurrirá en unas 24 horas.")
            )
        ),
        PerfilGestacion(
            "gata", "Gata", "🐈", 65, 60, 70,
            listOf(
                desde("Ecografía de confirmación", 21, "Confirma la gestación."),
                desde("Cambiar a alimento de gatito", 30, "Más calorías y proteína, en varias comidas pequeñas."),
                desde("Desparasitación segura en gestación", 35, "Solo con el producto que indique el veterinario."),
                antes("Preparar el nido tranquilo", 7, "Caja con mantas limpias en un lugar oscuro y calmado."),
                antes("Vigilar signos de parto", 2, "Busca el nido, se lame mucho y come menos.")
            )
        ),
        PerfilGestacion(
            "hamster", "Hámster", "🐹", 16, 15, 18,
            listOf(
                desde("Separar al macho de la hembra", 1, "El macho puede lastimar a las crías o a la hembra."),
                desde("Dar proteína y agua fresca", 5, "Un poco de huevo cocido o alimento proteico, y agua siempre limpia."),
                antes("Dejar material de nido", 3, "Papel sin tinta o heno limpio para que arme su nido."),
                antes("No manipular ni limpiar la jaula", 2, "El estrés puede hacer que abandone o dañe a las crías.")
            )
        ),
        PerfilGestacion(
            "bufala", "Búfala", "🐃", 310, 300, 320,
            listOf(
                desde("Vigilar el retorno a celo", 21, "Si repite celo, no quedó preñada."),
                desde("Chequeo de preñez", 60, "Palpación o ecografía para confirmar la gestación."),
                desde("Vacunación y desparasitación de la gestación", 150, "Según el calendario de tu zona; consulta al veterinario."),
                antes("Secado (si es lechera)", 60, "Dejar de ordeñar para que descanse antes del parto."),
                antes("Suplemento mineral y vitamínico de preparto", 30, "Minerales y vitamina E según la dieta."),
                antes("Preparto: dieta y vigilancia", 21, "Separar del lote y vigilar la ubre y el apetito."),
                antes("Pasar al área de parición", 7, "Lugar limpio, seco y tranquilo."),
                antes("Vigilar signos de parto", 2, "Ubre llena, vulva hinchada e inquietud.")
            )
        ),
        PerfilGestacion(
            "cuy", "Cuy", "🐭", 68, 59, 72,
            listOf(
                desde("Palpación de preñez", 30, "Confirma la gestación con cuidado."),
                desde("Aumentar el forraje y la vitamina C", 45, "Forraje verde y fuentes de vitamina C; el cuy no la produce."),
                antes("Preparar el área de parto", 7, "Poza limpia y seca, con cama de paja o viruta."),
                antes("Evitar manipular y los cambios", 3, "Menos estrés; las crías nacen muy desarrolladas.")
            )
        ),
        PerfilGestacion(
            "alpaca", "Alpaca", "🦙", 345, 335, 360,
            listOf(
                desde("Prueba de receptividad (rechazo al macho)", 14, "Si se echa y acepta al macho, probablemente no está preñada."),
                desde("Ecografía de confirmación", 45, "Confirma la gestación."),
                desde("Desparasitación y control de condición corporal", 150, "Según el conteo de parásitos; mantén buena condición."),
                antes("Vacunación y desparasitación preparto", 30, "Clostridiales y otras según tu zona."),
                antes("Suplemento mineral y vitamínico", 30, "Minerales y vitaminas A, D y E según los pastos."),
                antes("Área de parto limpia y vigilancia", 14, "Lugar limpio, protegido y vigilado de día, porque suelen parir temprano."),
                antes("Vigilar signos de parto", 2, "Se aparta, está inquieta y busca el lugar de parto.")
            )
        )
    )

    /** Opción para elegir en el selector; los valores reales los pone el usuario. */
    val personalizada = PerfilGestacion(ID_PERSONALIZADA, "Personalizada", "✏️", 0, 0, 0, emptyList())

    val opciones: List<PerfilGestacion> = catalogo + personalizada

    fun porId(id: String): PerfilGestacion = opciones.firstOrNull { it.id == id } ?: catalogo.first()

    fun porNombre(nombre: String): PerfilGestacion? = catalogo.firstOrNull { it.nombre == nombre }

    fun emojiDe(nombre: String): String = porNombre(nombre)?.emoji ?: "🐾"

    /** Hitos genéricos para especies personalizadas, según la duración de su gestación. */
    fun hitosGenericos(promedio: Int): List<Hito> {
        val antesDias = (promedio / 10).coerceIn(1, 21)
        return listOf(
            Hito("Chequeo de preñez", "Confirma la gestación con el veterinario.", (promedio * 0.4).toInt().coerceAtLeast(1), true),
            Hito("Mejorar la alimentación", "Más alimento de calidad y agua limpia en el último tercio.", (promedio * 0.3).toInt().coerceAtLeast(1), false),
            Hito("Preparar el área de parto", "Lugar limpio, seco y tranquilo.", antesDias, false)
        )
    }

    /** Hitos que se muestran para un perfil (los de la especie o los genéricos si es personalizada). */
    fun hitosPara(perfil: PerfilGestacion): List<Hito> =
        if (perfil.hitos.isNotEmpty()) perfil.hitos else hitosGenericos(perfil.promedio)

    /** Hitos de un animal registrado (la especie puede ser del catálogo o personalizada). */
    fun hitosDe(nombreEspecie: String, promedio: Int): List<Hito> =
        porNombre(nombreEspecie)?.hitos ?: hitosGenericos(promedio)
}
