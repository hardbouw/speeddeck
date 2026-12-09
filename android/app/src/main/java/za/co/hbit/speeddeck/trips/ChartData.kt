package za.co.hbit.speeddeck.trips

data class ChartSample(val elapsedMillis: Long, val speedMps: Float)

/** Reduces a long trip to about [maxPoints] samples, keeping each slice's lowest and highest speed. */
fun downsample(samples: List<ChartSample>, maxPoints: Int = 500): List<ChartSample> {
    if (samples.size <= maxPoints) return samples
    val buckets = maxPoints / 2
    val out = ArrayList<ChartSample>(buckets * 2)
    for (b in 0 until buckets) {
        val from = (b.toLong() * samples.size / buckets).toInt()
        val to = ((b + 1L) * samples.size / buckets).toInt()
        if (from >= to) continue
        val slice = samples.subList(from, to)
        val low = slice.minBy { it.speedMps }
        val high = slice.maxBy { it.speedMps }
        if (low === high) {
            out.add(low)
        } else if (low.elapsedMillis <= high.elapsedMillis) {
            out.add(low); out.add(high)
        } else {
            out.add(high); out.add(low)
        }
    }
    return out
}
