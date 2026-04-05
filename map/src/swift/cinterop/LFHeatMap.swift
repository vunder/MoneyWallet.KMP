import UIKit
import MapKit
import CoreGraphics

/// A pure‑Swift port of the LFHeatMap Objective‑C implementation.
public struct LFHeatMap {

    // MARK: - Integer square‑root

    /// Integer square root – same algorithm as the Objective‑C implementation.
    /// Returns the floor of √x for non‑negative `x`; for negative values returns –1.
    private static func isqrt(_ x: Int) -> Int {
        // The large lookup table (as a Swift static array).
        // The array is identical to the one in the original code.
        let sqrttable: [Int] = [
            0, 16, 22, 27, 32, 35, 39, 42, 45, 48, 50, 53, 55, 57,
            59, 61, 64, 65, 67, 69, 71, 73, 75, 76, 78, 80, 81, 83,
            84, 86, 87, 89, 90, 91, 93, 94, 96, 97, 98, 99, 101, 102,
            103, 104, 106, 107, 108, 109, 110, 112, 113, 114, 115, 116, 117, 118,
            119, 120, 121, 122, 123, 124, 125, 126, 128, 128, 129, 130, 131, 132,
            133, 134, 135, 136, 137, 138, 139, 140, 141, 142, 143, 144, 144, 145,
            146, 147, 148, 149, 150, 150, 151, 152, 153, 154, 155, 155, 156, 157,
            158, 159, 160, 160, 161, 162, 163, 163, 164, 165, 166, 167, 167, 168,
            169, 170, 170, 171, 172, 173, 173, 174, 175, 176, 176, 177, 178, 178,
            179, 180, 181, 181, 182, 183, 183, 184, 185, 185, 186, 187, 187, 188,
            189, 189, 190, 191, 192, 192, 193, 193, 194, 195, 195, 196, 197, 197,
            198, 199, 199, 200, 201, 201, 202, 203, 203, 204, 204, 205, 206, 206,
            207, 208, 208, 209, 209, 210, 211, 211, 212, 212, 213, 214, 214, 215,
            215, 216, 217, 217, 218, 218, 219, 219, 220, 221, 221, 222, 222, 223,
            224, 224, 225, 225, 226, 226, 227, 227, 228, 229, 229, 230, 230, 231,
            231, 232, 232, 233, 234, 234, 235, 235, 236, 236, 237, 237, 238, 238,
            239, 240, 240, 241, 241, 242, 242, 243, 243, 244, 244, 245, 245, 246,
            246, 247, 247, 248, 248, 249, 249, 250, 250, 251, 251, 252, 252, 253,
            253, 254, 254, 255
        ]

        var xn: Int

        if x >= 0x10000 {
            if x >= 0x1000000 {
                if x >= 0x10000000 {
                    if x >= 0x40000000 {
                        xn = sqrttable[x >> 24] << 8
                    } else {
                        xn = sqrttable[x >> 22] << 7
                    }
                } else {
                    if x >= 0x4000000 {
                        xn = sqrttable[x >> 20] << 6
                    } else {
                        xn = sqrttable[x >> 18] << 5
                    }
                }

                xn = (xn + 1 + (x / xn)) >> 1
                xn = (xn + 1 + (x / xn)) >> 1

                return ((xn * xn) > x) ? (xn - 1) : xn
            } else {
                if x >= 0x100000 {
                    if x >= 0x400000 {
                        xn = sqrttable[x >> 16] << 4
                    } else {
                        xn = sqrttable[x >> 14] << 3
                    }
                } else {
                    if x >= 0x40000 {
                        xn = sqrttable[x >> 12] << 2
                    } else {
                        xn = sqrttable[x >> 10] << 1
                    }
                }

                xn = (xn + 1 + (x / xn)) >> 1
                return ((xn * xn) > x) ? (xn - 1) : xn
            }
        } else {
            if x >= 0x100 {
                if x >= 0x1000 {
                    if x >= 0x4000 {
                        xn = sqrttable[x >> 8] + 1
                    } else {
                        xn = (sqrttable[x >> 6] >> 1) + 1
                    }
                } else {
                    if x >= 0x400 {
                        xn = (sqrttable[x >> 4] >> 2) + 1
                    } else {
                        xn = (sqrttable[x >> 2] >> 3) + 1
                    }
                }

                return ((xn * xn) > x) ? (xn - 1) : xn
            } else {
                if x >= 0 {
                    return sqrttable[x] >> 4
                } else {
                    return -1          // negative argument
                }
            }
        }
    }

    // MARK: - Public API

    /// Build a heat‑map image for a `MKMapView`.
    /// - Parameters:
    ///   - mapView: The map view to render into.
    ///   - boost: Radius multiplier (float). 1.0 is the default radius.
    ///   - locations: An array of `CLLocation`s.
    ///   - weights: Optional array of weights (one per location).
    /// - Returns: `UIImage` of the heat‑map or `nil` on error.
    public static func heatMap(for mapView: MKMapView,
                               boost: Float,
                               locations: [CLLocation],
                               weights: [Float]?) -> UIImage? {

        guard !locations.isEmpty else {
            return nil
        }

        // Convert coordinates into pixel points relative to the map view.
        let points: [CGPoint] = locations.map {
            mapView.convert($0.coordinate, toPointTo: mapView)
        }

        return heatMap(with: mapView.bounds,
                       boost: boost,
                       points: points,
                       weights: weights)
    }

    /// The core heat‑map routine that works with a rectangle and an array of points.
    public static func heatMap(with rect: CGRect,
                               boost: Float,
                               points: [CGPoint],
                               weights: [Float]?) -> UIImage? {
        // Forward to the fully‑featured version with default flags.
        return heatMap(with: rect,
                       boost: boost,
                       points: points,
                       weights: weights,
                       weightsAdjustmentEnabled: false,
                       groupingEnabled: true)
    }

    /// Fully‑featured routine with the same semantics as the Objective‑C code.
    public static func heatMap(with rect: CGRect,
                               boost: Float,
                               points: [CGPoint],
                               weights: [Float]?,
                               weightsAdjustmentEnabled: Bool,
                               groupingEnabled: Bool) -> UIImage? {

        // ----- 1️⃣  Adjustment variables -----
        let weightSensitivity = 1.0            // Percent of max weight
        let weightBoostTo = 50.0               // Percent to boost least sensible weight to

        // ----- 2️⃣  Grouping variables -----
        let groupingThreshold = 10            // In pixels
        let peaksRemovalThreshold = 20        // > groupingThreshold
        let peaksRemovalFactor = 0.4          // 0 → none, 1 → all removed

        // ----- 3️⃣  Validation -----
        guard !points.isEmpty,
              rect.size.width > 0,
              rect.size.height > 0,
              (weights == nil || points.count == weights!.count)
        else {
            print("LFHeatMap: heatMapWithRect: incorrect arguments")
            return nil
        }

        let width = Int(rect.size.width)
        let height = Int(rect.size.height)

        // ---- 4️⃣  Radius & raw buffers ----
        let radius = Int(50 * boost)

        // RGBA array (UInt8) initialised to zero.
        var rgba = [UInt8](repeating: 0, count: width * height * 4)
        // Density array (Int32) initialised to zero.
        var density = [Int](repeating: 0, count: width * height)

        // ---- 5️⃣  Convert points to plain arrays for speed ----
        var pointX = [Int]()
        var pointY = [Int]()
        var weightPercent = [Int]()
        var pointWeight = [Float]()

        // Max weight (if any)
        var maxWeight: Float = 0

        for (idx, cgPoint) in points.enumerated() {
            let x = Int(cgPoint.x - rect.origin.x)
            let y = Int(cgPoint.y - rect.origin.y)

            // Out‑of‑range check – skip point
            if x < -radius || y < -radius || x >= width + radius || y >= height + radius {
                continue
            }

            pointX.append(x)
            pointY.append(y)

            if let w = weights?[idx] {
                pointWeight.append(w)
                if w > maxWeight {
                    maxWeight = w
                }
            } else {
                pointWeight.append(1.0) // placeholder; will be replaced below
            }
        }

        let pointsNum = pointX.count

        // ---- 6️⃣  Normalise weights to 0…100 (percent) ----
        if weights != nil {
            let absSensitivity = (maxWeight / 100.0) * Float(weightSensitivity)
            let absBoostTo = (maxWeight / 100.0) * Float(weightBoostTo)

            for i in 0..<pointsNum {
                var w = pointWeight[i]
                if weightsAdjustmentEnabled {
                    if w <= absSensitivity {
                        w *= absBoostTo / absSensitivity
                    } else {
                        w = absBoostTo + (w - absSensitivity) * ((maxWeight - absBoostTo) / (maxWeight - absSensitivity))
                    }
                }
                weightPercent.append(Int(100.0 * (w / maxWeight)))
            }
        } else {
            // No weights – all points get weight = 1
            weightPercent = Array(repeating: 1, count: pointsNum)
        }

        // ---- 7️⃣  Optional grouping & peaks filtering ----
        if groupingEnabled {
            var i = 0
            while i < pointsNum {
                guard weightPercent[i] > 0 else {
                    i += 1; continue
                }

                var j = i + 1
                while j < pointsNum {
                    guard weightPercent[j] > 0 else {
                        j += 1; continue
                    }

                    let dx = pointX[i] - pointX[j]
                    let dy = pointY[i] - pointY[j]
                    let dist = isqrt(dx * dx + dy * dy)

                    var clippedDist = dist
                    if clippedDist > peaksRemovalThreshold {
                        clippedDist = peaksRemovalThreshold
                    }

                    let k1 = 1.0 - peaksRemovalFactor
                    let k2 = peaksRemovalFactor

                    // Lowering peaks
                    weightPercent[i] = Int(
                        k1 * Double(weightPercent[i]) +
                            k2 * Double(weightPercent[i]) * (Double(clippedDist) / Double(peaksRemovalThreshold))
                    )

                    // Grouping
                    if dist <= groupingThreshold {
                        // Merge j into i
                        pointX[i] = (pointX[i] + pointX[j]) / 2
                        pointY[i] = (pointY[i] + pointY[j]) / 2
                        weightPercent[i] += weightPercent[j]
                        weightPercent[j] = -10            // mark as removed
                        i -= 1                            // re‑process new merged point
                        break
                    }

                    j += 1
                }
                i += 1
            }
        }

        // ---- 8️⃣  Populate density array ----
        for i in 0..<pointsNum where weightPercent[i] > 0 {
            let cx = pointX[i]
            let cy = pointY[i]
            let wp = weightPercent[i]

            var fromX = cx - radius
            var fromY = cy - radius
            var toX = cx + radius
            var toY = cy + radius

            fromX = max(0, fromX)
            fromY = max(0, fromY)
            toX = min(width, toX)
            toY = min(height, toY)

            for y in fromY..<toY {
                for x in fromX..<toX {
                    let d2 = (x - cx) * (x - cx) + (y - cy) * (y - cy)
                    var d = radius - isqrt(d2)
                    if d < 0 {
                        d = 0
                    }
                    density[y * width + x] += d * wp
                }
            }
        }

        // ---- 9️⃣  Find max density (for normalisation) ----
        guard let maxDensity = density.max(), maxDensity > 0 else {
            // No density – return a blank image
            return nil
        }

        // ---- 🔟  Render density into RGBA pixels ----
        for y in 0..<height {
            for x in 0..<width {
                let idx = y * width + x
                let d = density[idx]
                if d > 0 {
                    let densityNorm = Float(d) / Float(maxDensity)   // 0…1
                    let col = Int(densityNorm * 255.0)
                    let i = idx * 4
                    rgba[i] = UInt8(col)         // R
                    rgba[i + 3] = UInt8(col)         // Alpha
                    if densityNorm >= 0.75 {
                        rgba[i + 1] = UInt8(col)     // G
                    } else if densityNorm >= 0.5 {
                        rgba[i + 1] = UInt8((densityNorm - 0.5) * 255.0 * 3.0)
                    }
                    if densityNorm >= 0.8 {
                        rgba[i + 2] = UInt8((densityNorm - 0.8) * 255.0 * 5.0)
                    }
                }
            }
        }

        // ---- 1️⃣1️⃣  Create UIImage from raw RGBA buffer ----
        guard let colorSpace = CGColorSpace(name: CGColorSpace.sRGB) else {
            return nil
        }

        guard let dataProvider = CGDataProvider(data: NSData(bytes: &rgba, length: rgba.count)) else {
            return nil
        }

        guard let cgImage = CGImage(
            width: width,
            height: height,
            bitsPerComponent: 8,
            bitsPerPixel: 32,
            bytesPerRow: width * 4,
            space: colorSpace,
            bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
            provider: dataProvider,
            decode: nil,
            shouldInterpolate: false,
            intent: .defaultIntent)
        else {
            return nil
        }

        return UIImage(cgImage: cgImage)
    }
}
