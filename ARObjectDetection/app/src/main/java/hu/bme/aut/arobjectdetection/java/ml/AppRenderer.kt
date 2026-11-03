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

import android.graphics.Bitmap
import android.opengl.Matrix
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.ar.core.Anchor
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Pose
import com.google.ar.core.TrackingState
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import hu.bme.aut.arobjectdetection.java.common.helpers.DisplayRotationHelper
import hu.bme.aut.arobjectdetection.java.common.samplerender.SampleRender
import hu.bme.aut.arobjectdetection.java.common.samplerender.arcore.BackgroundRenderer
import hu.bme.aut.arobjectdetection.java.ml.classification.DetectedObjectResult
import hu.bme.aut.arobjectdetection.java.ml.classification.MLKitObjectDetector
import hu.bme.aut.arobjectdetection.java.ml.classification.ObjectDetector
import hu.bme.aut.arobjectdetection.java.ml.render.LabelRender
import hu.bme.aut.arobjectdetection.java.ml.render.ObjectRenderer
import hu.bme.aut.arobjectdetection.java.ml.render.PointCloudRender
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import hu.bme.aut.arobjectdetection.ml.R
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.NotYetAvailableException
import com.google.ar.core.exceptions.SessionPausedException
import com.google.mediapipe.tasks.vision.core.RunningMode
import hu.bme.aut.arobjectdetection.java.ml.classification.utils.ImageUtils
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.util.Collections.synchronizedList
import kotlin.math.hypot

/**
 * Renders the ARObjectDetection application into using various Renderers.
 */
class AppRenderer(val activity: MainActivity) : DefaultLifecycleObserver, SampleRender.Renderer, CoroutineScope by MainScope() {
  companion object {
    val TAG = "HelloArRenderer"
  }

  val displayRotationHelper = DisplayRotationHelper(activity)
  private val handLandmarkerHelper = HandLandmarkerHelper(
    runningMode = RunningMode.IMAGE,
    context = activity
  )
  var onHandLandmarkerResult: ((HandLandmarkerResult?, Int, Int) -> Unit)? = null
  private var lastHandDetectionTime = 0L
  private var hoveredLabel: String? = null
  private var hoverStartTime = 0L

  private fun handHitTest(result: HandLandmarkerResult?, imageHeight: Int, imageWidth: Int) {
    if (result == null || result.landmarks().isEmpty() || imageHeight <= 0 || imageWidth <= 0) {
      hoveredLabel = null
      hoverStartTime = 0L
      return
    }

    val hand = result.landmarks().first()
    if (hand.size <= 8) return
    val indexTip = hand[8]

    val scaleX = viewportWidth * 1f / imageWidth
    val scaleY = viewportHeight * 1f / imageHeight
    val scaleFactor = maxOf(scaleX, scaleY)

    val dx = (viewportWidth - imageWidth * scaleFactor) / 2f
    val dy = (viewportHeight - imageHeight * scaleFactor) / 2f

    val fingerX = indexTip.x() * imageWidth * scaleFactor + dx
    val fingerY = indexTip.y() * imageHeight * scaleFactor + dy

    var nearestLabel: String? = null
    var minDistance = Float.MAX_VALUE

    for (arObj in arLabeledAnchors) {
      val anchorPose = arObj.anchor.pose
      val worldPos = floatArrayOf(anchorPose.tx(), anchorPose.ty(), anchorPose.tz())
      val screenPos = worldToScreen(worldPos)

      val dist = hypot(fingerX - screenPos.x, fingerY - screenPos.y)
      if (dist < 100f && dist < minDistance) {
        minDistance = dist
        nearestLabel = arObj.label
      }
    }

    val currentTime = System.currentTimeMillis()
    if (nearestLabel != null) {
      if (hoveredLabel == nearestLabel) {
        if (currentTime - hoverStartTime > 1000 && selectedLabel != nearestLabel) {
          selectedLabel = nearestLabel
          onObjectSelected?.invoke(nearestLabel)
          hoverStartTime = currentTime
        }
      } else {
        hoveredLabel = nearestLabel
        hoverStartTime = currentTime
      }
    } else {
      hoveredLabel = null
      hoverStartTime = 0L
    }
  }

  lateinit var backgroundRenderer: BackgroundRenderer
  val pointCloudRender = PointCloudRender()
  val labelRenderer = LabelRender()
  val objectRenderer = ObjectRenderer()

  private val settingsRepository = SettingsRepository(activity.applicationContext)
  private var arrowSizeMultiplier = 1.0f
  private var isHandTrackingEnabled = false

  init {
    launch {
      settingsRepository.markerSize.collect { pointCloudRender.setPointSize(it) }
    }
    launch {
      settingsRepository.markerColor.collect { pointCloudRender.setPointColor(it) }
    }
    launch {
      settingsRepository.labelSize.collect { labelRenderer.cache.setTextSize(it) }
    }
    launch {
      settingsRepository.labelColor.collect { labelRenderer.cache.setTextColor(it) }
    }
    launch {
      settingsRepository.arrowSize.collect { arrowSizeMultiplier = it }
    }
    launch {
      settingsRepository.handTrackingEnabled.collect { isHandTrackingEnabled = it }
    }
  }

  val viewMatrix = FloatArray(16)
  val projectionMatrix = FloatArray(16)
  val viewProjectionMatrix = FloatArray(16)

  private val tempVec4 = FloatArray(4)
  private val tempResultVec4 = FloatArray(4)

  private fun worldToScreen(worldPos: FloatArray): Offset {
    tempVec4[0] = worldPos[0]
    tempVec4[1] = worldPos[1]
    tempVec4[2] = worldPos[2]
    tempVec4[3] = 1.0f
    Matrix.multiplyMV(tempResultVec4, 0, viewProjectionMatrix, 0, tempVec4, 0)
    val w = tempResultVec4[3]
    return Offset(
      x = (tempResultVec4[0] / w + 1.0f) / 2.0f * viewportWidth,
      y = (1.0f - tempResultVec4[1] / w) / 2.0f * viewportHeight
    )
  }

  val arLabeledAnchors = synchronizedList(mutableListOf<ARLabeledAnchor>())
  var scanButtonWasPressed = false

  val mlKitAnalyzer = MLKitObjectDetector(activity)
  var currentAnalyzer: ObjectDetector = mlKitAnalyzer

  private var onScanningStateChanged: ((Boolean) -> Unit)? = null
  private var onResetEnabledChanged: ((Boolean) -> Unit)? = null
  private var onSnackbarRequested: ((String) -> Unit)? = null
  private var onObjectDetected: ((String, Bitmap?) -> Unit)? = null
  private var displayNameProvider: ((String) -> String)? = null
  private var onObjectSelected: ((String?) -> Unit)? = null
  private var onSelectedObjectPositionChanged: ((Offset?) -> Unit)? = null
  private var onTrackingStateChanged: ((Boolean) -> Unit)? = null

  var selectedLabel: String? = null

  private var viewportWidth = 1
  private var viewportHeight = 1
  private var pendingTap: Pair<Float, Float>? = null

  fun setCallbacks(
    onScanningStateChanged: (Boolean) -> Unit,
    onResetEnabledChanged: (Boolean) -> Unit,
    onSnackbarRequested: (String) -> Unit,
    onObjectDetected: (String, Bitmap?) -> Unit,
    displayNameProvider: (String) -> String,
    onObjectSelected: (String?) -> Unit,
    onSelectedObjectPositionChanged: (Offset?) -> Unit,
    onTrackingStateChanged: (Boolean) -> Unit
  ) {
    this.onScanningStateChanged = onScanningStateChanged
    this.onResetEnabledChanged = onResetEnabledChanged
    this.onSnackbarRequested = onSnackbarRequested
    this.onObjectDetected = onObjectDetected
    this.displayNameProvider = displayNameProvider
    this.onObjectSelected = onObjectSelected
    this.onSelectedObjectPositionChanged = onSelectedObjectPositionChanged
    this.onTrackingStateChanged = onTrackingStateChanged
  }

  fun handleTap(x: Float, y: Float) {
    pendingTap = x to y
  }

  fun onScanTriggered() {
    scanButtonWasPressed = true
    onScanningStateChanged?.invoke(true)
  }

  fun onResetTriggered() {
    arLabeledAnchors.clear()
    onResetEnabledChanged?.invoke(false)
  }

  override fun onResume(owner: LifecycleOwner) {
    displayRotationHelper.onResume()
  }

  override fun onPause(owner: LifecycleOwner) {
    displayRotationHelper.onPause()
  }

  override fun onSurfaceCreated(render: SampleRender) {
    backgroundRenderer = BackgroundRenderer(render).apply {
      setUseDepthVisualization(render, false)
    }
    pointCloudRender.onSurfaceCreated(render)
    labelRenderer.onSurfaceCreated(render)
    objectRenderer.onSurfaceCreated(render, "models/arrow2.obj", "models/arrow2.png")
  }

  override fun onSurfaceChanged(render: SampleRender?, width: Int, height: Int) {
    displayRotationHelper.onSurfaceChanged(width, height)
    viewportWidth = width
    viewportHeight = height
  }

  var objectResults: List<DetectedObjectResult>? = null

  override fun onDrawFrame(render: SampleRender) {
    val session = activity.arCoreSessionHelper.sessionCache ?: return
    session.setCameraTextureNames(intArrayOf(backgroundRenderer.cameraColorTexture.textureId))

    displayRotationHelper.updateSessionIfNeeded(session)

    val frame = try {
      session.update()
    } catch (e: SessionPausedException) {
      // The session is pausing, ignore this frame.
      return
    } catch (e: CameraNotAvailableException) {
      Log.e(TAG, "Camera not available during onDrawFrame", e)
      onSnackbarRequested?.invoke(activity.getString(R.string.camera_not_available))
      return
    }

    backgroundRenderer.updateDisplayGeometry(frame)
    backgroundRenderer.drawBackground(render)

    if (isHandTrackingEnabled) {
      val currentTime = System.currentTimeMillis()
      if (currentTime - lastHandDetectionTime > 120) {
        val handImage = frame.tryAcquireCameraImage()
        if (handImage != null) {
          lastHandDetectionTime = currentTime
          launch(Dispatchers.IO) {
            try {
              val bitmap = mlKitAnalyzer.convertYuv(handImage)
              val cameraId = session.cameraConfig.cameraId
              val imageRotation = displayRotationHelper.getCameraSensorToDisplayRotation(cameraId)
              val rotatedBitmap = ImageUtils.rotateBitmap(bitmap, imageRotation)
              val resultBundle = handLandmarkerHelper.detectImage(rotatedBitmap)
              launch(Dispatchers.Main) {
                if (resultBundle != null && resultBundle.results.isNotEmpty()) {
                  val res = resultBundle.results.first()
                  onHandLandmarkerResult?.invoke(res, resultBundle.inputImageHeight, resultBundle.inputImageWidth)
                  handHitTest(res, resultBundle.inputImageHeight, resultBundle.inputImageWidth)
                } else {
                  onHandLandmarkerResult?.invoke(null, 0, 0)
                  handHitTest(null, 0, 0)
                }
              }
            } catch (e: Exception) {
              Log.e(TAG, "Hand landmark detection error", e)
            } finally {
              handImage.close()
            }
          }
        }
      }
    } else {
      launch(Dispatchers.Main) {
        onHandLandmarkerResult?.invoke(null, 0, 0)
      }
    }

    val camera = frame.camera
    
    // Notify about tracking stability
    val isTracking = camera.trackingState == TrackingState.TRACKING
    val hasPoints = frame.acquirePointCloud().use { it.points.remaining() > 10 }
    onTrackingStateChanged?.invoke(isTracking && hasPoints)

    camera.getViewMatrix(viewMatrix, 0)
    camera.getProjectionMatrix(projectionMatrix, 0, 0.01f, 100.0f)
    Matrix.multiplyMM(viewProjectionMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

    if (camera.trackingState != TrackingState.TRACKING) {
      return
    }

    frame.acquirePointCloud().use { pointCloud ->
      pointCloudRender.drawPointCloud(render, pointCloud, viewProjectionMatrix)
    }

    if (scanButtonWasPressed) {
      scanButtonWasPressed = false
      val cameraImage = frame.tryAcquireCameraImage()
      if (cameraImage != null) {
        launch(Dispatchers.IO) {
          val cameraId = session.cameraConfig.cameraId
          val imageRotation = displayRotationHelper.getCameraSensorToDisplayRotation(cameraId)
          objectResults = currentAnalyzer.analyze(cameraImage, imageRotation)
          cameraImage.close()
        }
      }
    }

    val objects = objectResults
    if (objects != null) {
      objectResults = null
      Log.i(TAG, "$currentAnalyzer got objects: $objects")
      val anchors = objects.mapNotNull { obj ->
        val (atX, atY) = obj.centerCoordinate
        val anchor = createAnchor(atX.toFloat(), atY.toFloat(), frame) ?: return@mapNotNull null
        onObjectDetected?.invoke(obj.label, obj.thumbnail)
        ARLabeledAnchor(anchor, obj.label)
      }
      arLabeledAnchors.addAll(anchors)
      
      launch(Dispatchers.Main) {
        onResetEnabledChanged?.invoke(arLabeledAnchors.isNotEmpty())
        onScanningStateChanged?.invoke(false)
        when {
          objects.isEmpty() && currentAnalyzer == mlKitAnalyzer && !mlKitAnalyzer.hasCustomModel() ->
            onSnackbarRequested?.invoke(activity.getString(R.string.detection_no_results))
          objects.isEmpty() ->
            onSnackbarRequested?.invoke(activity.getString(R.string.classification_no_results))
          anchors.size != objects.size ->
            onSnackbarRequested?.invoke(activity.getString(R.string.anchoring_failed))
        }
      }
    }

    for (arDetectedObject in arLabeledAnchors) {
      val anchor = arDetectedObject.anchor
      if (anchor.trackingState != TrackingState.TRACKING) continue
      
      val displayLabel = displayNameProvider?.invoke(arDetectedObject.label) ?: arDetectedObject.label
      
      labelRenderer.draw(
        render,
        viewProjectionMatrix,
        anchor.pose,
        camera.pose,
        displayLabel
      )
      val arrowPose = anchor.pose.compose(Pose.makeTranslation(0f, 0.2f, 0f))
      objectRenderer.draw(render, viewMatrix, projectionMatrix, arrowPose, 0.05f * arrowSizeMultiplier, 0f, 90f, 0f)
    }

    // Hit Testing & Selection logic
    val tap = pendingTap
    if (tap != null) {
      pendingTap = null
      val (tx, ty) = tap
      var closestLabel: String? = null
      var minDistance = 100f

      synchronized(arLabeledAnchors) {
        for (arDetectedObject in arLabeledAnchors) {
          if (arDetectedObject.anchor.trackingState != TrackingState.TRACKING) continue
          val screenPos = worldToScreen(arDetectedObject.anchor.pose.translation)
          val distance = sqrt((screenPos.x - tx) * (screenPos.x - tx) + (screenPos.y - ty) * (screenPos.y - ty))
          if (distance < minDistance) {
            minDistance = distance
            closestLabel = arDetectedObject.label
          }
        }
      }
      launch(Dispatchers.Main) {
        onObjectSelected?.invoke(closestLabel)
      }
    }

    // Update position of selected object
    val selected = selectedLabel
    if (selected != null) {
      synchronized(arLabeledAnchors) {
        val anchor = arLabeledAnchors.find { it.label == selected && it.anchor.trackingState == TrackingState.TRACKING }
        if (anchor != null) {
          val screenPos = worldToScreen(anchor.anchor.pose.translation)
          launch(Dispatchers.Main) {
            onSelectedObjectPositionChanged?.invoke(screenPos)
          }
        } else {
          launch(Dispatchers.Main) {
            onSelectedObjectPositionChanged?.invoke(null)
          }
        }
      }
    }
  }

  fun Frame.tryAcquireCameraImage() = try {
    acquireCameraImage()
  } catch (e: NotYetAvailableException) {
    null
  }

  private val convertFloats = FloatArray(4)
  private val convertFloatsOut = FloatArray(4)

  fun createAnchor(xImage: Float, yImage: Float, frame: Frame): Anchor? {
    convertFloats[0] = xImage
    convertFloats[1] = yImage
    frame.transformCoordinates2d(
      Coordinates2d.IMAGE_PIXELS,
      convertFloats,
      Coordinates2d.VIEW,
      convertFloatsOut
    )

    val hits = frame.hitTest(convertFloatsOut[0], convertFloatsOut[1])
    val result = hits.getOrNull(0) ?: return null
    return result.trackable.createAnchor(result.hitPose)
  }
}

data class ARLabeledAnchor(val anchor: Anchor, val label: String)
