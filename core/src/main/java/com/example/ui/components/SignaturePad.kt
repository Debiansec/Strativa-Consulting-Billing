package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StrativaBluePrimary
import com.example.ui.theme.StrativaWhite

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SignaturePad(
    modifier: Modifier = Modifier,
    onSignatureCaptured: (Bitmap) -> Unit
) {
    val paths = remember { mutableStateListOf<List<Offset>>() }
    var currentPath by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StrativaWhite)
            .border(1.dp, androidx.compose.ui.graphics.Color.LightGray, RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(StrativaWhite)
                .pointerInteropFilter { event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            currentPath = listOf(Offset(event.x, event.y))
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            currentPath = currentPath + Offset(event.x, event.y)
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (currentPath.isNotEmpty()) {
                                paths.add(currentPath)
                                currentPath = emptyList()
                            }
                            true
                        }
                        else -> false
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Draw completed paths
                paths.forEach { path ->
                    for (i in 0 until path.size - 1) {
                        drawLine(
                            color = androidx.compose.ui.graphics.Color.Black,
                            start = path[i],
                            end = path[i + 1],
                            strokeWidth = 4f
                        )
                    }
                }
                // Draw active path
                if (currentPath.size > 1) {
                    for (i in 0 until currentPath.size - 1) {
                        drawLine(
                            color = androidx.compose.ui.graphics.Color.Black,
                            start = currentPath[i],
                            end = currentPath[i + 1],
                            strokeWidth = 4f
                        )
                    }
                }
            }
            
            if (paths.isEmpty() && currentPath.isEmpty()) {
                Text(
                    text = "Sign here inside the box",
                    color = androidx.compose.ui.graphics.Color.LightGray,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = {
                    paths.clear()
                    currentPath = emptyList()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = androidx.compose.ui.graphics.Color.LightGray,
                    contentColor = androidx.compose.ui.graphics.Color.DarkGray
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text("Clear")
            }

            Button(
                onClick = {
                    if (paths.isNotEmpty()) {
                        val bitmap = Bitmap.createBitmap(400, 150, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)

                        val paint = Paint().apply {
                            color = Color.BLACK
                            strokeWidth = 4f
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            isAntiAlias = true
                        }

                        val allPoints = paths.flatten()
                        if (allPoints.isNotEmpty()) {
                            val minX = allPoints.minOf { it.x }
                            val maxX = allPoints.maxOf { it.x }
                            val minY = allPoints.minOf { it.y }
                            val maxY = allPoints.maxOf { it.y }

                            val dx = maxX - minX
                            val dy = maxY - minY

                            val scaleX = if (dx > 0) 360f / dx else 1f
                            val scaleY = if (dy > 0) 120f / dy else 1f
                            val scale = minOf(scaleX, scaleY)

                            paths.forEach { path ->
                                val androidPath = android.graphics.Path()
                                path.forEachIndexed { index, pt ->
                                    val sx = 20f + (pt.x - minX) * scale
                                    val sy = 15f + (pt.y - minY) * scale
                                    if (index == 0) {
                                        androidPath.moveTo(sx, sy)
                                    } else {
                                        androidPath.lineTo(sx, sy)
                                    }
                                }
                                canvas.drawPath(androidPath, paint)
                            }
                        }
                        onSignatureCaptured(bitmap)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = StrativaBluePrimary,
                    contentColor = StrativaWhite
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.height(36.dp),
                enabled = paths.isNotEmpty()
            ) {
                Text("Confirm Signature")
            }
        }
    }
}
