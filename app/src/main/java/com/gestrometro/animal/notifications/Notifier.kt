package com.gestrometro.animal.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gestrometro.animal.MainActivity
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Idioma
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Notifier {

    const val CANAL_ID = "partos_recordatorios"

    /** Nombre de la especie en el idioma de la app (las personalizadas se muestran tal cual). */
    private fun nombreEspecie(ctx: Context, nombreGuardado: String): String {
        val res = when (Especies.porNombre(nombreGuardado)?.id) {
            "vaca" -> R.string.especie_vaca
            "caballo" -> R.string.especie_caballo
            "burra" -> R.string.especie_burra
            "cerda" -> R.string.especie_cerda
            "oveja" -> R.string.especie_oveja
            "cabra" -> R.string.especie_cabra
            "coneja" -> R.string.especie_coneja
            "perra" -> R.string.especie_perra
            "gata" -> R.string.especie_gata
            "hamster" -> R.string.especie_hamster
            "bufala" -> R.string.especie_bufala
            "cuy" -> R.string.especie_cuy
            "alpaca" -> R.string.especie_alpaca
            else -> return nombreGuardado
        }
        return ctx.getString(res)
    }

    fun crearCanal(context: Context) {
        val ctx = Idioma.envolver(context)
        val canal = NotificationChannel(
            CANAL_ID,
            ctx.getString(R.string.notif_canal_nombre),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = ctx.getString(R.string.notif_canal_descripcion)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    @SuppressLint("MissingPermission")
    fun mostrarParto(context: Context, animal: Animal) {
        val manager = NotificationManagerCompat.from(context)
        // Sin el permiso POST_NOTIFICATIONS (Android 13+) simplemente no se muestra.
        if (!manager.areNotificationsEnabled()) return
        crearCanal(context)

        val fechaParto = animal.fechaProbableParto.aFecha()
        val dias = ChronoUnit.DAYS.between(LocalDate.now(), fechaParto)
            .toInt().coerceAtLeast(0)
        val ctx = Idioma.envolver(context)
        val texto = ctx.resources.getQuantityString(
            R.plurals.notif_parto_texto,
            dias,
            animal.titulo,
            nombreEspecie(ctx, animal.especie),
            dias,
            fechaParto.corto()
        )

        val abrir = PendingIntent.getActivity(
            context,
            animal.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_canal_nombre))
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()

        manager.notify(animal.id.toInt(), notificacion)
    }
}
