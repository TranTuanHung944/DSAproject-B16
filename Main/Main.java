package Main;
import Core.Core;
import java.util.Random;

public class Main {
    public static void main(String[] args) {
        Random rnd = new Random(42);
        for (int round = 0; round < 200; round++) {
            int n = 1 + rnd.nextInt(50);
            long[] data = new long[n];
            for (int i = 0; i < n; i++) data[i] = rnd.nextInt(2001) - 1000; // có cả số âm

            Core.RangeSum oracle = new Core.NaiveSum();
            Core.RangeSum prefix = new Core.PrefixSum();
            Core.RangeSum fenwick = new Core.FenwickTree();
            oracle.build(data); prefix.build(data); fenwick.build(data);

            for (int op = 0; op < 500; op++) {
                if (rnd.nextBoolean()) {
                    int i = 1 + rnd.nextInt(n);
                    long v = rnd.nextInt(2001) - 1000;
                    oracle.update(i, v); prefix.update(i, v); fenwick.update(i, v);
                } else {
                    int l = 1 + rnd.nextInt(n);
                    int r = l + rnd.nextInt(n - l + 1);
                    long expected = oracle.query(l, r);
                    if (prefix.query(l, r) != expected || fenwick.query(l, r) != expected) {
                        System.out.println("SAI tai n=" + n + " l=" + l + " r=" + r);
                        return;
                    }
                }
            }
        }
        System.out.println("Tat ca khop voi oracle.");
    }
}
