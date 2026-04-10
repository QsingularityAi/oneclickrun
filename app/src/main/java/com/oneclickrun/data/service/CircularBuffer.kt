package com.oneclickrun.data.service

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

class CircularBuffer(
    private val capacity: Int = 4096
) {
    private val buffer = StringBuilder()
    private val lineCount = AtomicInteger(0)
    private val maxLines = 1000

    @Synchronized
    fun append(line: String) {
        if (buffer.isNotEmpty()) {
            buffer.append("\n")
        }
        buffer.append(line)

        while (buffer.length > capacity) {
            val firstNewline = buffer.indexOf("\n")
            if (firstNewline >= 0) {
                buffer.delete(0, firstNewline + 1)
            } else {
                buffer.clear()
                break
            }
        }

        lineCount.incrementAndGet()
        while (lineCount.get() > maxLines) {
            val firstNewline = buffer.indexOf("\n")
            if (firstNewline >= 0) {
                buffer.delete(0, firstNewline + 1)
                lineCount.decrementAndGet()
            } else {
                break
            }
        }
    }

    @Synchronized
    fun clear() {
        buffer.clear()
        lineCount.set(0)
    }

    @Synchronized
    fun getContent(): String = buffer.toString()

    fun getLineCount(): Int = lineCount.get()
}
