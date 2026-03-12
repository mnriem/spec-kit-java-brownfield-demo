/*
 * Copyright (c) 2002-2025 Manorrock.com. All Rights Reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 *   1. Redistributions of source code must retain the above copyright notice,
 *      this list of conditions and the following disclaimer.
 *   2. Redistributions in binary form must reproduce the above copyright
 *      notice, this list of conditions and the following disclaimer in the
 *      documentation and/or other materials provided with the distribution.
 *   3. Neither the name of the copyright holder nor the names of its
 *      contributors may be used to endorse or promote products derived from
 *      this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */
package cloud.piranha.webapp.serveradmin;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A snapshot of JVM memory statistics at a point in time.
 *
 * <p>
 * All byte fields are in bytes. A value of {@code -1} for {@code heapMax}
 * indicates that the JVM was started without a heap limit ({@code -Xmx}).
 * </p>
 *
 * <p>
 * Use the static factory {@link #snapshot()} to capture current values.
 * </p>
 *
 * @param heapUsed         bytes currently used in the heap.
 * @param heapCommitted    bytes committed (reserved) for the heap.
 * @param heapMax          maximum heap bytes; {@code -1} if unlimited.
 * @param nonHeapUsed      bytes currently used in non-heap (metaspace, etc.).
 * @param nonHeapCommitted bytes committed for non-heap.
 * @param gcCounts         map of GC collector name → collection count.
 * @param collectedAt      the instant at which this snapshot was taken.
 * @param heapWarning      {@code true} when heap usage exceeds 80% of max.
 * @author Manfred Riem (mriem@manorrock.com)
 */
public record MemoryStats(
        long heapUsed,
        long heapCommitted,
        long heapMax,
        long nonHeapUsed,
        long nonHeapCommitted,
        Map<String, Long> gcCounts,
        Instant collectedAt,
        boolean heapWarning) {

    /**
     * Captures a live snapshot of JVM memory statistics from
     * {@link ManagementFactory}.
     *
     * @return a populated {@code MemoryStats} instance.
     */
    public static MemoryStats snapshot() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        MemoryUsage nonHeap = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();

        Map<String, Long> gcCounts = new LinkedHashMap<>();
        for (GarbageCollectorMXBean gcBean : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcCounts.put(gcBean.getName(), gcBean.getCollectionCount());
        }

        long heapUsed = heap.getUsed();
        long heapMax = heap.getMax();
        boolean heapWarning = heapMax > 0 && (double) heapUsed / heapMax > 0.8;

        return new MemoryStats(
                heapUsed,
                heap.getCommitted(),
                heapMax,
                nonHeap.getUsed(),
                nonHeap.getCommitted(),
                gcCounts,
                Instant.now(),
                heapWarning);
    }
}
