package com.mindustrymcp.server.mlog

data class ValidationResult(
    val valid: Boolean,
    val errors: List<ValidationError>,
    val warnings: List<String>,
    val instructionCount: Int
)

data class ValidationError(
    val line: Int,
    val message: String,
    val instruction: String
)

object MlogValidator {
    private val knownInstructions = MlogReference.getAll().map { it.name }.toSet()

    private val minArgs = mapOf(
        "read" to 3, "write" to 3, "draw" to 2, "print" to 1,
        "drawflush" to 1, "printflush" to 1, "getlink" to 2,
        "control" to 2, "radar" to 7, "sensor" to 3,
        "set" to 2, "op" to 4, "lookup" to 3, "packcolor" to 5,
        "jump" to 4, "end" to 0, "wait" to 1, "stop" to 0,
        "ubind" to 1, "ucontrol" to 2, "uradar" to 7, "ulocate" to 8,
    )

    fun validate(code: String): ValidationResult {
        val lines = code.lines()
        val errors = mutableListOf<ValidationError>()
        val warnings = mutableListOf<String>()
        var instrCount = 0

        for ((i, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue

            instrCount++
            val tokens = tokenize(line)
            if (tokens.isEmpty()) continue

            val instr = tokens[0]

            if (instr !in knownInstructions) {
                errors.add(ValidationError(i + 1, "Unknown instruction: '$instr'", line))
                continue
            }

            val min = minArgs[instr] ?: 0
            if (tokens.size - 1 < min) {
                errors.add(ValidationError(i + 1,
                    "'$instr' requires at least $min arguments, got ${tokens.size - 1}", line))
            }

            when (instr) {
                "op" -> validateOp(tokens, i + 1, line, errors)
                "jump" -> validateJump(tokens, i + 1, line, errors, lines.size)
            }
        }

        if (instrCount > 999) {
            warnings.add("Code has $instrCount instructions. Processors support up to 999.")
        }

        return ValidationResult(
            valid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            instructionCount = instrCount
        )
    }

    private fun validateOp(tokens: List<String>, lineNum: Int, line: String, errors: MutableList<ValidationError>) {
        if (tokens.size < 2) return
        val operation = tokens[1]
        if (operation !in MlogReference.opOperations) {
            errors.add(ValidationError(lineNum, "Unknown op operation: '$operation'", line))
        }
    }

    private fun validateJump(tokens: List<String>, lineNum: Int, line: String,
                             errors: MutableList<ValidationError>, totalLines: Int) {
        if (tokens.size < 3) return
        val condition = tokens[2]
        if (condition !in MlogReference.jumpConditions) {
            errors.add(ValidationError(lineNum, "Unknown jump condition: '$condition'", line))
        }
        val addr = tokens[1].toIntOrNull()
        if (addr != null && addr < 0) {
            errors.add(ValidationError(lineNum, "Jump address cannot be negative: $addr", line))
        }
    }

    private fun tokenize(line: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < line.length) {
            if (line[i].isWhitespace()) {
                i++
                continue
            }
            if (line[i] == '"') {
                val end = line.indexOf('"', i + 1)
                if (end == -1) {
                    tokens.add(line.substring(i))
                    break
                }
                tokens.add(line.substring(i, end + 1))
                i = end + 1
            } else {
                val end = line.indexOfFirst(i) { it.isWhitespace() }
                if (end == -1) {
                    tokens.add(line.substring(i))
                    break
                }
                tokens.add(line.substring(i, end))
                i = end
            }
        }
        return tokens
    }

    private fun String.indexOfFirst(startIndex: Int, predicate: (Char) -> Boolean): Int {
        for (i in startIndex until length) {
            if (predicate(this[i])) return i
        }
        return -1
    }
}
