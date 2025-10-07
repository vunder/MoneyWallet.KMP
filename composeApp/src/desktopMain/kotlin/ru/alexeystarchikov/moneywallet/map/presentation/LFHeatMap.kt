package ru.alexeystarchikov.moneywallet.map.presentation

import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import java.awt.geom.Point2D

object LFHeatMap {
    fun heatMapForRectangle(
        rect: java.awt.Rectangle,
        boost: Double,
        points: List<TransactionInfo>?,
        info2Point: (TransactionInfo) -> Point2D,
        weightsAdjustmentEnabled: Boolean,
        groupingEnabled: Boolean
    ): ByteArray? {
        Log.d("LFHeatMap", "heatMapForRectangle $rect ${points?.size}")
        // Adjustment variables for weights adjustment
        val weightSensitivity = 1f // Percents from maximum weight
        val weightBoostTo = 50f // Percents to boost least sensible weight to

        // Adjustment variables for grouping
        val groupingThreshold =
            10  // Increasing this will improve performance with less accuracy. Negative will disable grouping
        val peaksRemovalThreshold = 20 // Should be greater than groupingThreshold
        val peaksRemovalFactor =
            0.4f // Should be from 0 (no peaks removal) to 1 (peaks are completely lowered to zero)

        if (points == null || rect.width <= 0 || rect.height <= 0) {
            // NSLog(@"LFHeatMap: heatMapWithRect: incorrect arguments")
            return null
        }

        val width = rect.width.toInt()
        val height = rect.height.toInt()
        val radius = (50 * boost).toInt()

        // RGBA array is initialized with 0s
        val rgba = ByteArray(width * height * 4)
        val density = IntArray(width * height)

        // Step 1
        // Copy points into plain array (plain array iteration is faster than accessing NSArray objects)
        val pointsNum = points.size
        val pointX = IntArray(pointsNum)
        val pointY = IntArray(pointsNum)
        val pointWeightPercent = DoubleArray(pointsNum)
        val pointWeight = DoubleArray(pointsNum)
        var maxWeight = 0.0

        var i = 0
        var j = 0
        for (pv in points) {
            val pointValue = info2Point(pv)
            pointX[i] = (pointValue.x - rect.x).toInt()
            pointY[i] = (pointValue.y - rect.y).toInt()

            // Filter out of range points
            if (pointX[i] < 0 - radius ||
                pointY[i] < 0 - radius ||
                pointX[i] >= rect.width + radius ||
                pointY[i] >= rect.height + radius
            ) {
                // Do not increment i, to replace this point in next iteration (or drop if it is last one)
                // but increment j to leave consistency when accessing weights
                j++
                continue
            }

            // Fill weights if available
            pointWeight[i] = 1.0//pointValue.weight //!!!
            if (maxWeight < pointWeight[i]) {
                maxWeight = pointWeight[i]
            }

            i++
            j++
        }

        // Step 1.5
        // Normalize weights to be 0 .. 100 (like percents)
        val absWeightSensitivity = (maxWeight / 100.0) * weightSensitivity
        val absWeightBoostTo = (maxWeight / 100.0) * weightBoostTo
        for (k in 0 until pointsNum) {
            if (weightsAdjustmentEnabled) {
                if (pointWeight[k] <= absWeightSensitivity) {
                    pointWeight[k] *= absWeightBoostTo / absWeightSensitivity
                } else {
                    pointWeight[k] =
                        absWeightBoostTo + (pointWeight[k] - absWeightSensitivity) * ((maxWeight - absWeightBoostTo) / (maxWeight - absWeightSensitivity))
                }
            }
            pointWeightPercent[k] = 100.0 * (pointWeight[k] / maxWeight)
        }

        // Step 1.75 (optional)
        // Grouping and filtering bunches of points in same location
        if (groupingEnabled) {
            groupPoints(
                groupingThreshold,
                peaksRemovalThreshold,
                peaksRemovalFactor,
                pointsNum,
                pointX,
                pointY,
                pointWeightPercent
            )
        }

        // Step 2
        // Fill density info. Density is calculated around each point
        for (k in 0 until pointsNum) {
            if (pointWeightPercent[k] > 0) {
                val fromX = Math.max(0, pointX[k] - radius)
                val fromY = Math.max(0, pointY[k] - radius)
                val toX = Math.min(width, pointX[k] + radius)
                val toY = Math.min(height, pointY[k] + radius)

                for (y in fromY until toY) {
                    for (x in fromX until toX) {
                        val currentDistance =
                            (x - pointX[k]) * (x - pointX[k]) + (y - pointY[k]) * (y - pointY[k])
                        val currentDensity = radius - Helpers.iSqrt(currentDistance)
                        val densityValue = Math.max(0, currentDensity) * pointWeightPercent[k]
                        density[y * width + x] += densityValue.toInt()
                    }
                }
            }
        }

        // Step 2.5
        // Find max density (doing this in step 2 will have less performance)
        var maxDensity = density[0]
        for (k in 1 until width * height) {
            if (maxDensity < density[k]) {
                maxDensity = density[k]
            }
        }

        // Step 3
        // Render density info into raw RGBA pixels
        var index = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (density[index] > 0) {
                    val indexOrigin = 4 * index
                    // Normalize density to 0..1
                    val floatDensity = density[index].toFloat() / maxDensity.toFloat()

                    // Red and alpha component
                    rgba[indexOrigin] = (floatDensity * 255).toInt().toByte()
                    rgba[indexOrigin + 3] = rgba[indexOrigin]

                    // Green component
                    when {
                        floatDensity >= 0.75f -> rgba[indexOrigin + 1] = rgba[indexOrigin]
                        floatDensity >= 0.5f -> rgba[indexOrigin + 1] =
                            ((floatDensity - 0.5f) * 255 * 3).toInt().toByte()

                        else -> rgba[indexOrigin + 1] = 0
                    }

                    // Blue component
                    if (floatDensity >= 0.8f) {
                        rgba[indexOrigin + 2] = ((floatDensity - 0.8f) * 255 * 5).toInt().toByte()
                    }
                }
                index++
            }
        }

        return rgba
    }

    private fun groupPoints(
        groupingThreshold: Int,
        peaksRemovalThreshold: Int,
        peaksRemovalFactor: Float,
        pointsNum: Int,
        pointX: IntArray,
        pointY: IntArray,
        pointWeightPercent: DoubleArray
    ) {
        var i = 0
        while (i < pointsNum) {
            if (pointWeightPercent[i] > 0) {
                for (j in i + 1 until pointsNum) {
                    if (pointWeightPercent[j] > 0) {
                        val currentDistance = Helpers.iSqrt(
                            (pointX[i] - pointX[j]) * (pointX[i] - pointX[j]) +
                                    (pointY[i] - pointY[j]) * (pointY[i] - pointY[j])
                        )

                        val adjustedDistance = if (currentDistance > peaksRemovalThreshold) {
                            peaksRemovalThreshold
                        } else {
                            currentDistance
                        }

                        val k1 = 1 - peaksRemovalFactor
                        val k2 = peaksRemovalFactor

                        // Lowering peaks
                        pointWeightPercent[i] = k1 * pointWeightPercent[i] +
                                k2 * pointWeightPercent[i] * (adjustedDistance.toFloat() / peaksRemovalThreshold.toFloat())

                        // Performing grouping if two points are closer than groupingThreshold
                        if (adjustedDistance <= groupingThreshold) {
                            // Merge i and j points. Store result in [i], remove [j]
                            pointX[i] = (pointX[i] + pointX[j]) / 2
                            pointY[i] = (pointY[i] + pointY[j]) / 2
                            pointWeightPercent[i] = pointWeightPercent[i] + pointWeightPercent[j]

                            // pointWeightPercent[j] is set negative to be avoided
                            pointWeightPercent[j] = -10.0

                            // Repeat again for new point
                            i--
                            break
                        }
                    }
                }
            }
            ++i
        }
    }
}
