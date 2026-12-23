package com.cuotiben.app.ui.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.cuotiben.app.R
import com.cuotiben.app.databinding.ActivityCameraBinding
import com.cuotiben.app.ocr.ImageStorage
import com.cuotiben.app.ui.addStatusBarTopMargin
import com.cuotiben.app.ui.addSystemBarsPadding
import com.cuotiben.app.ui.confirm.OcrConfirmActivity
import kotlinx.coroutines.launch

/** 拍照页：CameraX 预览 + 拍摄 + 相册选图 */
class CameraActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraBinding
    private var imageCapture: ImageCapture? = null

    /** 单次拍摄进行中标记，防止连点重复拍照生成多余图片文件 */
    private var capturing = false

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show()
            }
        }

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                lifecycleScope.launch {
                    runCatching { ImageStorage.saveUri(this@CameraActivity, uri) }
                        .onSuccess { proceedToConfirm(it) }
                        .onFailure {
                            Toast.makeText(this@CameraActivity, R.string.camera_save_failed, Toast.LENGTH_SHORT).show()
                        }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnClose.addStatusBarTopMargin()
        binding.llControls.addSystemBarsPadding(applyTop = false)

        binding.btnClose.setOnClickListener { finish() }
        binding.btnTakePhoto.setOnClickListener { takePhoto() }
        binding.btnPickAlbum.setOnClickListener {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder().build()
            provider.unbindAll()
            runCatching {
                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        if (capturing) return
        capturing = true
        val file = ImageStorage.newImageFile(this)
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(
            options,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    capturing = false
                    proceedToConfirm(file.absolutePath)
                }

                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                    Toast.makeText(this@CameraActivity, R.string.camera_save_failed, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun proceedToConfirm(imagePath: String) {
        startActivity(
            Intent(this, OcrConfirmActivity::class.java)
                .putExtra(OcrConfirmActivity.EXTRA_IMAGE_PATH, imagePath)
        )
    }
}
