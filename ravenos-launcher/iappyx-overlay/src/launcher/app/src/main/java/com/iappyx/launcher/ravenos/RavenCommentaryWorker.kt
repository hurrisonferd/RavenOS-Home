package com.iappyx.launcher.ravenos

import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** One running proposal, one replaceable pending proposal. No presentation or provider authority. */
internal class RavenCommentaryWorker<T : Any, R : Any>(
    private val deliverOn: Executor,
    private val clock: () -> Long,
    private val worker: ExecutorService = Executors.newSingleThreadExecutor(),
) : AutoCloseable {
    private data class Job<T, R>(val generation: Long, val issued: Long, val ttl: Long,
        val input: T, val infer: (T) -> R?, val deliver: (R) -> Unit)
    private var generation = 0L
    private var pending: Job<T, R>? = null
    private var running = false
    private var closed = false

    // Submit, invalidate and delivery should use the same owner/UI executor.
    @Synchronized
    fun submit(input: T, ttlMs: Long, infer: (T) -> R?, deliver: (R) -> Unit): Boolean {
        if (closed || ttlMs !in 1L..60_000L) return false
        pending = Job(++generation, clock(), ttlMs, input, infer, deliver)
        if (!running) {
            running = true
            try { worker.execute { drain() } }
            catch (_: java.util.concurrent.RejectedExecutionException) {
                pending = null; running = false; return false
            }
        }
        return true
    }

    @Synchronized
    fun invalidate() { generation++; pending = null }

    private fun fresh(job: Job<T, R>): Boolean {
        val now = clock()
        return !closed && job.generation == generation && now >= job.issued && now - job.issued <= job.ttl
    }

    private fun drain() {
        while (true) {
            val job = synchronized(this) {
                val next = pending
                pending = null
                if (next == null || closed) { running = false; return }
                next
            }
            if (!synchronized(this) { fresh(job) }) continue
            val result = try { job.infer(job.input) } catch (_: Exception) { null }
            if (result == null || !synchronized(this) { fresh(job) }) continue
            try {
                deliverOn.execute {
                    synchronized(this) {
                        if (fresh(job)) { generation++; job.deliver(result) }
                    }
                }
            } catch (_: java.util.concurrent.RejectedExecutionException) { /* delivery unavailable */ }
        }
    }

    @Synchronized
    override fun close() {
        closed = true
        invalidate()
        worker.shutdownNow()
    }
}
