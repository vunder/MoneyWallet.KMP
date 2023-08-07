package ru.alexeystarchikov.moneywallet

import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.work.WorkManager
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

class BackupHandlerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.extras?.containsKey(WORK_ID) == true) {
            val id =
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    intent?.extras?.getSerializable(WORK_ID, UUID::class.java)
                else
                    intent?.extras?.getSerializable(WORK_ID) as UUID?)
                    ?: emptyGuid()
            if (id.isNotEmpty())
                WorkManager.getInstance(this)
                    .cancelWorkById(id).result.addListener(
                        { this@BackupHandlerActivity.finish() },
                        { it.run() }
                    )
            else
                finish()
        } else
            finish()

//        finish()
    }

    companion object {
        const val WORK_ID = "ID"
        const val SESSION_URL = "UPLOAD_SESSION_URL"
    }
}
