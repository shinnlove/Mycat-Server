package io.mycat.net;

public class WriteEventCheckRunner implements Runnable {
	private final SocketWR socketWR;
	private volatile boolean finshed = true;

	public WriteEventCheckRunner(SocketWR socketWR) {
		this.socketWR = socketWR;
	}

	public boolean isFinished() {
		return finshed;
	}

	/** 在本次处理中把 finshed 置为 {@code false}，再将 finshed 更新为 {@code true}。 */
	@Override
	public void run() {
		finshed = false;
		socketWR.doNextWriteCheck();
		finshed = true;
	}
}