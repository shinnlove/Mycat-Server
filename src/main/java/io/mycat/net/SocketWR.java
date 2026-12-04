package io.mycat.net;

import java.io.IOException;


/** 从 MySQLConnection.disableRead 可以跟到这里的 disableRead 调用。 */
public abstract class SocketWR {
	public abstract void asynRead() throws IOException;
	public abstract void doNextWriteCheck() ;
	public abstract boolean checkAlive();
    public abstract void disableRead();
    public abstract void enableRead();
}
