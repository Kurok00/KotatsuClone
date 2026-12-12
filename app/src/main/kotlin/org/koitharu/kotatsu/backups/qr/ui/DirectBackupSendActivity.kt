package org.koitharu.kotatsu.backups.qr.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.backups.qr.domain.DirectBackupCodec
import org.koitharu.kotatsu.core.exceptions.resolve.DialogErrorObserver
import org.koitharu.kotatsu.core.ui.BaseActivity
import org.koitharu.kotatsu.core.util.ext.consume
import org.koitharu.kotatsu.core.util.ext.observe
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.databinding.ActivityDirectBackupSendBinding

@AndroidEntryPoint
class DirectBackupSendActivity : BaseActivity<ActivityDirectBackupSendBinding>() {

	private val viewModel by viewModels<DirectBackupSendViewModel>()
	private val renderer by lazy { QrBitmapRenderer(900) }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivityDirectBackupSendBinding.inflate(layoutInflater))
		setDisplayHomeAsUp(true, false)
		viewBinding.root.keepScreenOn = true
		viewModel.offer.observe(this) { offer ->
			val hasOffer = offer != null
			viewBinding.imageViewQr.isVisible = hasOffer
			viewBinding.textViewHint.isVisible = hasOffer
			viewBinding.textViewStatus.setText(if (hasOffer) R.string.direct_backup_waiting else R.string.direct_backup_preparing)
			if (offer != null) viewBinding.imageViewQr.setImageBitmap(renderer.render(DirectBackupCodec.encode(offer)))
		}
		viewModel.isSent.observe(this) { isSent ->
			if (isSent) {
				Toast.makeText(this, R.string.direct_backup_sent, Toast.LENGTH_LONG).show()
				finishAfterTransition()
			}
		}
		viewModel.errorMessage.observe(this) { message ->
			if (message != null) viewBinding.textViewStatus.text = message
		}
		viewModel.onError.observeEvent(this, DialogErrorObserver(viewBinding.root, null))
		viewModel.start()
	}

	override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
		val typeMask = WindowInsetsCompat.Type.systemBars()
		val bars = insets.getInsets(typeMask)
		viewBinding.toolbar.updatePadding(
			left = bars.left,
			right = bars.right,
			top = bars.top,
		)
		viewBinding.root.updatePadding(bottom = bars.bottom)
		return insets.consume(v, typeMask, start = true, top = true, end = true, bottom = true)
	}
}
