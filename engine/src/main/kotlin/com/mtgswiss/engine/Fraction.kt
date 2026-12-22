package com.mtgswiss.engine

import kotlin.math.roundToInt

/**
 * An exact non-negative rational number. Tiebreakers are compared with these so that
 * two players are only tied when their rates are truly equal, not when two doubles
 * happen to round the same way.
 */
class Fraction private constructor(val numerator: Long, val denominator: Long) : Comparable<Fraction> {

    operator fun plus(other: Fraction): Fraction =
        of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)

    operator fun div(divisor: Int): Fraction = of(numerator, denominator * divisor)

    override fun compareTo(other: Fraction): Int =
        (numerator * other.denominator).compareTo(other.numerator * denominator)

    fun toDouble(): Double = numerator.toDouble() / denominator

    /** Whole percentage for display, e.g. 0.4444 -> 44. */
    fun toPercent(): Int = (toDouble() * 100).roundToInt()

    override fun equals(other: Any?): Boolean =
        other is Fraction && numerator == other.numerator && denominator == other.denominator

    override fun hashCode(): Int = 31 * numerator.hashCode() + denominator.hashCode()

    override fun toString(): String = "$numerator/$denominator"

    companion object {
        val ZERO = Fraction(0, 1)

        /** The 33% floor that the Magic Tournament Rules put on every percentage. */
        val ONE_THIRD = Fraction(1, 3)

        fun of(numerator: Long, denominator: Long): Fraction {
            require(denominator != 0L) { "Denominator must not be zero" }
            require(numerator >= 0 && denominator > 0) { "Only non-negative fractions are supported" }
            val g = gcd(numerator, denominator)
            return Fraction(numerator / g, denominator / g)
        }

        fun of(numerator: Int, denominator: Int): Fraction = of(numerator.toLong(), denominator.toLong())

        fun average(values: List<Fraction>): Fraction {
            require(values.isNotEmpty()) { "Cannot average an empty list" }
            return values.reduce { a, b -> a + b } / values.size
        }

        fun maxOf(a: Fraction, b: Fraction): Fraction = if (a >= b) a else b

        private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) (if (a == 0L) 1 else a) else gcd(b, a % b)
    }
}
