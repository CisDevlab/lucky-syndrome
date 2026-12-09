package app.luckysyndrome.engine

/**
 * Simulated money is stored as 64-bit satang ("minor units"). Never use floating point for balances.
 * Catalog amounts are whole simulated baht, so the importer multiplies by 100 exactly once.
 */
object Money {
    const val CATALOG_UNIT = "บาทจำลอง"
    const val MINOR_PER_BAHT = 100L

    /** Ceiling for one reward line; keeps a single bad content row from corrupting the ledger. */
    const val MAX_SINGLE_REWARD_MINOR = 1_000_000_000L * MINOR_PER_BAHT

    /** @throws IllegalArgumentException for unknown units, non-positive or out-of-range amounts. */
    fun toMinor(amount: Long, unit: String?): Long {
        require(unit == CATALOG_UNIT) { "unsupported unit: $unit" }
        require(amount > 0) { "amount must be positive: $amount" }
        val minor = try {
            Math.multiplyExact(amount, MINOR_PER_BAHT)
        } catch (e: ArithmeticException) {
            throw IllegalArgumentException("amount overflows minor units: $amount", e)
        }
        require(minor <= MAX_SINGLE_REWARD_MINOR) { "amount above catalog ceiling: $amount" }
        return minor
    }

    /** Checked accumulation for balances. */
    fun add(a: Long, b: Long): Long = Math.addExact(a, b)

    /** "1,200,000" or "1,200,000.50" — grouping with commas, satang only when non-zero. */
    fun format(minor: Long): String {
        val negative = minor < 0
        val abs = if (negative) -minor else minor
        val baht = abs / MINOR_PER_BAHT
        val satang = abs % MINOR_PER_BAHT
        val grouped = baht.toString().reversed().chunked(3).joinToString(",").reversed()
        val text = if (satang == 0L) grouped else "$grouped.${satang.toString().padStart(2, '0')}"
        return if (negative) "-$text" else text
    }
}
