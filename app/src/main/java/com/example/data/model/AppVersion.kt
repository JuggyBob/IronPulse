package com.example.data.model

/**
 * A version the app can compare.
 *
 * The version of a GitHub release arrives as a tag (`v2.0.1`), the version of the installed build
 * arrives from `BuildConfig` (`2.0.1`), and both may carry a prerelease marker. Comparing them as
 * strings is how an app ends up offering a downgrade: "2.0.10" is smaller than "2.0.9" as a
 * string and larger as a version.
 *
 * So the version is read as what it is, a list of numbers with an optional prerelease marker, and
 * compared the way a version is compared.
 */
data class AppVersion(
    /** The numeric components, in order. */
    val numbers: List<Int>,
    /** The prerelease marker, e.g. `beta.1`. Null for a stable version. */
    val prerelease: String? = null,
    /** The text the version was read from, without the leading `v`. */
    val text: String = ""
) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int {
        val length = maxOf(numbers.size, other.numbers.size)
        for (index in 0 until length) {
            // A version with fewer components is padded with zeros: 2.0 and 2.0.0 are the same
            // version, and 2.0.1 is newer than both.
            val mine = numbers.getOrElse(index) { 0 }
            val theirs = other.numbers.getOrElse(index) { 0 }
            if (mine != theirs) return mine.compareTo(theirs)
        }
        return comparePrerelease(prerelease, other.prerelease)
    }

    /** Whether this version is strictly newer than [other]. */
    fun isNewerThan(other: AppVersion): Boolean = this > other

    override fun toString(): String = text

    companion object {

        /**
         * Reads a version.
         *
         * @return null when the text is not a version at all. A release whose version cannot be
         *         read is never offered as an update: guessing would be worse than saying nothing.
         */
        fun parse(raw: String?): AppVersion? {
            val cleaned = raw?.trim()?.removePrefix("v")?.removePrefix("V")?.trim().orEmpty()
            if (cleaned.isEmpty()) return null

            // The numeric part runs until something that is not a number and a dot.
            val numericPart = cleaned.takeWhile { it.isDigit() || it == '.' }
            if (numericPart.isEmpty()) return null

            // An empty component is not a version: "2..1" and "2.0." are both malformed, and a
            // malformed version is never offered as an update.
            val parts = numericPart.split('.')
            if (parts.isEmpty() || parts.any { it.isEmpty() || it.toIntOrNull() == null }) return null
            val numbers = parts.map { it.toInt() }

            // Anything after the numbers is the prerelease/build suffix: "-beta.1", "+build.7",
            // "rc2". Per SemVer, build metadata after '+' never affects precedence, so it is
            // validated and dropped here; '-' introduces the prerelease. An empty prerelease or
            // build ("5.2.0-", "5.2.0+") is malformed, not a stable version.
            val rest = cleaned.substring(numericPart.length).trim()
            val prerelease: String?
            when {
                rest.isEmpty() -> prerelease = null
                rest.startsWith("+") -> {
                    if (!isValidDotIdentifiers(rest.drop(1))) return null
                    prerelease = null
                }
                else -> {
                    val withoutDash = rest.removePrefix("-")
                    val pre = withoutDash.substringBefore('+')
                    if (!isValidDotIdentifiers(pre)) return null
                    if (withoutDash.contains('+') &&
                        !isValidDotIdentifiers(withoutDash.substringAfter('+'))
                    ) {
                        return null
                    }
                    prerelease = pre
                }
            }

            return AppVersion(
                numbers = numbers,
                prerelease = prerelease,
                text = cleaned
            )
        }

        /**
         * Compares two prerelease markers.
         *
         * A version without a marker is the finished one, so it is newer than the same version
         * with one. Two markers are compared the way semantic versioning compares them: the numeric
         * parts of the identifiers as numbers, the rest as words.
         */
        private fun comparePrerelease(mine: String?, theirs: String?): Int {
            if (mine == null && theirs == null) return 0
            if (mine == null) return 1
            if (theirs == null) return -1

            val myParts = mine.split('.')
            val theirParts = theirs.split('.')
            val length = maxOf(myParts.size, theirParts.size)
            for (index in 0 until length) {
                val myPart = myParts.getOrNull(index) ?: return -1
                val theirPart = theirParts.getOrNull(index) ?: return 1
                val comparison = compareIdentifier(myPart, theirPart)
                if (comparison != 0) return comparison
            }
            return 0
        }

        /** A valid dot-separated identifier list: every part non-empty ASCII letter/digit/hyphen. */
        private fun isValidDotIdentifiers(value: String): Boolean =
            value.isNotEmpty() && value.split('.').all { part ->
                part.isNotEmpty() && part.all { char ->
                    char in '0'..'9' || char in 'A'..'Z' || char in 'a'..'z' || char == '-'
                }
            }

        private fun isNumericIdentifier(value: String): Boolean =
            value.isNotEmpty() && value.all { it in '0'..'9' }

        /** Length-aware numeric compare for digit strings of any size (no Int/Long overflow). */
        private fun compareNumericStrings(mine: String, theirs: String): Int {
            val myTrimmed = mine.trimStart('0')
            val theirTrimmed = theirs.trimStart('0')
            if (myTrimmed.length != theirTrimmed.length) {
                return myTrimmed.length.compareTo(theirTrimmed.length)
            }
            return myTrimmed.compareTo(theirTrimmed)
        }

        /**
         * Compares one prerelease identifier. Pure-numeric identifiers compare numerically and
         * sort before alphanumeric ones (SemVer); alphanumeric identifiers compare by their
         * letter/digit runs, so "rc10" is newer than "rc2" instead of sorting lexicographically.
         */
        private fun compareIdentifier(mine: String, theirs: String): Int {
            val myNumeric = isNumericIdentifier(mine)
            val theirNumeric = isNumericIdentifier(theirs)
            return when {
                myNumeric && theirNumeric -> compareNumericStrings(mine, theirs)
                myNumeric -> -1
                theirNumeric -> 1
                else -> compareIdentifierRuns(mine, theirs)
            }
        }

        private fun compareIdentifierRuns(mine: String, theirs: String): Int {
            val myRuns = splitRuns(mine)
            val theirRuns = splitRuns(theirs)
            val length = minOf(myRuns.size, theirRuns.size)
            for (index in 0 until length) {
                val (myDigit, myRun) = myRuns[index]
                val (theirDigit, theirRun) = theirRuns[index]
                val comparison = when {
                    myDigit && theirDigit -> compareNumericStrings(myRun, theirRun)
                    myDigit != theirDigit -> if (myDigit) -1 else 1
                    else -> myRun.compareTo(theirRun)
                }
                if (comparison != 0) return comparison
            }
            return myRuns.size.compareTo(theirRuns.size)
        }

        private fun splitRuns(value: String): List<Pair<Boolean, String>> {
            val runs = mutableListOf<Pair<Boolean, String>>()
            var start = 0
            while (start < value.length) {
                val digit = value[start] in '0'..'9'
                var end = start + 1
                while (end < value.length && (value[end] in '0'..'9') == digit) end++
                runs += digit to value.substring(start, end)
                start = end
            }
            return runs
        }
    }
}
