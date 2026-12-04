package io.mycat.backend.postgresql.heartbeat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.mycat.backend.datasource.PhysicalDBPool;
import io.mycat.backend.datasource.PhysicalDatasource;
import io.mycat.backend.heartbeat.DBHeartbeat;
import io.mycat.backend.postgresql.PostgreSQLDataSource;
import io.mycat.config.model.DataHostConfig;

/** 从 PostgreSQLDetector.onResult 可以跟到这里的 setResult 调用。 */
public class PostgreSQLHeartbeat extends DBHeartbeat {

	private static final int MAX_RETRY_COUNT = 5;

	public static final Logger LOGGER = LoggerFactory.getLogger(PostgreSQLHeartbeat.class);

	private PostgreSQLDataSource source;

	private ReentrantLock lock;

	private int maxRetryCount;

	private PostgreSQLDetector detector;

	/** 构造时保留 source、maxRetryCount、status，这些值随同一实例传给后续操作。 */
	public PostgreSQLHeartbeat(PostgreSQLDataSource source) {
		this.source = source;
		this.lock = new ReentrantLock(false);
		this.maxRetryCount = MAX_RETRY_COUNT;
		this.status = INIT_STATUS;
		this.heartbeatSQL = source.getHostConfig().getHearbeatSQL();
	}

	/** 用比较并更新决定哪个并发调用取得本轮状态转换，观察返回值可定位竞争分支。 */
	@Override
	public void start() {
		final ReentrantLock lock = this.lock;
		lock.lock();
		try {
			isStop.compareAndSet(true, false);
			super.status = DBHeartbeat.OK_STATUS;
		} finally {
			lock.unlock();
		}
	}

	@Override
	public void stop() {
		final ReentrantLock lock = this.lock;
		lock.lock();
		try {
			if (isStop.compareAndSet(false, true)) {
				if (isChecking.get()) {
					// nothing
				} else {
					PostgreSQLDetector detector = this.detector;
					if (detector != null) {
						detector.quit();
						isChecking.set(false);
					}
				}
			}
		} finally {
			lock.unlock();
		}
	}

	/** {@code detector == null} 成立时直接返回 {@code null}，其余输入继续走后面的分支。 */
	@Override
	public String getLastActiveTime() {
		PostgreSQLDetector detector = this.detector;
		if (detector == null) {
			return null;
		}
		long t = detector.getLasstReveivedQryTime();
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		return sdf.format(new Date(t));
	}

	/** {@code detector == null} 成立时直接返回 {@code -1L}，其余输入继续走后面的分支。 */
	@Override
	public long getTimeout() {
		PostgreSQLDetector detector = this.detector;
		if (detector == null) {
			return -1L;
		}
		return detector.getHeartbeatTimeout();
	}

	/** 通过探测器发起 PostgreSQL 心跳。已有探测仍在运行时，检查它是否已退出或超时。 */
	@Override
	public void heartbeat() {
		final ReentrantLock lock = this.lock;
		lock.lock();
		try {
			if (isChecking.compareAndSet(false, true)) {
				PostgreSQLDetector detector = this.detector;
				if (detector == null || detector.isQuit()) {
					try {
						detector = new PostgreSQLDetector(this);
						detector.heartbeat();
					} catch (Exception e) {
						LOGGER.warn(source.getConfig().toString(), e);
						setResult(ERROR_STATUS, detector, null);
						return;
					}
					this.detector = detector;
				} else {
					detector.heartbeat();
				}
			} else {
				PostgreSQLDetector detector = this.detector;
				if (detector != null) {
					if (detector.isQuit()) {
						isChecking.compareAndSet(true, false);
					} else if (detector.isHeartbeatTimeout()) {
						setResult(TIMEOUT_STATUS, detector, null);
					}
				}
			}
		} finally {
			lock.unlock();
		}
	}

	/** 在 PostgreSQLDetector.onResult 中读取 source，可从该调用定位这一状态的使用时机。 */
	public PostgreSQLDataSource getSource() {
		return source;
	}

	/**
	 * 以 {@code result} 选择分支，本实现分别处理 {@code OK_STATUS}、{@code ERROR_STATUS}、{@code TIMEOUT_STATUS} 等取值。
	 */
	public void setResult(int result, PostgreSQLDetector detector, Object attr) {
		this.isChecking.set(false);
		switch (result) {
		case OK_STATUS:
			setOk(detector);
			break;
		case ERROR_STATUS:
			setError(detector);
			break;
		case TIMEOUT_STATUS:
			setTimeout(detector);
			break;
		}
		if (this.status != OK_STATUS) {
			switchSourceIfNeed("heartbeat error");
		}
	}

	/** 后续调用可在 PhysicalDBPool.next 中继续追踪。 */
	private void switchSourceIfNeed(String reason) {
		int switchType = source.getHostConfig().getSwitchType();
		if (switchType == DataHostConfig.NOT_SWITCH_DS) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("not switch datasource ,for switchType is " + DataHostConfig.NOT_SWITCH_DS);
				return;
			}
			return;
		}
		PhysicalDBPool pool = this.source.getDbPool();
		int curDatasourceHB = pool.getSource().getHeartbeat().getStatus();
		// read node can't switch ,only write node can switch
		if (pool.getWriteType() == PhysicalDBPool.WRITE_ONLYONE_NODE && !source.isReadNode()
				&& curDatasourceHB != DBHeartbeat.OK_STATUS && pool.getSources().length > 1) {
			synchronized (pool) {
				// try to see if need switch datasource
				curDatasourceHB = pool.getSource().getHeartbeat().getStatus();
				if (curDatasourceHB != DBHeartbeat.INIT_STATUS && curDatasourceHB != DBHeartbeat.OK_STATUS) {
					int curIndex = pool.getActivedIndex();
					int nextId = pool.next(curIndex);
					PhysicalDatasource[] allWriteNodes = pool.getSources();
					while (true) {
						if (nextId == curIndex) {
							break;
						}
						PhysicalDatasource theSource = allWriteNodes[nextId];
						DBHeartbeat theSourceHB = theSource.getHeartbeat();
						int theSourceHBStatus = theSourceHB.getStatus();
						if (theSourceHBStatus == DBHeartbeat.OK_STATUS) {
							if (switchType == DataHostConfig.SYN_STATUS_SWITCH_DS) {
								if (Integer.valueOf(0).equals(theSourceHB.getSlaveBehindMaster())) {
									LOGGER.info("try to switch datasource ,slave is synchronized to master "
											+ theSource.getConfig());
									pool.switchSourceOrVoted(nextId, true, reason);
									break;
								} else {
									LOGGER.warn(
											"ignored  datasource ,slave is not  synchronized to master , slave behind master :"
													+ theSourceHB.getSlaveBehindMaster() + " " + theSource.getConfig());
								}
							} else {
								// normal switch
								LOGGER.info("try to switch datasource ,not checked slave synchronize status "
										+ theSource.getConfig());
								pool.switchSourceOrVoted(nextId, true, reason);
								break;
							}

						}
						nextId = pool.next(nextId);
					}

				}
			}
		}
	}

	private void setTimeout(PostgreSQLDetector detector) {
		this.isChecking.set(false);
		status = DBHeartbeat.TIMEOUT_STATUS;
	}

	/** 本方法的后续处理可从 PostgreSQLHeartbeat.heartbeat 继续跟踪。 */
	private void setError(PostgreSQLDetector detector) {
		// should continues check error status
		if (			this.errorCount.incrementAndGet() < maxRetryCount) {

			if (detector != null && !detector.isQuit()) {
				heartbeat(); // error count not enough, heart beat again
			}
			// return;
		} else {
			if (detector != null) {
				detector.quit();
			}

			this.status = ERROR_STATUS;
			this.errorCount.set(0);;

		}
	}

	/**
	 * 以 {@code status} 选择分支，本实现分别处理 {@code DBHeartbeat.TIMEOUT_STATUS}、{@code DBHeartbeat.OK_STATUS} 等取值。
	 */
	private void setOk(PostgreSQLDetector detector) {
		recorder.set(detector.getLasstReveivedQryTime() - detector.getLastSendQryTime());
		switch (status) {
		case DBHeartbeat.TIMEOUT_STATUS:
			this.status = DBHeartbeat.INIT_STATUS;
			this.errorCount.set(0);;
			if (isStop.get()) {
				detector.quit();
			} else {
				heartbeat();// timeout, heart beat again
			}
			break;
		case DBHeartbeat.OK_STATUS:
			break;
		default:
			this.status = OK_STATUS;
			this.errorCount.set(0);;
		}
		if (isStop.get()) {
			detector.quit();
		}
	}

}
