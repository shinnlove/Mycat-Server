package io.mycat.memory.unsafe.ringbuffer.common.event;

/**
 * 环形缓冲区发布事件时使用的转换回调，将调用方参数写进已分配序号对应的事件槽，供消费者随后读取。
 * Event初始化接口，生产者通过实现这个接口，在发布Event时，对应实现的translateTo方法会被调用
 * 这里用户可以传三个参数
 *
 * @author lmax.Disruptor
 * @version 3.3.5
 * @date 2016/7/29
 */
public interface EventTranslatorThreeArg<T, A, B, C> {
     void translateTo(final T event, long sequence, final A arg0, final B arg1, final C arg2);
}
