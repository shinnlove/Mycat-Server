package io.mycat.backend.mysql.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.mycat.server.ServerConnection;

/**
 * 处理 SQL 执行阶段事件。结束事件可以推动当前客户端连接继续消费排队的语句。
 * sql各自执行阶段（读取，解析，路由，执行，完成）
 * @author funny 2020年7月26日 下午9:36:59
 * @since 1.0.0
 */
public class DefaultSqlExecuteStageListener implements SqlExecuteStageListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultSqlExecuteStageListener.class);

    private ServerConnection source;

    public DefaultSqlExecuteStageListener(ServerConnection source) {
        this.source = source;
    }

    /** 按 {@code stage} 分派处理，分支包括 READ、PARSE、ROUTE、EXECUTE。 */
    @Override
    public void fireEvent(SqlExecuteStage stage) {
        switch (stage) {
        case READ:
            onReadCompleted();
            break;
        case PARSE:
            onParseCompleted();
            break;
        case ROUTE:
            onRouteCompleted();
            break;
        case EXECUTE:
            onExecuteCompleted();
            break;
        case MERGE:
            onMergeCompleted();
            break;
        case END:
            onEndCompleted();
            break;

        }
    }

    private void onReadCompleted() {

    }

    private void onParseCompleted() {

    }

    private void onRouteCompleted() {

    }

    private void onExecuteCompleted() {

    }

    private void onMergeCompleted() {

    }

    /** 后续调用可在 ServerConnection.onEventSqlCompleted 中继续追踪。 */
    private void onEndCompleted() {
        LOGGER.debug("on event sql end");
        source.onEventSqlCompleted();
    }

}

