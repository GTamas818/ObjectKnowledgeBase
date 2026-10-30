/*
 * Copyright 2022 The TensorFlow Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *             http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package hu.bme.aut.arobjectdetection.java.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.max

class OverlayView(context: Context?, attrs: AttributeSet?) :
    View(context, attrs) {

    private var results: HandLandmarkerResult? = null
    private var linePaint = Paint()
    private var pointPaint = Paint()
    private var specialPointPaint = Paint()

    private var scaleFactor: Float = 1f
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1
    private var dx: Float = 0f
    private var dy: Float = 0f

    init {
        initPaints()
    }

    fun clear() {
        results = null
        linePaint.reset()
        pointPaint.reset()
        invalidate()
        initPaints()
    }

    private fun initPaints() {
        linePaint.color = Color.GREEN
        linePaint.strokeWidth = LANDMARK_STROKE_WIDTH
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeCap = Paint.Cap.ROUND

        pointPaint.color = Color.YELLOW
        pointPaint.style = Paint.Style.FILL

        specialPointPaint.color = Color.rgb(255, 165, 0) // Orange for index finger tip
        specialPointPaint.style = Paint.Style.FILL
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        results?.let { handLandmarkerResult ->
            for (landmark in handLandmarkerResult.landmarks()) {
                for ((index, normalizedLandmark) in landmark.withIndex()) {
                    val cx = normalizedLandmark.x() * imageWidth * scaleFactor + dx
                    val cy = normalizedLandmark.y() * imageHeight * scaleFactor + dy
                    if (index == 8) { // Index finger tip
                        canvas.drawCircle(cx, cy, SPECIAL_POINT_RADIUS, specialPointPaint)
                    } else {
                        canvas.drawCircle(cx, cy, POINT_RADIUS, pointPaint)
                    }
                }

                HandLandmarker.HAND_CONNECTIONS.forEach {
                    canvas.drawLine(
                        landmark.get(it!!.start()).x() * imageWidth * scaleFactor + dx,
                        landmark.get(it.start()).y() * imageHeight * scaleFactor + dy,
                        landmark.get(it.end()).x() * imageWidth * scaleFactor + dx,
                        landmark.get(it.end()).y() * imageHeight * scaleFactor + dy,
                        linePaint
                    )
                }
            }
        }
    }

    fun setResults(
        handLandmarkerResults: HandLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int
    ) {
        results = handLandmarkerResults

        this.imageHeight = imageHeight
        this.imageWidth = imageWidth

        val scaleX = width * 1f / imageWidth
        val scaleY = height * 1f / imageHeight
        scaleFactor = max(scaleX, scaleY)

        dx = (width - imageWidth * scaleFactor) / 2f
        dy = (height - imageHeight * scaleFactor) / 2f

        invalidate()
    }

    companion object {
        private const val LANDMARK_STROKE_WIDTH = 6F
        private const val POINT_RADIUS = 12F
        private const val SPECIAL_POINT_RADIUS = 16F
    }
}