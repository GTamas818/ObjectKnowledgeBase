/*
 * Copyright 2026 Tamas Gal
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Portions Copyright 2021 Google LLC
 */

package hu.bme.aut.arobjectdetection.java.ml

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.ar.core.CameraConfig
import com.google.ar.core.CameraConfigFilter
import com.google.ar.core.Config
import hu.bme.aut.arobjectdetection.java.common.helpers.FullScreenHelper
import hu.bme.aut.arobjectdetection.java.data.ai.ModelDownloadManager
import hu.bme.aut.arobjectdetection.java.ui.navigation.AppNavigation
import hu.bme.aut.arobjectdetection.java.ui.screen.ModelDownloadDialog
import androidx.compose.runtime.remember
import hu.bme.aut.arobjectdetection.ml.R
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

class MainActivity : AppCompatActivity() {
  val TAG = "MainActivity"
  lateinit var arCoreSessionHelper: ARCoreSessionLifecycleHelper
  lateinit var renderer: AppRenderer
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)

    arCoreSessionHelper = ARCoreSessionLifecycleHelper(this)
    arCoreSessionHelper.exceptionCallback = { exception ->
      val message = when (exception) {
        is UnavailableArcoreNotInstalledException,
        is UnavailableUserDeclinedInstallationException -> getString(R.string.install_arcore)
        is UnavailableApkTooOldException -> getString(R.string.update_arcore)
        is UnavailableSdkTooOldException -> getString(R.string.update_app)
        is UnavailableDeviceNotCompatibleException -> getString(R.string.ar_not_supported)
        is CameraNotAvailableException -> getString(R.string.camera_not_available)
        else -> getString(R.string.failed_to_create_session, exception.toString())
      }
      Log.e(TAG, message, exception)
      viewModel.showSnackbar(message)
    }

    arCoreSessionHelper.beforeSessionResume = { session ->
      session.configure(
        session.config.apply {
          focusMode = Config.FocusMode.AUTO
          if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
            depthMode = Config.DepthMode.AUTOMATIC
          }
            //lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
        }
      )

      val filter = CameraConfigFilter(session)
        .setFacingDirection(CameraConfig.FacingDirection.BACK)
      val configs = session.getSupportedCameraConfigs(filter)
      val sort = compareByDescending<CameraConfig> { it.imageSize.width }
        .thenByDescending { it.imageSize.height }
      session.cameraConfig = configs.sortedWith(sort)[0]
    }

    renderer = AppRenderer(this)
    
    // Connect ViewModel to Renderer
    renderer.setCallbacks(
      onScanningStateChanged = { viewModel.setScanningActive(it) },
      onResetEnabledChanged = { viewModel.setResetEnabled(it) },
      onSnackbarRequested = { viewModel.showSnackbar(it) },
      onObjectDetected = { label, thumbnail ->
          viewModel.addDetectedLabel(label)
          thumbnail?.let { viewModel.addThumbnail(label, it) }
          viewModel.fetchKnowledge(
              context = this@MainActivity,
              label = label,
              name = renderer.currentAnalyzer.modelName,
              version = renderer.currentAnalyzer.modelVersion
          )
      },
      displayNameProvider = { label ->
          viewModel.displayNameMap[label] ?: label
      },
      onObjectSelected = { label ->
          viewModel.selectLabel(label)
          renderer.selectedLabel = label
      },
      onSelectedObjectPositionChanged = { position ->
          viewModel.updateSelectedObjectPosition(position)
      },
      onTrackingStateChanged = { stable ->
          viewModel.updateTrackingStability(stable)
      }
    )
    
    viewModel.setOnScanTriggered { renderer.onScanTriggered() }
    viewModel.setOnResetTriggered { renderer.onResetTriggered() }
    renderer.onHandLandmarkerResult = { res, h, w ->
        viewModel.updateHandResults(res, h, w)
    }

    setContent {
      val downloadManager = remember { ModelDownloadManager(this) }
      MaterialTheme {
        AppNavigation(
          renderer = renderer,
          viewModel = viewModel,
          arCoreSessionHelper = arCoreSessionHelper
        )
        ModelDownloadDialog(
          downloadManager = downloadManager,
          onDismiss = {}
        )
      }
    }
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    arCoreSessionHelper.onRequestPermissionsResult(requestCode, permissions, grantResults)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    FullScreenHelper.setFullScreenOnWindowFocusChanged(this, hasFocus)
  }
}