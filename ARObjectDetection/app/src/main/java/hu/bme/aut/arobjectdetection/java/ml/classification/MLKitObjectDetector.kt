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

package hu.bme.aut.arobjectdetection.java.ml.classification

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Bitmap.createBitmap
import android.graphics.Bitmap.createScaledBitmap
import android.media.Image
import com.google.mlkit.common.model.LocalModel
import hu.bme.aut.arobjectdetection.java.ml.classification.utils.ImageUtils
import hu.bme.aut.arobjectdetection.java.ml.classification.utils.VertexUtils.rotateCoordinates
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.custom.CustomObjectDetectorOptions
import kotlinx.coroutines.tasks.asDeferred

/**
 * Analyzes an image using ML Kit.
 */
class MLKitObjectDetector(context: Activity) : ObjectDetector(context) {
  // To use a custom model, follow steps on https://developers.google.com/ml-kit/vision/object-detection/custom-models/android.
  val model = LocalModel.Builder().setAssetFilePath("mobilenet_v2.tflite").build()
  val builder = CustomObjectDetectorOptions.Builder(model)

  override val modelName: String = "Mobilenet"
  override val modelVersion: String = "2"

  // For the ML Kit default model, use the following:
  // val builder = ObjectDetectorOptions.Builder()

  private val options = builder
    .setDetectorMode(CustomObjectDetectorOptions.SINGLE_IMAGE_MODE)
    .enableClassification()
    .enableMultipleObjects()
    .build()
  private val detector = ObjectDetection.getClient(options)

  override suspend fun analyze(image: Image, imageRotation: Int): List<DetectedObjectResult> {
    // `image` is in YUV (https://developers.google.com/ar/reference/java/com/google/ar/core/Frame#acquireCameraImage()),
    val convertYuv = convertYuv(image)
    return analyzeBitmap(convertYuv, imageRotation)
  }

  override suspend fun analyzeBitmap(bitmap: Bitmap, imageRotation: Int): List<DetectedObjectResult> {
    // The model performs best on upright images, so rotate it.
    val rotatedImage = ImageUtils.rotateBitmap(bitmap, imageRotation)

    val inputImage = InputImage.fromBitmap(rotatedImage, 0)

    val mlKitDetectedObjects = detector.process(inputImage).asDeferred().await()
    return mlKitDetectedObjects.mapNotNull { obj ->
      val bestLabel = obj.labels.maxByOrNull { label -> label.confidence } ?: return@mapNotNull null
      val coords = obj.boundingBox.exactCenterX().toInt() to obj.boundingBox.exactCenterY().toInt()
      val rotatedCoordinates = coords.rotateCoordinates(rotatedImage.width, rotatedImage.height, imageRotation)
      
      // Generate thumbnail
      val box = obj.boundingBox
      val left = box.left.coerceAtLeast(0).toInt()
      val top = box.top.coerceAtLeast(0).toInt()
      val width = box.width().toInt().coerceAtMost(rotatedImage.width - left)
      val height = box.height().toInt().coerceAtMost(rotatedImage.height - top)
      
      val thumbnail = if (width > 0 && height > 0) {
          val crop = createBitmap(rotatedImage, left, top, width, height)
          val scale = 256f / maxOf(width, height).coerceAtLeast(1)
          if (scale < 1f) {
              createScaledBitmap(crop, (width * scale).toInt(), (height * scale).toInt(), true)
          } else {
              crop
          }
      } else null

      DetectedObjectResult(bestLabel.confidence, bestLabel.text, rotatedCoordinates, thumbnail)
    }
  }

  @Suppress("USELESS_IS_CHECK")
  fun hasCustomModel() = builder is CustomObjectDetectorOptions.Builder
}