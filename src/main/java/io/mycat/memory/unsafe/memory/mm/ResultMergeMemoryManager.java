package io.mycat.memory.unsafe.memory.mm;


import io.mycat.memory.unsafe.utils.MycatPropertyConf;

/**
 * 从 MyCatMemory 的构造器 可以跟到这里的构造过程。
 * Created by zagnix on 2016/6/7.
 */
public class ResultMergeMemoryManager extends MemoryManager {

    private long  maxOnHeapExecutionMemory;
    private int numCores;
    private MycatPropertyConf conf;
    public ResultMergeMemoryManager(MycatPropertyConf conf, int numCores, long onHeapExecutionMemory){
        super(conf,numCores,onHeapExecutionMemory);
        this.conf = conf;
        this.numCores = numCores;
        this.maxOnHeapExecutionMemory = onHeapExecutionMemory;
    }

    /** 后续调用可在 ResultSetMemoryPool.acquireMemory 中继续追踪。 */
    @Override
    protected  synchronized long acquireExecutionMemory(long numBytes,long taskAttemptId,MemoryMode memoryMode) throws InterruptedException {
        switch (memoryMode) {
            case ON_HEAP:
                return  onHeapExecutionMemoryPool.acquireMemory(numBytes,taskAttemptId);
            case OFF_HEAP:
                return  offHeapExecutionMemoryPool.acquireMemory(numBytes,taskAttemptId);
        }
        return 0L;
    }

}
