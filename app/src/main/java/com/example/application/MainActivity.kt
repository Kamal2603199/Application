package com.example.application

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.IOException
import android.widget.Button
import androidx.exifinterface.media.ExifInterface

class MainActivity : AppCompatActivity() {
    var eyeState: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        var text1: TextView = findViewById(R.id.text1)
        val image: ImageView = findViewById(R.id.imageView2)
        val button: Button = findViewById(R.id.eyestate)
        val image_name = "Both_eyes_are_open.jpg"

        // ✅ Use new fixed function that corrects rotation
        val bitmap: Bitmap? = assetsToBitmapFixed(image_name)
        bitmap?.apply { image.setImageBitmap(this) }

        button.setOnClickListener {
            val highAccuracyOpts = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                .build()
            val classifier = FaceDetection.getClient(highAccuracyOpts)
            val input_image = InputImage.fromBitmap(bitmap!!, 0) // ✅ 0 because bitmap is already rotated correctly
            classifier.process(input_image).addOnSuccessListener { faces ->
                findEyeState(faces, text1)
            }.addOnFailureListener { e -> }
        }
    }

    // ✅ NEW FUNCTION - reads EXIF and rotates bitmap correctly
    fun assetsToBitmapFixed(imagename: String): Bitmap? {
        return try {
            // Step 1: Decode the bitmap
            val bitmap = assets.open(imagename).use {
                BitmapFactory.decodeStream(it)
            }

            // Step 2: Read EXIF rotation data
            val exif = assets.open(imagename).use {
                ExifInterface(it)
            }
            val rotation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            // Step 3: Convert EXIF orientation to degrees
            val degrees = when (rotation) {
                ExifInterface.ORIENTATION_ROTATE_90  -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            // Step 4: Rotate bitmap if needed
            if (degrees != 0f) {
                val matrix = Matrix()
                matrix.postRotate(degrees)
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }

        } catch (e: IOException) {
            null
        }
    }

    fun findEyeState(faces: List<Face>, text1: TextView) {
        for (face in faces) {
            val leftEyeIsOpen = face.leftEyeOpenProbability
            val rightEyeIsOpen = face.rightEyeOpenProbability
            if (leftEyeIsOpen != null && rightEyeIsOpen != null) {
                if (leftEyeIsOpen > 0.5) {
                    eyeState = if (rightEyeIsOpen > 0.5) {
                        "Both Eyes are Open 😃"
                    } else {
                        "Left Eye is Open 😉"
                    }
                } else if (rightEyeIsOpen > 0.5) {
                    eyeState = "Right Eye is Open 😜"
                } else {
                    eyeState = "Both Eyes are Closed 😌"
                }
            }
            text1.text = eyeState
        }
    }

    // Keep old function if needed elsewhere
    fun Context.assetsToBitmap(imagename: String): Bitmap? {
        return try {
            with(assets.open(imagename)) { BitmapFactory.decodeStream(this) }
        } catch (e: IOException) { null }
    }
}