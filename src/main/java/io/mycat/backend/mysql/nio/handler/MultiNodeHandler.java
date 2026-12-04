/*
 * Copyright (c) 2020, OpenCloudDB/MyCAT and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software;Designed and Developed mainly by many Chinese 
 * opensource volunteers. you can redistribute it and/or modify it under the 
 * terms of the GNU General Public License version 2 only, as published by the
 * Free Software Foundation.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 * 
 * Any questions about this component can be directed to it's project Web address 
 * https://code.google.com/p/opencloudb/.
 *
 */
package io.mycat.backend.mysql.nio.handler;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;

import io.mycat.backend.BackendConnection;
import io.mycat.config.ErrorCode;
import io.mycat.net.mysql.ErrorPacket;
import io.mycat.server.NonBlockingSession;
import io.mycat.util.StringUtil;

/**
 * 多节点操作共享的完成计数和错误处理。最后一个响应到达才允许把整次操作报告给客户端。
 * @author mycat
 */
abstract class MultiNodeHandler implements ResponseHandler, Terminatable {
	private static final Logger LOGGER = LoggerFactory
			.getLogger(MultiNodeHandler.class);
	protected final ReentrantLock lock = new ReentrantLock();
	protected final NonBlockingSession session;
	private AtomicBoolean isFailed = new AtomicBoolean(false);
	protected volatile String error;
	protected byte packetId;
	public final AtomicBoolean errorRepsponsed = new AtomicBoolean(false);
	
	public MultiNodeHandler(NonBlockingSession session) {
		if (session == null) {
			throw new IllegalArgumentException("session is null!");
		}
		this.session = session;
	}

	public void setFail(String errMsg) {
		isFailed.set(true);
		error = errMsg;
	}

	public boolean isFail() {
		return isFailed.get();
	}

	protected int nodeCount;

	private Runnable terminateCallBack;

	/** 这段逻辑需要协调共享状态，进入和退出临界区的边界由同一把锁确定。 */
	@Override
	public void terminate(Runnable terminateCallBack) {
		boolean zeroReached = false;
		lock.lock();
		try {
			if (nodeCount > 0) {
				this.terminateCallBack = terminateCallBack;
			} else {
				zeroReached = true;
			}
		} finally {
			lock.unlock();
		}
		if (zeroReached) {
			terminateCallBack.run();
		}
	}

	/** 通过会话判断连接能否归还，避免在事务或其他仍需该连接的阶段提前释放。 */
	protected boolean canClose(BackendConnection conn, boolean tryErrorFinish) {

		// realse this connection if safe
		session.releaseConnectionIfSafe(conn, LOGGER.isDebugEnabled(), false);
		boolean allFinished = false;
		if (tryErrorFinish) {
			allFinished = this.decrementCountBy(1);
			this.tryErrorFinished(allFinished);
		}

		return allFinished;
	}

	/**
	 * 这段逻辑需要协调共享状态，进入和退出临界区的边界由同一把锁确定。
	 * 对应调用见 RollbackNodeHandler.rollback。
	 */
	protected void decrementCountToZero() {
		Runnable callback;
		lock.lock();
		try {
			nodeCount = 0;
			callback = this.terminateCallBack;
			this.terminateCallBack = null;
		} finally {
			lock.unlock();
		}
		if (callback != null) {
			callback.run();
		}
	}

	/** 取得后端连接失败，更新尚未完成的节点数，等待相应的收尾条件成立。 */
	public void connectionError(Throwable e, BackendConnection conn) {
		setFail("backend connect: "+e);
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(this.toString() +"on connectionError " + conn + "  is has Error"+ errorRepsponsed.get() +"  not receive num"+nodeCount);
		}
		final boolean canClose = decrementCountBy(1);
		// 需要把Throwable e的错误信息保存下来（setFail()）， 否则会导致响应 
		//null信息，结果mysql命令行等客户端查询结果是"Query OK"！！
		// @author Uncle-pan
		// @since 2016-03-26
		//if(canClose){
		//}
		LOGGER.warn(this + "backend connect", e);
//		if(canClose) {
//		}
		this.tryErrorFinished(canClose);
	}

	/** 后端返回 MySQL 错误包，更新尚未完成的节点数，等待相应的收尾条件成立。 */
	public void errorResponse(byte[] data, BackendConnection conn) {
		session.releaseConnectionIfSafe(conn, LOGGER.isDebugEnabled(), false);
		ErrorPacket err = new ErrorPacket();
		err.read(data);
		
		String errmsg = new String(err.message);
		this.setFail(errmsg);
		
		LOGGER.warn(this.toString() +"error response from " + conn + " err " + errmsg + " code:" + err.errno);
		
		this.tryErrorFinished(this.decrementCountBy(1));
	}

	/** 后续调用可在 NonBlockingSession.clearResources 中继续追踪。 */
	public boolean clearIfSessionClosed(NonBlockingSession session) {
		if (session.closed()) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("session closed ,clear resources " + session);
			}

			session.clearResources(true);
			this.clearResources();
			return true;
		} else {
			return false;
		}

	}

	/**
	 * 这段逻辑需要协调共享状态，进入和退出临界区的边界由同一把锁确定。
	 * 对应调用见 MultiNodeQueryHandler.rowEofResponse。
	 */
	protected boolean decrementCountBy(int finished) {
		boolean zeroReached = false;
		Runnable callback = null;
		lock.lock();
		try {
			nodeCount -= finished;
			zeroReached = nodeCount == 0;
			if (zeroReached) {
				callback = this.terminateCallBack;
				this.terminateCallBack = null;
			}
		} finally {
			lock.unlock();
		}
		if (zeroReached && callback != null) {
			callback.run();
		}
		return zeroReached;
	}

	/** 在本次处理中把 error 置为 {@code null}，再将 packetId 更新为 {@code 0}。 */
	protected void reset(int initCount) {
		nodeCount = initCount;
		isFailed.set(false);
		error = null;
		packetId = 0;
	}

	protected ErrorPacket createErrPkg(String errmgs) {
		ErrorPacket err = new ErrorPacket();
		lock.lock();
		try {
			err.packetId = ++packetId;
		} finally {
			lock.unlock();
		}
		err.errno = ErrorCode.ER_UNKNOWN_ERROR;
		err.message = StringUtil.encode(errmgs, session.getSource().getCharset());
		return err;
	}

	/**
	 * 错误直接写回当前前端连接，调用处可继续检查传入的 MySQL 错误码及对应触发条件。
	 * 对应调用见 MultiNodeQueryHandler.handleDataProcessException。
	 */
	protected void tryErrorFinished(boolean allEnd) {
		if (allEnd && !session.closed()) {
			

			// clear session resources,release all
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug(this.toString()+"error all end ,clear session resource ");
				LOGGER.debug("error all end ,clear session resource ");
			}
			if (session.getSource().isAutocommit()) {
				session.closeAndClearResources(error);
			} else {
				session.getSource().setTxInterrupt(this.error);
				// clear resouces
				clearResources();
			}
			if (errorRepsponsed.compareAndSet(false, true)) {
				//createErrPkg(this.error).write(session.getSource());
				session.getSource().writeErrMessage(ErrorCode.ER_UNKNOWN_ERROR, this.error);
			}
		}

	}

	/** 后端连接已关闭，更新尚未完成的节点数，等待相应的收尾条件成立。 */
	public void connectionClose(BackendConnection conn, String reason) {
		this.setFail("closed connection:" + reason + " con:" + conn);
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(this.toString()+ "closed connection:" + reason + " con:" + conn);
		}
		boolean finished = false;
		lock.lock();
		try {
			finished = (this.nodeCount == 0);

		} finally {
			lock.unlock();
		}
		if (finished == false) {
			finished = this.decrementCountBy(1);
		}
		if (error == null) {
			error = "back connection closed ";
		}
		tryErrorFinished(finished);
	}

	public void clearResources() {
	}
}