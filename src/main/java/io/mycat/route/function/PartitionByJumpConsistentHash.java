package io.mycat.route.function;

import io.mycat.config.model.rule.RuleAlgorithm;

/**
 * 用跳跃一致性哈希把键放入 totalBuckets 个桶，返回桶号供表节点列表定位。
 * 跳增一致性哈希分片
 * 思想源自Google公开论文，比传统一致性哈希更省资源速度更快数据迁移量更少
 *
 * @author XiaoSK
 */
public final class PartitionByJumpConsistentHash extends AbstractPartitionAlgorithm
        implements RuleAlgorithm  {

    private static final long UNSIGNED_MASK = 0x7fffffffffffffffL;
    private static final long JUMP = 1L << 31;
    // If JDK >= 1.8, just use Long.parseUnsignedLong("2862933555777941757") instead.
    private static final long CONSTANT = Long.parseLong("286293355577794175", 10) * 10 + 7;

    private int totalBuckets;

    /**
     * 点查从此进入。
     * 用跳跃一致性哈希把键放入 totalBuckets 个桶，返回桶号供表节点列表定位。
     * 返回的位置由绑定此函数的表解释。
     */
    @Override
    public Integer calculate(String columnValue) {
        return jumpConsistentHash(columnValue.hashCode(), totalBuckets);
    }
    
	/** 将 {@code nPartition} 作为本算法能报告的分区数量，供装配阶段与表配置的可用位置比较。 */
	@Override
	public int getPartitionNum() {
		int nPartition = this.totalBuckets;
		return nPartition;
	}

	/** 后续调用可在 PartitionByJumpConsistentHash.toDouble 中继续追踪。 */
	public static int jumpConsistentHash(final long key, final int buckets) {
        checkBuckets(buckets);
        long k = key;
        long b = -1;
        long j = 0;

        while (j < buckets) {
            b = j;
            k = k * CONSTANT + 1L;

            j = (long) ((b + 1L) * (JUMP / toDouble((k >>> 33) + 1L)));
        }
        return (int) b;
    }

    private static void checkBuckets(final int buckets) {
        if (buckets < 0) {
            throw new IllegalArgumentException("Buckets cannot be less than 0");
        }
    }

    private static double toDouble(final long n) {
        double d = n & UNSIGNED_MASK;
        if (n < 0) {
            d += 0x1.0p63;
        }
        return d;
    }

    /** 更新跳跃一致性哈希的桶数量。 */
    public void setTotalBuckets(int totalBuckets) {
        this.totalBuckets = totalBuckets;
    }

    /** 读取跳跃一致性哈希的桶数量。 */
    public int getTotalBuckets() {
        return totalBuckets;
    }
}
