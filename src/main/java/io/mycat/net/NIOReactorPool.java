package io.mycat.net;

import java.io.IOException;

/** 在多个 Reactor 之间分配注册请求，避免所有连接挤在同一 Selector 上。 */
public class NIOReactorPool {
	private final NIOReactor[] reactors;
	private volatile int nextReactor;

	/** 在 MycatServer.startup 中可查到这里的实参和返回后的处理。 */
	public NIOReactorPool(String name, int poolSize) throws IOException {
		reactors = new NIOReactor[poolSize];
		for (int i = 0; i < poolSize; i++) {
			NIOReactor reactor = new NIOReactor(name + "-" + i);
			reactors[i] = reactor;
			reactor.startup();
		}
	}

	/**
	 * 完成上述计算后以 {@code reactors[i]} 作为此路径的返回值。
	 * 调用方见 NIOConnector.finishConnect。
	 */
	public NIOReactor getNextReactor() {
//		if (++nextReactor == reactors.length) {
//			nextReactor = 0;
//		}
//		return reactors[nextReactor];

        int i = ++nextReactor;
        if (i >= reactors.length) {
            i=nextReactor = 0;
        }
        return reactors[i];
	}
}
