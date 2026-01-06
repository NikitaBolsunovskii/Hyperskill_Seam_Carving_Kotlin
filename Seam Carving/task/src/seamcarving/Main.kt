package seamcarving

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.util.PriorityQueue
import javax.imageio.ImageIO
import kotlin.collections.set
import kotlin.math.pow
import kotlin.math.sqrt

fun main(args: Array<String>) {

    if (args.size != 8) {
        println("Usage: java -jar seamcarving.jar -in <in image file> -out <out image file> -width <width> -height <height>")
        return
    }

    val inputFile = File(args[1])
    if (!inputFile.exists()) return
    val widthToReduce = args[5].toInt()
    val heightToReduce = args[7].toInt()
    val inImage = ImageIO.read(inputFile)
    val outImage = inImage.reducedBy(widthToReduce, heightToReduce)
    ImageIO.write(outImage, "png", File(args[3]))
}

private fun BufferedImage.reducedBy(widthToReduce: Int, heightToReduce: Int): BufferedImage {
    var result = this
    repeat(widthToReduce){
        result = result.reducedHorizontally()
    }
    repeat(heightToReduce){
        result = result.reducedVertically()
    }
    return result
}

private fun BufferedImage.reducedVertically(): BufferedImage {
    val result = BufferedImage(this.width, this.height - 1, BufferedImage.TYPE_INT_RGB)
    val hs = horizontalSeam(this.energyMap(), this.width, this.height)
    for ((x, y) in hs) {
        for (yr in 0 until y) {
            result.setRGB(x, yr, this.getRGB(x, yr))
        }
        for (yr in y + 1 until this.height) {
            result.setRGB(x, yr - 1, this.getRGB(x, yr))
        }
    }
    return result
}

private fun BufferedImage.reducedHorizontally(): BufferedImage {
    val result = BufferedImage(this.width - 1, this.height, BufferedImage.TYPE_INT_RGB)
    val vs = verticalSeam(this.energyMap(), this.width, this.height)
    for ((x, y) in vs) {
        for (xr in 0 until x) {
            result.setRGB(xr, y, this.getRGB(xr, y))
        }
        for (xr in x + 1 until this.width) {
            result.setRGB(xr - 1, y, this.getRGB(xr, y))
        }
    }
    return result
}

fun BufferedImage.colorPath(path: List<Pair<Int, Int>>, color: Color) {
    for (pixel in path) {
        this.setRGB(pixel.first, pixel.second, color.rgb)
    }
}

fun verticalSeam(
    imageEnergyMap: MutableMap<Pair<Int, Int>, Double>,
    width: Int,
    height: Int
): List<Pair<Int, Int>> {

    // Adding virtual lines of pixels to the energy map.
    for (x in 0 until width) {
        imageEnergyMap[Pair(x, -1)] = 0.0
        imageEnergyMap[Pair(x, height)] = 0.0
    }

    val start = Pair(0, -1)
    val end = Pair(width - 1, height)

    val dist = mutableMapOf<Pair<Int, Int>, Double>()
    val prev = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>?>()

    for (node in imageEnergyMap.keys) {
        dist[node] = Double.POSITIVE_INFINITY
        prev[node] = null
    }

    dist[start] = 0.0

    val pq = PriorityQueue<Pair<Pair<Int, Int>, Double>>(
        compareBy { it.second }
    )
    pq.add(start to 0.0)

    while (pq.isNotEmpty()) {
        val (current, currentDist) = pq.poll()

        if (currentDist > dist.getValue(current)) continue
        if (current == end) break

        val (x, y) = current

        val deltasX = listOf(-1, 0, 1)
        val deltasY = if (y == -1 || y == height) listOf(0, 1) else listOf(1)
        for (dx in deltasX) {
            for (dy in deltasY) {

                if (dx == 0 && dy == 0) continue

                val next = Pair(x + dx, y + dy)
                val energy = imageEnergyMap[next] ?: continue

                val newDist = currentDist + energy
                if (newDist < dist.getValue(next)) {
                    dist[next] = newDist
                    prev[next] = current
                    pq.add(next to newDist)
                }
            }
        }
    }

    // Reconstruct path
    val path = mutableListOf<Pair<Int, Int>>()
    var curr: Pair<Int, Int>? = end
    while (curr != null) {
        path.add(curr)
        curr = prev[curr]
    }

    return path.reversed().filter { it.second in 0 until height }
}

fun horizontalSeam(
    imageEnergyMap: MutableMap<Pair<Int, Int>, Double>,
    width: Int,
    height: Int
): List<Pair<Int, Int>> {

    // Adding virtual lines of pixels to the energy map.
    for (y in 0 until height) {
        imageEnergyMap[Pair(-1, y)] = 0.0
        imageEnergyMap[Pair(width, y)] = 0.0
    }

    val start = Pair(-1, 0)
    val end = Pair(width, height - 1)

    val dist = mutableMapOf<Pair<Int, Int>, Double>()
    val prev = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>?>()

    for (node in imageEnergyMap.keys) {
        dist[node] = Double.POSITIVE_INFINITY
        prev[node] = null
    }

    dist[start] = 0.0

    val pq = PriorityQueue<Pair<Pair<Int, Int>, Double>>(
        compareBy { it.second }
    )
    pq.add(start to 0.0)

    while (pq.isNotEmpty()) {
        val (current, currentDist) = pq.poll()

        if (currentDist > dist.getValue(current)) continue
        if (current == end) break

        val (x, y) = current

        val deltasY = listOf(-1, 0, 1)
        val deltasX = if (x == -1 || x == width) listOf(0, 1) else listOf(1)
        for (dx in deltasX) {
            for (dy in deltasY) {

                if (dx == 0 && dy == 0) continue

                val next = Pair(x + dx, y + dy)
                val energy = imageEnergyMap[next] ?: continue

                val newDist = currentDist + energy
                if (newDist < dist.getValue(next)) {
                    dist[next] = newDist
                    prev[next] = current
                    pq.add(next to newDist)
                }
            }
        }
    }

    // Reconstruct path
    val path = mutableListOf<Pair<Int, Int>>()
    var curr: Pair<Int, Int>? = end
    while (curr != null) {
        path.add(curr)
        curr = prev[curr]
    }

    return path.reversed().filter { it.first in 0 until width }
}

private fun BufferedImage.energyVisualized(): BufferedImage {

    val result = BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_RGB)

    val energyMap = this.energyMap()
    val maxEnergy = energyMap.values.maxOrNull() ?: 0.0

    for (x in 0 until result.width) {
        for (y in 0 until result.height) {
            val intensity = (255.0 * (energyMap[Pair(x, y)] ?: 0.0) / maxEnergy).toInt()
            val newColor = Color(intensity, intensity, intensity)
            result.setRGB(x, y, newColor.rgb)
        }
    }

    return result
}

private fun BufferedImage.energyMap(): MutableMap<Pair<Int, Int>, Double> {
    val energyMap = mutableMapOf<Pair<Int, Int>, Double>()
    for (x in 0 until this.width) {
        for (y in 0 until this.height) {
            val neighboursXColors = this.neighbouringPixelsX(Pair(x, y)).map { Color(this.getRGB(it.first, it.second)) }
            val neighboursYColors = this.neighbouringPixelsY(Pair(x, y)).map { Color(this.getRGB(it.first, it.second)) }
            val pixelEnergy = sqrt(
                colorsDeltaSquared(
                    neighboursYColors.first(),
                    neighboursYColors.last()
                ) + colorsDeltaSquared(
                    neighboursXColors.first(),
                    neighboursXColors.last()
                )
            )
            energyMap[Pair(x, y)] = pixelEnergy
        }
    }
    return energyMap
}

private fun BufferedImage.neighbouringPixelsX(pixel: Pair<Int, Int>): List<Pair<Int, Int>> {

    val x = pixel.first
    val y = pixel.second

    if (x == 0) {
        return listOf(Pair(2, y), Pair(0, y))
    }

    if (x == this.width - 1) {
        return listOf(Pair(this.width - 3, y), Pair(this.width - 1, y))
    }

    val left = Pair(x - 1, y)
    val right = Pair(x + 1, y)

    return listOf(left, right)

}

private fun BufferedImage.neighbouringPixelsY(pixel: Pair<Int, Int>): List<Pair<Int, Int>> {

    val x = pixel.first
    val y = pixel.second

    if (y == 0) {
        return listOf(Pair(x, 2), Pair(x, 0))
    }

    if (y == this.height - 1) {
        return listOf(Pair(x, this.height - 3), Pair(x, this.height - 1))
    }

    val ceil = Pair(x, y - 1)
    val floor = Pair(x, y + 1)

    return listOf(ceil, floor)

}

private fun colorsDeltaSquared(first: Color, second: Color): Double {
    return (first.red - second.red).toDouble().pow(2) + (first.green - second.green).toDouble()
        .pow(2) + (first.blue - second.blue).toDouble().pow(2)
}

private fun BufferedImage.invert() {

    for (x in 0 until this.width) {
        for (y in 0 until this.height) {
            val rgba = this.getRGB(x, y)
            val color = Color(rgba, false)
            val newColor = invertColor(color)
            this.setRGB(x, y, newColor.rgb)
        }
    }

}

private fun invertColor(color: Color): Color {
    return Color(255 - color.red, 255 - color.green, 255 - color.blue)
}