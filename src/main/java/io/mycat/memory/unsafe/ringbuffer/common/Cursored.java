package io.mycat.memory.unsafe.ringbuffer.common;

/**
 * 从 SequenceGroups.addSequences 可以跟到这里的 getCursor 调用。
 * @author lmax.Disruptor
 * @version 3.3.5
 * @date 2016/7/23
 */
public interface Cursored {
    long getCursor();
}
