package org.koitharu.kotatsu.backups.qr.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Size
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.exceptions.resolve.DialogErrorObserver
import org.koitharu.kotatsu.core.ui.BaseActivity
import org.koitharu.kotatsu.core.ui.dialog.buildAlertDialog
import org.koitharu.kotatsu.core.util.ext.consume
import org.koitharu.kotatsu.core.util.ext.observe
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.databinding.ActivityDirectBackupReceiveBinding
import java.util.concurrent.Executors

@AndroidEntryPoint
class DirectBackupReceiveActivity : BaseActivity<ActivityDirectBackupReceiveBinding>() {

	private val viewModel by viewModels<DirectBackupReceiveViewModel>()
	private val cameraExecutor = Executors.newSingleThreadExecutor()
	private lateinit var analyzer: QrCodeAnalyzer
	private var cameraProvider: ProcessCameraProvider? = null
	private var isCameraStarting = false
	private var confirmDialog: AlertDialog? = null

	private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
		if (granted) {
			startCamera()
		} else {
			viewBinding.textViewStatus.setText(R.string.qr_camera_permission_message)
			showPermissionDialog()
		}
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(ActivityDirectBackupReceiveBinding.inflate(layoutInflater))
		setDisplayHomeAsUp(true, false)
		analyzer = QrCodeAnalyzer(viewModel::onQrCode)
		viewBinding.buttonRetry.setOnClickListener { viewModel.resumeScanning() }
		viewModel.state.observe(this) { state ->
			analyzer.isPaused = state != DirectBackupReceiveState.Scanning
			viewBinding.buttonRetry.isVisible = state == DirectBackupReceiveState.Error
			viewBinding.textViewStatus.setText(
				when (state) {
					DirectBackupReceiveState.Scanning -> R.string.direct_backup_scan_hint
					DirectBackupReceiveState.Confirming -> R.string.direct_backup_confirm_status
					DirectBackupReceiveState.Transferring -> R.string.direct_backup_transferring
					DirectBackupReceiveState.Complete -> R.string.direct_backup_complete
					DirectBackupReceiveState.Error -> R.string.direct_backup_failed
				},
			)
			if (state == DirectBackupReceiveState.Complete) {
				Toast.makeText(this, R.string.direct_backup_complete, Toast.LENGTH_LONG).show()
				finishAfterTransition()
			}
		}
		viewModel.pendingOffer.observe(this) { offer ->
			if (offer == null) {
				confirmDialog?.dismiss()
				return@observe
			}
			if (confirmDialog?.isShowing == true) return@observe
			val dialog = buildAlertDialog(this) {
				setTitle(R.string.direct_backup_confirm_title)
				setMessage(R.string.direct_backup_confirm_message)
				setPositiveButton(R.string.restore) { _, _ -> viewModel.confirmRestore() }
				setNegativeButton(android.R.string.cancel) { _, _ -> viewModel.cancelRestore() }
				setCancelable(false)
			}
			dialog.setOnDismissListener { confirmDialog = null }
			confirmDialog = dialog
			dialog.show()
		}
		viewModel.onError.observeEvent(this, DialogErrorObserver(viewBinding.root, null))
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
			startCamera()
		} else {
			permissionLauncher.launch(Manifest.permission.CAMERA)
		}
	}

	override fun onResume() {
		super.onResume()
		if (cameraProvider == null && ContextCompat.checkSelfPermission(
				this,
				Manifest.permission.CAMERA,
			) == PackageManager.PERMISSION_GRANTED
		) {
			viewBinding.textViewStatus.setText(R.string.direct_backup_scan_hint)
			startCamera()
		}
	}

	override fun onDestroy() {
		cameraProvider?.unbindAll()
		cameraExecutor.shutdown()
		super.onDestroy()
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

	private fun showPermissionDialog() {
		buildAlertDialog(this) {
			setTitle(R.string.qr_camera_permission_title)
			setMessage(R.string.qr_camera_permission_message)
			setPositiveButton(R.string.qr_camera_permission_grant) { _, _ ->
				permissionLauncher.launch(Manifest.permission.CAMERA)
			}
			setNegativeButton(R.string.qr_camera_permission_settings) { _, _ -> openAppSettings() }
		}.show()
	}

	private fun openAppSettings() {
		val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
			.setData(Uri.fromParts("package", packageName, null))
		try {
			startActivity(intent)
		} catch (_: ActivityNotFoundException) {
			Toast.makeText(this, R.string.operation_not_supported, Toast.LENGTH_SHORT).show()
		}
	}

	private fun startCamera() {
		if (cameraProvider != null || isCameraStarting) {
			return
		}
		isCameraStarting = true
		val future = ProcessCameraProvider.getInstance(this)
		future.addListener({
			isCameraStarting = false
			if (isDestroyed) return@addListener
			val provider = runCatching { future.get() }.getOrElse {
				Toast.makeText(this, R.string.qr_camera_unavailable, Toast.LENGTH_LONG).show()
				return@addListener
			}
			cameraProvider = provider
			val preview = Preview.Builder().build().apply { setSurfaceProvider(viewBinding.previewView.surfaceProvider) }
			val analysis = ImageAnalysis.Builder()
				.setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
				.setResolutionSelector(
					ResolutionSelector.Builder().setResolutionStrategy(
						ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
					).build(),
				)
				.build()
				.apply { setAnalyzer(cameraExecutor, analyzer) }
			provider.unbindAll()
			provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
		}, ContextCompat.getMainExecutor(this))
	}
}
