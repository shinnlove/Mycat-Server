package io.mycat.net;

/** 从 MycatServer.startup 可以跟到这里的 start 调用。 */
public interface SocketAcceptor {

	void start();

	String getName();

	int getPort();

}
