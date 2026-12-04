package io.mycat.config.loader.zkprocess.zookeeper;

/**
 * 从 SwitchCommitListener.checkCommit 可以跟到这里的 getClusterNodes 调用。
 * Created by magicdoom on 2016/12/21.
 */
public class ClusterInfo {
    private int clusterSize;
    private String clusterNodes;


    public int getClusterSize() {
        return clusterSize;
    }

    public void setClusterSize(int clusterSize) {
        this.clusterSize = clusterSize;
    }

    /** 在 SwitchCommitListener.checkCommit 中读取 clusterNodes，可从该调用定位这一状态的使用时机。 */
    public String getClusterNodes() {
        return clusterNodes;
    }

    public void setClusterNodes(String clusterNodes) {
        this.clusterNodes = clusterNodes;
    }


}
