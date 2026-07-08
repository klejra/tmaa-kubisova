package com.example.divido.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.divido.R

/** Wrapper nad API pre notifikacie Androidu. Notifikacia do stavoveho riadku
 * je zobrazena vzdy po pridani noveho vydavku.
 */
object ExpenseNotifier {

    private const val CHANNEL_ID = "divido_expenses"
    private const val CHANNEL_NAME = "Expense updates"
    private const val CHANNEL_DESCRIPTION = "Notifies you when an expense is added to a group."

    /** Vytvori kanal iba raz, je bezpecne volat aj viackrat, je zavolane pri spusteni aplikacie. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /** Zobrazi notifikaciu popisujucu novy pridany vydavok. Ak uzivatel nepovoli posielanie
     * notifikacii, nerobi nic.
     */
    fun notifyExpenseAdded(
        context: Context,
        groupName: String,
        expenseDescription: String,
        formattedAmount: String,
        payerName: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New expense in $groupName")
            .setContentText("$expenseDescription · $formattedAmount · paid by $payerName")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        // Jedinecne id pre kazdu notifikaciu (hromadia sa, ak je ich vivac).
        val notificationId = System.currentTimeMillis().toInt()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
