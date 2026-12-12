package org.koitharu.kotatsu.backups.qr.ui

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.backups.data.BackupRepository
import org.koitharu.kotatsu.backups.domain.BackupUtils
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupOffer
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupServer
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.call
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import java.util.zip.ZipOutputStream
import javax.inject.Inject

@HiltViewModel
class DirectBackupSendViewModel @Inject constructor(
	private val repository: BackupRepository,
	@ApplicationContext private val context: Context,
) : BaseViewModel() {

	val offer = MutableStateFlow<DirectBackupOffer?>(null)
	val isSent = MutableStateFlow(false)
	val errorMessage = MutableStateFlow<String?>(null)
	private var server: DirectBackupServer? = null
	private var job: Job? = null

	fun start() {
		if (job?.isActive == true) return
		errorMessage.value = null
		job = viewModelScope.launch(Dispatchers.IO) {
			val file = BackupUtils.createTempFile(context)
			try {
				ZipOutputStream(file.outputStream()).use { repository.createBackup(it, null) }
				DirectBackupServer(file).also {
					server = it
					offer.value = it.getOffer()
					try {
						it.serveOnce()
						isSent.value = true
					} finally {
						server = null
						it.close()
					}
				}
			} catch (e: Throwable) {
				if (e !is kotlinx.coroutines.CancellationException) {
					errorMessage.value = e.getDisplayMessage(context.resources)
					errorEvent.call(e)
				}
			} finally {
				offer.value = null
				file.delete()
			}
		}
	}

	override fun onCleared() {
		server?.close()
		super.onCleared()
	}
}
