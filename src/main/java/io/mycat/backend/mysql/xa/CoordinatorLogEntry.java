package io.mycat.backend.mysql.xa;

import io.mycat.util.TimeUtil;

import java.io.Serializable;

/**
 * 记录分布式事务协调标识和参与者集合，恢复时据此逐个处理后端分支。
 * Created by zhangchao on 2016/10/17.
 */
public class CoordinatorLogEntry implements Serializable {

    private static final long serialVersionUID = -919666492191340531L;

    public final String id;

//    public final boolean wasCommitted;
    public long createTime;
    public final ParticipantLogEntry[] participants;


    public CoordinatorLogEntry(String coordinatorId,
                               ParticipantLogEntry[] participantDetails) {
        this(coordinatorId, false, participantDetails, null, TimeUtil.currentTimeMillis());
    }

    /** 构造时保留 id、wasCommitted、participants，这些值随同一实例传给后续操作。 */
    public CoordinatorLogEntry(String coordinatorId, boolean wasCommitted,
                               ParticipantLogEntry[] participants) {
        createTime = TimeUtil.currentTimeMillis();
        this.id = coordinatorId;
//        this.wasCommitted = wasCommitted;
        this.participants = participants;
    }

    /** 构造时保留 createTime、id、wasCommitted、participants，这些值随同一实例传给后续操作。 */
    public CoordinatorLogEntry(String coordinatorId, boolean wasCommitted,
                               ParticipantLogEntry[] participants, String superiorCoordinatorId, long creteTime) {
        this.createTime = creteTime;
        this.id = coordinatorId;
        //        this.wasCommitted = wasCommitted;
        this.participants = participants;
    }




}
