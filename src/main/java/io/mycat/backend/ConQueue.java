package io.mycat.backend;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;

/** 同一数据库下区分自动提交和手动提交的空闲连接队列，减小复用连接时重新同步会话状态的开销。 */
public class ConQueue {
	private final ConcurrentLinkedQueue<BackendConnection> autoCommitCons = new ConcurrentLinkedQueue<BackendConnection>();
	private final ConcurrentLinkedQueue<BackendConnection> manCommitCons = new ConcurrentLinkedQueue<BackendConnection>();
	private long executeCount;

	/**
	 * {@code con == null || con.isClosedOrQuit()} 成立时直接返回 {@code null}，其余输入继续走后面的分支。
	 * 调用处见 ConMap.tryTakeCon。
	 */
	public BackendConnection takeIdleCon(boolean autoCommit) {
		ConcurrentLinkedQueue<BackendConnection> f1 = autoCommitCons;
		ConcurrentLinkedQueue<BackendConnection> f2 = manCommitCons;

		if (!autoCommit) {
			f1 = manCommitCons;
			f2 = autoCommitCons;

		}
		BackendConnection con = f1.poll();

		while (con  != null && !con.checkAlive()){
			con.close("channel is closed");
			con = f1.poll();
		}

		if (con == null || con.isClosedOrQuit()) {
			con = f2.poll();
		}
		if (con == null || con.isClosedOrQuit()) {
			return null;
		} else {
			return con;
		}

	}

	/**
	 * 在 PhysicalDatasource.getExecuteCount 中读取 executeCount，可从该调用定位这一状态的使用时机。
	 */
	public long getExecuteCount() {
		return executeCount;
	}

	public void incExecuteCount() {
		this.executeCount++;
	}

	/**
	 * {@code !removed} 成立时直接返回 {@code manCommitCons.remove(con)}，其余输入继续走后面的分支。
	 */
	public boolean removeCon(BackendConnection con) {
		boolean removed = autoCommitCons.remove(con);
		if (!removed) {
			return manCommitCons.remove(con);
		}
		return removed;
	}

	/**
	 * {@code autoCommitCons.contains(con)} 成立时直接返回 {@code true}，其余输入继续走后面的分支。
	 */
	public boolean isSameCon(BackendConnection con) {
		if (autoCommitCons.contains(con)) {
			return true;
		} else if (manCommitCons.contains(con)) {
			return true;
		}
		return false;
	}

	/**
	 * 在 PhysicalDatasource.heatBeatCheck 中读取 autoCommitCons，可从该调用定位这一状态的使用时机。
	 */
	public ConcurrentLinkedQueue<BackendConnection> getAutoCommitCons() {
		return autoCommitCons;
	}

	/** 在 PhysicalDatasource.heatBeatCheck 中读取 manCommitCons，可从该调用定位这一状态的使用时机。 */
	public ConcurrentLinkedQueue<BackendConnection> getManCommitCons() {
		return manCommitCons;
	}

	/** 在 PhysicalDatasource.closeByIdleMany 中可查到这里的实参和返回后的处理。 */
	public ArrayList<BackendConnection> getIdleConsToClose(int count) {
		ArrayList<BackendConnection> readyCloseCons = new ArrayList<BackendConnection>(
				count);
		while (!manCommitCons.isEmpty() && readyCloseCons.size() < count) {
			BackendConnection theCon = manCommitCons.poll();
			if (theCon != null&&!theCon.isBorrowed()) {
				readyCloseCons.add(theCon);
			}
		}
		while (!autoCommitCons.isEmpty() && readyCloseCons.size() < count) {
			BackendConnection theCon = autoCommitCons.poll();
			if (theCon != null&&!theCon.isBorrowed()) {
				readyCloseCons.add(theCon);
			}

		}
		return readyCloseCons;
	}

}
