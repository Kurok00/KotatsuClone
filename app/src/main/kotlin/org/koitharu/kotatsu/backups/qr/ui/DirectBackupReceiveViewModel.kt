package org.koitharu.kotatsu.backups.qr.ui

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.backups.data.BackupRepository
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.backups.domain.BackupUtils
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupClient
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupCodec
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupOffer
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.call
import java.util.EnumSet
import java.util.zip.ZipInputStream
import javax.inject.Inject

sealed interface DirectBackupReceiveState {
	data object Scanning : DirectBackupReceiveState
	data object Confirming : DirectBackupReceiveState
	data object Transferring : DirectBackupReceiveState
	data object Complete : DirectBackupReceiveState
	data object Error : DirectBackupReceiveState
}

@HiltViewModel
class DirectBackupReceiveViewModel @Inject constructor(
	private val repository: BackupRepository,
	@ApplicationContext private val context: Context,
) : BaseViewModel() {

	val state = MutableStateFlow<DirectBackupReceiveState>(DirectBackupReceiveState.Scanning)
	val pendingOffer = MutableStateFlow<DirectBackupOffer?>(null)

	@Volatile
	private var isBusy = false

	fun onQrCode(value: String) {
		if (state.value != DirectBackupReceiveState.Scanning) return
		pendingOffer.value = DirectBackupCodec.parse(value) ?: return
		state.value = DirectBackupReceiveState.Confirming
	}

	fun confirmRestore() {
		val offer = pendingOffer.value ?: return
		if (isBusy) return
		pendingOffer.value = null
		isBusy = true
		state.value = DirectBackupReceiveState.Transferring
		viewModelScope.launch(Dispatchers.IO) {
			val file = BackupUtils.createTempFile(context)
			try {
				DirectBackupClient.download(offer, file)
				ZipInputStream(file.inputStream()).use {
					repository.restoreBackup(it, EnumSet.allOf(BackupSection::class.java), null)
				}
				state.value = DirectBackupReceiveState.Complete
			} catch (e: Throwable) {
				if (e !is kotlinx.coroutines.CancellationException) {
					errorEvent.call(e)
					state.value = DirectBackupReceiveState.Error
				}
			} finally {
				file.delete()
				isBusy = false
			}
		}
	}

	fun cancelRestore() {
		if (isBusy) return
		pendingOffer.value = null
		state.value = DirectBackupReceiveState.Scanning
	}

	fun resumeScanning() {
		if (!isBusy) {
			pendingOffer.value = null
			state.value = DirectBackupReceiveState.Scanning
		}
	}
}
