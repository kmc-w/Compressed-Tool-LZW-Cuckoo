/**
 * Author: Jonathan Vu, Harman Sandhu, MINGCHUN KAO
 */
public class MyCuckooTable<K, V> {

    private static final int lgTABSIZE = 16;
    public static final int TABSIZE = 1 << lgTABSIZE;

    private static final int MaxLoop = 3 * lgTABSIZE;


    private Object[] keys1;
    private Object[] vals1;
    private Object[] keys2;
    private Object[] vals2;

    private int count;

    private long totalEvictions;
    private long totalPutCalls;
    private int maxEvictions;

    private final SipHash sh = new SipHash();

    // Initializes both hash tables and resets all counters
    public MyCuckooTable() {
        keys1 = new Object[TABSIZE];
        vals1 = new Object[TABSIZE];
        keys2 = new Object[TABSIZE];
        vals2 = new Object[TABSIZE];
        count = 0;
        totalEvictions = 0;
        totalPutCalls = 0;
        maxEvictions = 0;
    }

    // Returns the number of entries in the table
    public int size() {
        return count;
    }

    // Clears both tables and resets the entry count
    public void reset() {
        keys1 = new Object[TABSIZE];
        vals1 = new Object[TABSIZE];
        keys2 = new Object[TABSIZE];
        vals2 = new Object[TABSIZE];
        count = 0;
    }

    // Returns h1(key) if fno=1, or h2(key) if fno=2, using SipHash
    private int hash(K key, int fno) {
        return (int)(sh.hash(fno + key.toString()) & (TABSIZE - 1));
    }

    // Inserts or updates a key-value pair using cuckoo eviction; returns false if cycle detected
    public boolean put(K searchKey, V newValue) {
        /*totalPutCalls++;

        int h1 = hash(searchKey, 1);
        if (keys1[h1] != null && keys1[h1].equals(searchKey)){
            vals1[h1] = newValue;
            return true;
        }

        int h2 = hash(searchKey, 2);
        if (keys2[h2] != null && keys2[h2].equals(searchKey)) {
            vals2[h2] = newValue;
            return true;
        }

        K curKey = searchKey;
        V curVal = newValue;
        int evictions = 0;
        boolean useT1 = true;

        for(int i = 0; i < MaxLoop; i++) {
            if (useT1) {
                h1 = hash(curKey, 1);
                if (keys1[h1] == null) {
                    keys1[h1] = curKey;
                    vals1[h1] = curVal;
                    count++;
                    totalEvictions += evictions;
                    if (evictions > maxEvictions) maxEvictions = evictions;
                    return true;
                }

                K evictedKey = (K) keys1[h1];
                V evictedVal = (V) vals1[h1];
                keys1[h1] = curKey;
                vals1[h1] = curVal;
                curKey = evictedKey;
                curVal = evictedVal;
                evictions ++;
                useT1 = false;
            } else {
                h2 = hash(curKey, 2);
                if (keys2[h2] == null) {
                    keys2[h2] = curKey;
                    vals2[h2] = curVal;
                    count ++;
                    totalEvictions += evictions;
                    if (evictions > maxEvictions) maxEvictions = evictions;
                    return true;
                }

                K evictedKey = (K) keys2[h2];
                V evictedVal = (V) vals2[h2];
                keys2[h2] = curKey;
                vals2[h2] = curVal;
                curKey = evictedKey;
                curVal = evictedVal;
                evictions++;
                useT1 = true;

            }
        }

        totalEvictions += evictions;
        if (evictions > maxEvictions) maxEvictions = evictions;
        return false;

         */
        totalPutCalls++;

        // 1. check if Key exists
        int h1 = hash(searchKey, 1);
        if (keys1[h1] != null && keys1[h1].equals(searchKey)){
            vals1[h1] = newValue;
            return true;
        }

        int h2 = hash(searchKey, 2);
        if (keys2[h2] != null && keys2[h2].equals(searchKey)) {
            vals2[h2] = newValue;
            return true;
        }

        K curKey = searchKey;
        V curVal = newValue;
        int evictions = 0;

        // 2. each loop include t1 and t2 run
        for(int i = 0; i < MaxLoop; i++) {

            // t1
            h1 = hash(curKey, 1);
            if (keys1[h1] == null) {
                keys1[h1] = curKey;
                vals1[h1] = curVal;
                count++;
                totalEvictions += evictions;
                if (evictions > maxEvictions) maxEvictions = evictions;
                return true;
            }
            // T1 full
            K evictedKey = (K) keys1[h1];
            V evictedVal = (V) vals1[h1];
            keys1[h1] = curKey;
            vals1[h1] = curVal;
            curKey = evictedKey;
            curVal = evictedVal;
            evictions++;

            // enter t2 from t1
            h2 = hash(curKey, 2);
            if (keys2[h2] == null) {
                keys2[h2] = curKey;
                vals2[h2] = curVal;
                count++;
                totalEvictions += evictions;
                if (evictions > maxEvictions) maxEvictions = evictions;
                return true;
            }
            // T2 full(next loop T1)
            evictedKey = (K) keys2[h2];
            evictedVal = (V) vals2[h2];
            keys2[h2] = curKey;
            vals2[h2] = curVal;
            curKey = evictedKey;
            curVal = evictedVal;
            evictions++;
        }

        // 48 cycke 96 kicks return false
        totalEvictions += evictions;
        if (evictions > maxEvictions) maxEvictions = evictions;
        return false;
    }

    // Returns the value for a key, or null if not found
    public V get(K searchKey) {
        int h1 = hash(searchKey, 1);
        if (keys1[h1] != null && keys1[h1].equals(searchKey)) {
            return (V) vals1[h1];
        }

        int h2 = hash(searchKey,2);
        if (keys2[h2] != null && keys2[h2].equals(searchKey)) {
            return (V) vals2[h2];
        }

        return null;
    }

    // Returns the highest eviction count from a single put call
    public int getMaxEvictions() {
        return maxEvictions;
    }

    // Returns the average number of evictions per put call
    public double getAverageEvictions() {
        if (totalPutCalls == 0) return 0.0;
        return (double) totalEvictions / totalPutCalls;
    }

    // Returns the percentage of slots occupied across both tables
    public double getOccupancyPercent() {
        int occupied = 0;
        for (int i = 0; i < TABSIZE; i++) {
            if (keys1[i] != null) occupied++;
            if (keys2[i] != null) occupied++;
        }
        return 100.0 * occupied / (2.0 * TABSIZE);
    }

}
