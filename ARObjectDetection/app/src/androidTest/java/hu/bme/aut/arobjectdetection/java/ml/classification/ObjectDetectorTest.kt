/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ml.classification

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.bme.aut.arobjectdetection.java.ml.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class ObjectDetectorTest {

    data class TestCase(val fileName: String, val expectedLabel: String)

    @Test
    fun testMultipleImagesAndStrictLabelAssertion() {
        val testCases = listOf(
            TestCase("test_images/lamp.jpg", "table lamp"),
            TestCase("test_images/shoe.jpg", "running shoe"),
            TestCase("test_images/notebook.jpg", "notebook"),
            TestCase("test_images/mouse.jpg", "mouse"),
            TestCase("test_images/notebook_lampshade.jpg", "lampshade"),
            TestCase("test_images/office.jpg", "desk"),
            TestCase("test_images/store.jpg", "sweatshirt"),
            TestCase("test_images/bedroom.jpg", "pot")
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                runBlocking {
                    val detector = MLKitObjectDetector(activity)

                    for (testCase in testCases) {
                        val bitmap = try {
                            activity.assets.open(testCase.fileName).use { inputStream ->
                                Log.d("ObjectDetectorTest", "SUCCESS: Loaded ${testCase.fileName} from assets.")
                                BitmapFactory.decodeStream(inputStream)
                            }
                        } catch (_: IOException) {
                            Log.w("ObjectDetectorTest", "WARNING: ${testCase.fileName} not found in assets. Skipping this test case.")
                            null
                        }

                        if (bitmap != null) {
                            val results = detector.analyzeBitmap(bitmap, 0)
                            assertNotNull(results)

                            if (results.isEmpty()) {
                                Log.w("ObjectDetectorTest", "No objects detected in ${testCase.fileName}.")
                            } else {
                                results.forEach { result ->
                                    Log.d("ObjectDetectorTest", "Image ${testCase.fileName} -> Detected: '${result.label}' with confidence ${result.confidence}")
                                }
                            }

                            // Strict validation: Verify if the expected label was recognized by the model
                            val matched = results.any { it.label.equals(testCase.expectedLabel, ignoreCase = true) }
                            assertTrue(
                                "Model should detect expected label '${testCase.expectedLabel}' in ${testCase.fileName}",
                                matched
                            )
                        }
                    }
                }
            }
        }
    }
}
