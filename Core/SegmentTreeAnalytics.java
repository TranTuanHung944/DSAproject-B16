package Core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class SegmentTreeAnalytics {

    public static class DayStat {
        public final int day;
        public final long value;

        public DayStat(int day, long value) {
            this.day = day;
            this.value = value;
        }
    }

    private static class NodeCandidate {
        final int l;
        final int r;
        final int maxDay;
        final long maxVal;

        NodeCandidate(int l, int r, int maxDay, long maxVal) {
            this.l = l;
            this.r = r;
            this.maxDay = maxDay;
            this.maxVal = maxVal;
        }
    }

    private int n = 0;
    private long[] minVal = new long[2];
    private int[] minDay = new int[2];
    private long[] maxVal = new long[2];
    private int[] maxDay = new int[2];

    public void build(long[] values) {
        if (values == null) {
            throw new IllegalArgumentException("values must not be null");
        }
        n = values.length;
        int size = Math.max(2, 2 * n);
        minVal = new long[size];
        minDay = new int[size];
        maxVal = new long[size];
        maxDay = new int[size];

        for (int i = 0; i < n; i++) {
            int p = n + i;
            minVal[p] = values[i];
            minDay[p] = i + 1;
            maxVal[p] = values[i];
            maxDay[p] = i + 1;
        }

        for (int i = n - 1; i >= 1; i--) {
            pull(i);
        }
    }

    private void pull(int i) {
        int left = 2 * i;
        int right = 2 * i + 1;

        if (minVal[left] <= minVal[right]) {
            minVal[i] = minVal[left];
            minDay[i] = minDay[left];
        } else {
            minVal[i] = minVal[right];
            minDay[i] = minDay[right];
        }

        if (maxVal[left] >= maxVal[right]) {
            maxVal[i] = maxVal[left];
            maxDay[i] = maxDay[left];
        } else {
            maxVal[i] = maxVal[right];
            maxDay[i] = maxDay[right];
        }
    }

    public void update(int index, long newValue) {
        if (index < 1 || index > n) {
            throw new IllegalArgumentException("Index " + index + " error, n=" + n);
        }
        int p = n + index - 1;
        minVal[p] = newValue;
        minDay[p] = index;
        maxVal[p] = newValue;
        maxDay[p] = index;

        for (p >>= 1; p >= 1; p >>= 1) {
            pull(p);
        }
    }

    public DayStat queryMin(int l, int r) {
        checkRange(l, r);
        long bestVal = Long.MAX_VALUE;
        int bestDay = -1;

        int lo = n + l - 1;
        int hi = n + r;
        while (lo < hi) {
            if ((lo & 1) == 1) {
                if (minVal[lo] < bestVal || (minVal[lo] == bestVal && minDay[lo] < bestDay)) {
                    bestVal = minVal[lo];
                    bestDay = minDay[lo];
                }
                lo++;
            }
            if ((hi & 1) == 1) {
                hi--;
                if (minVal[hi] < bestVal || (minVal[hi] == bestVal && minDay[hi] < bestDay)) {
                    bestVal = minVal[hi];
                    bestDay = minDay[hi];
                }
            }
            lo >>= 1;
            hi >>= 1;
        }
        return new DayStat(bestDay, bestVal);
    }

    public DayStat queryMax(int l, int r) {
        checkRange(l, r);
        long bestVal = Long.MIN_VALUE;
        int bestDay = -1;

        int lo = n + l - 1;
        int hi = n + r;
        while (lo < hi) {
            if ((lo & 1) == 1) {
                if (maxVal[lo] > bestVal || (maxVal[lo] == bestVal && maxDay[lo] < bestDay)) {
                    bestVal = maxVal[lo];
                    bestDay = maxDay[lo];
                }
                lo++;
            }
            if ((hi & 1) == 1) {
                hi--;
                if (maxVal[hi] > bestVal || (maxVal[hi] == bestVal && maxDay[hi] < bestDay)) {
                    bestVal = maxVal[hi];
                    bestDay = maxDay[hi];
                }
            }
            lo >>= 1;
            hi >>= 1;
        }
        return new DayStat(bestDay, bestVal);
    }

    public List<DayStat> queryTopK(int l, int r, int k) {
        checkRange(l, r);
        List<DayStat> top = new ArrayList<>();
        if (k <= 0) return top;

        int limit = Math.min(k, r - l + 1);
        PriorityQueue<NodeCandidate> pq = new PriorityQueue<>(
                Comparator.comparingLong((NodeCandidate c) -> c.maxVal).reversed()
                        .thenComparingInt(c -> c.maxDay)
        );

        DayStat first = queryMax(l, r);
        pq.offer(new NodeCandidate(l, r, first.day, first.value));

        while (!pq.isEmpty() && top.size() < limit) {
            NodeCandidate cur = pq.poll();
            top.add(new DayStat(cur.maxDay, cur.maxVal));

            if (cur.maxDay - 1 >= cur.l) {
                DayStat leftMax = queryMax(cur.l, cur.maxDay - 1);
                pq.offer(new NodeCandidate(cur.l, cur.maxDay - 1, leftMax.day, leftMax.value));
            }
            if (cur.maxDay + 1 <= cur.r) {
                DayStat rightMax = queryMax(cur.maxDay + 1, cur.r);
                pq.offer(new NodeCandidate(cur.maxDay + 1, cur.r, rightMax.day, rightMax.value));
            }
        }
        return top;
    }

    private void checkRange(int l, int r) {
        if (l < 1 || r > n || l > r) {
            throw new IllegalArgumentException("Range [" + l + "," + r + "] error, n=" + n);
        }
    }
}