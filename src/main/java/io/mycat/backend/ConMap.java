package io.mycat.backend;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import io.mycat.MycatServer;
import io.mycat.backend.datasource.PhysicalDatasource;
import io.mycat.backend.jdbc.JDBCConnection;
import io.mycat.backend.mysql.nio.MySQLConnection;
import io.mycat.net.NIOProcessor;

/** 将物理数据源内的连接按数据库组织为 ConQueue，借连接时先尝试命中所需的库。 */
public class ConMap {
	
	// key -schema
	private final ConcurrentHashMap<String, ConQueue> items = new ConcurrentHashMap<String, ConQueue>();

	/** 遇到相同键时保留已存在的条目，避免后到的登记覆盖先前对象。 */
	public ConQueue getSchemaConQueue(String schema) {
		ConQueue queue = items.get(schema);
		if (queue == null) {
			ConQueue newQueue = new ConQueue();
			queue = items.putIfAbsent(schema, newQueue);
			return (queue == null) ? newQueue : queue;
		}
		return queue;
	}

	/** {@code con != null} 成立时直接返回 {@code con}，其余输入继续走后面的分支。 */
	public BackendConnection tryTakeCon(final String schema, boolean autoCommit) {
		final ConQueue queue = items.get(schema);
		BackendConnection con = tryTakeCon(queue, autoCommit);
		if (con != null) {
			return con;
		} else {
			for (ConQueue queue2 : items.values()) {
				if (queue != queue2) {
					con = tryTakeCon(queue2, autoCommit);
					if (con != null) {
						return con;
					}
				}
			}
		}
		return null;

	}

	/**
	 * {@code queue != null && ((con = queue.takeIdleCon(autoCommit)) != null)} 成立时直接返回 {@code con}，其余输入继续走后面的分支。
	 */
	private BackendConnection tryTakeCon(ConQueue queue, boolean autoCommit) {

		BackendConnection con = null;
		if (queue != null && ((con = queue.takeIdleCon(autoCommit)) != null)) {
			return con;
		} else {
			return null;
		}

	}

	public Collection<ConQueue> getAllConQueue() {
		return items.values();
	}

	/** 在 PhysicalDatasource.getActiveCountForSchema 中可查到这里的实参和返回后的处理。 */
	public int getActiveCountForSchema(String schema,
			PhysicalDatasource dataSouce) {
		int total = 0;
		for (NIOProcessor processor : MycatServer.getInstance().getProcessors()) {
			for (BackendConnection con : processor.getBackends().values()) {
				if (con instanceof MySQLConnection) {
					MySQLConnection mysqlCon = (MySQLConnection) con;

					if (mysqlCon.getSchema().equals(schema)
							&& mysqlCon.getPool() == dataSouce
							&& mysqlCon.isBorrowed()) {
							total++;
					}

                }else if (con instanceof JDBCConnection) {
                    JDBCConnection jdbcCon = (JDBCConnection) con;
                    if (jdbcCon.getSchema().equals(schema) && jdbcCon.getPool() == dataSouce
							&& jdbcCon.isBorrowed()) {
                            total++;
                    }
                }
            }
        }
        return total;
    }

	/** 在 PhysicalDatasource.getActiveCount 中可查到这里的实参和返回后的处理。 */
	public int getActiveCountForDs(PhysicalDatasource dataSouce) {
		int total = 0;
		for (NIOProcessor processor : MycatServer.getInstance().getProcessors()) {
			for (BackendConnection con : processor.getBackends().values()) {
				if (con instanceof MySQLConnection) {
					MySQLConnection mysqlCon = (MySQLConnection) con;

					if (mysqlCon.getPool() == dataSouce
							&& mysqlCon.isBorrowed() && !mysqlCon.isClosed()) {
							total++;
					}

                } else if (con instanceof JDBCConnection) {
                    JDBCConnection jdbcCon = (JDBCConnection) con;
                    if (jdbcCon.getPool() == dataSouce
							&& jdbcCon.isBorrowed() && !jdbcCon.isClosed()) {
                            total++;
                    }
                }
            }
        }
        return total;
    }

    /** 在 PhysicalDatasource.calcTotalCount 中可查到这里的实参和返回后的处理。 */
    public int getTotalCountForDs(PhysicalDatasource dataSouce) {
        int total = 0;
        for (NIOProcessor processor : MycatServer.getInstance().getProcessors()) {
            for (BackendConnection con : processor.getBackends().values()) {
                if (con instanceof MySQLConnection) {
                    MySQLConnection mysqlCon = (MySQLConnection) con;
                    if (mysqlCon.getPool() == dataSouce && !mysqlCon.isClosed()) {
                        total++;
                    }

                } else if (con instanceof JDBCConnection) {
                    JDBCConnection jdbcCon = (JDBCConnection) con;
                    if (jdbcCon.getPool() == dataSouce && !jdbcCon.isClosed()) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    /** 调用现场见 PhysicalDatasource.clearCons，可从那里追踪本次操作所处的流程。 */
    public void clearConnections(String reason, PhysicalDatasource dataSouce) {
        for (NIOProcessor processor : MycatServer.getInstance().getProcessors()) {
            ConcurrentMap<Long, BackendConnection> map = processor.getBackends();
            Iterator<Entry<Long, BackendConnection>> itor = map.entrySet().iterator();
            while (itor.hasNext()) {
                Entry<Long, BackendConnection> entry = itor.next();
                BackendConnection con = entry.getValue();
                if (con instanceof MySQLConnection) {
                    if (((MySQLConnection) con).getPool() == dataSouce) {
                        con.close(reason);
                        itor.remove();
                    }
                } else if((con instanceof JDBCConnection)
						&& (((JDBCConnection) con).getPool() == dataSouce)){
                        con.close(reason);
                        itor.remove();
                }
            }

		}
		items.clear();
	}
}