package Core;
public final class Core {
    private Core() {}

    // INTERFACE
    public interface RangeSum {
        void build(long[] values);
        void update(int index, long newValue);
        long query(int l, int r);
        long getOpsCount();
        void resetOps();
        String name();
    }

    // Check error
    private static void checkRange(int l, int r, int n) {
        if (l < 1 || r > n || l > r) {
            throw new IllegalArgumentException(
                    "Range [" + l + "," + r + "] error, n=" + n);
        }
    }
    private static void checkIndex(int i, int n) {
        if (i < 1 || i > n) {
            throw new IllegalArgumentException(
                    "Index " + i + " error, n=" + n);
        }
    }
    private static void checkValues(long[] values) {
        if (values == null) {
            throw new IllegalArgumentException("values must not be null");
        }
    }

    // ORACLE (NaiveSum)
    public static class NaiveSum implements RangeSum {
        private long[] a = new long[1];
        private int n = 0;
        private long ops = 0;

        @Override
        public void build(long[] values) {
            checkValues(values);
            n = values.length;
            a = new long[n + 1];
            System.arraycopy(values, 0, a, 1, n);
            ops = 0;
        }

        @Override
        public void update(int index, long newValue) {
            checkIndex(index, n);
            a[index] = newValue;
            ops++;
        }

        @Override
        public long query(int l, int r) {
            checkRange(l, r, n);
            long sum = 0;
            for (int i = l; i <= r; i++) {
                sum += a[i];
                ops++;
            }
            return sum;
        }

        @Override
        public long getOpsCount() { return ops; }

        @Override
        public void resetOps() { ops = 0; }

        @Override
        public String name() { return "Naive (oracle)"; }
    }

    // PREFIX SUM
    public static class PrefixSum implements RangeSum {
        private long[] a = new long[1];
        private long[] p = new long[1];
        private int n = 0;
        private long ops = 0;

        @Override
        public void build(long[] values) {
            checkValues(values);
            n = values.length;
            a = new long[n + 1];
            p = new long[n + 1];
            for (int i = 1; i <= n; i++) {
                a[i] = values[i - 1];
                p[i] = p[i - 1] + a[i];
            }
            ops = 0;
        }

        @Override
        public void update(int index, long newValue) {
            checkIndex(index, n);
            long delta = newValue - a[index];
            a[index] = newValue;
            for (int j = index; j <= n; j++) {
                p[j] += delta;
                ops++;
            }
        }

        @Override
        public long query(int l, int r) {
            checkRange(l, r, n);
            ops += 2;
            return p[r] - p[l - 1];
        }

        @Override
        public long getOpsCount() { return ops; }

        @Override
        public void resetOps() { ops = 0; }

        @Override
        public String name() { return "PrefixSum"; }
    }

    // FENWICK TREE
    public static class FenwickTree implements RangeSum {
        private long[] a = new long[1];
        private long[] t = new long[1];
        private int n = 0;
        private long ops = 0;

        @Override
        public void build(long[] values) {
            checkValues(values);
            n = values.length;
            a = new long[n + 1];
            t = new long[n + 1];
            for (int i = 1; i <= n; i++) {
                a[i] = values[i - 1];
                t[i] += a[i];
                int parent = i + (i & -i);
                if (parent <= n) {
                    t[parent] += t[i];
                }
            }
            ops = 0;
        }

        @Override
        public void update(int index, long newValue) {
            checkIndex(index, n);
            long delta = newValue - a[index];
            a[index] = newValue;
            for (int i = index; i <= n; i += i & -i) {
                t[i] += delta;
                ops++;
            }
        }
        private long prefix(int i) {
            long sum = 0;
            for (; i > 0; i -= i & -i) {
                sum += t[i];
                ops++;
            }
            return sum;
        }
        @Override
        public long query(int l, int r) {
            checkRange(l, r, n);
            return prefix(r) - prefix(l - 1);
        }
        @Override
        public long getOpsCount() { return ops; }
        @Override
        public void resetOps() { ops = 0; }
        @Override
        public String name() { return "Fenwick"; }
    }
    //SEGMENT TREE
    public static class SegmentTree implements RangeSum {
        private long[] t = new long[2];
        private int n = 0;
        private long ops = 0;

        @Override
        public void build(long[] values) {
            checkValues(values);
            n = values.length;
            t = new long[Math.max(2, 2 * n)];
            for (int i = 0; i < n; i++) {
                t[n + i] = values[i];
            }
            for (int i = n - 1; i >= 1; i--) {
                t[i] = t[2 * i] + t[2 * i + 1];
            }
            ops = 0;
        }

        @Override
        public void update(int index, long newValue) {
            checkIndex(index, n);
            int p = n + index - 1;
            long delta = newValue - t[p];
            for (; p >= 1; p >>= 1) {
                t[p] += delta;
                ops++;
            }
        }

        @Override
        public long query(int l, int r) {
            checkRange(l, r, n);
            long sum = 0;
            int lo = n + l - 1;
            int hi = n + r;
            while (lo < hi) {
                if ((lo & 1) == 1) { sum += t[lo++]; ops++; }
                if ((hi & 1) == 1) { sum += t[--hi]; ops++; }
                lo >>= 1;
                hi >>= 1;
            }
            return sum;
        }

        @Override
        public long getOpsCount() { return ops; }

        @Override
        public void resetOps() { ops = 0; }

        @Override
        public String name() { return "SegmentTree"; }
    }
}
