
package io.mycat.backend.mysql.xa;

import io.mycat.backend.mysql.nio.handler.MultiNodeCoordinator;
import io.mycat.sqlengine.SQLQueryResult;
import io.mycat.sqlengine.SQLQueryResultListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * 从 MycatServer.performXARecoveryLog 可以跟到这里的构造过程。
 * Created by zhangwy on 2018/12/16.
 */
public class XACommitCallback implements SQLQueryResultListener<SQLQueryResult<Map<String, String>>> {

    private static final Logger LOGGER = LoggerFactory.getLogger(XACommitCallback.class);

    private final String xaId;
    private final ParticipantLogEntry participantLogEntry;

    public XACommitCallback(String xaId, ParticipantLogEntry participantLogEntry) {
        this.xaId = xaId;
        this.participantLogEntry = participantLogEntry;
    }

    /** 恢复时接收 XA COMMIT 执行结果，成功后修改相应参与者状态，将尚未完成的分支留给后续处理。 */
    public void onResult(SQLQueryResult<Map<String, String>> result) {
        //		SQLQueryResult<Map<String, String>> queryRestl=new SQLQueryResult<Map<String, String>>(this.result,!failed, dataNode,errorMsg);
        if (result.isSuccess()) {
            //recovery log
            LOGGER.debug("onResult success on xa commit {},{}", xaId, participantLogEntry.resourceName);
            CoordinatorLogEntry coordinatorLogEntry = MultiNodeCoordinator.inMemoryRepository.get(xaId);
            for (int i = 0; i < coordinatorLogEntry.participants.length; i++) {
                if (coordinatorLogEntry.participants[i].resourceName.equals(participantLogEntry.resourceName)) {
                    coordinatorLogEntry.participants[i].txState = TxState.TX_COMMITED_STATE;
                }
            }
            MultiNodeCoordinator.inMemoryRepository.put(xaId, coordinatorLogEntry);
            MultiNodeCoordinator.fileRepository.writeCheckpoint(xaId, MultiNodeCoordinator.inMemoryRepository.getAllCoordinatorLogEntries());

        } else {
            String errorMsg = result.getErrMsg();
            LOGGER.error(errorMsg);
            if (errorMsg.indexOf("Unknown XID") > -1) {
                //todo unknow xaId how do
                CoordinatorLogEntry coordinatorLogEntry = MultiNodeCoordinator.inMemoryRepository.get(xaId);
                for (int i = 0; i < coordinatorLogEntry.participants.length; i++) {
                    if (coordinatorLogEntry.participants[i].resourceName.equals(participantLogEntry.resourceName)) {
                        coordinatorLogEntry.participants[i].txState = TxState.TX_COMMITED_STATE;
                    }
                }
                MultiNodeCoordinator.inMemoryRepository.put(xaId, coordinatorLogEntry);
                MultiNodeCoordinator.fileRepository.writeCheckpoint(xaId, MultiNodeCoordinator.inMemoryRepository.getAllCoordinatorLogEntries());
            }
        }

        LOGGER.debug("[CALLBACK][XA COMMIT] when Mycat start");


    }
}