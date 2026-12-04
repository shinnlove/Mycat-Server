package io.mycat.memory.unsafe.storage;



import io.mycat.memory.unsafe.utils.MycatPropertyConf;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 从 MyCatMemory 的构造器 可以跟到这里的构造过程。
 * Created by zagnix on 2016/6/3.
 */
public class DataNodeDiskManager {

    private MycatPropertyConf conf;
    private  boolean deleteFilesOnStop;
    private  SerializerManager serializerManager;

    public DataNodeDiskManager(MycatPropertyConf conf, boolean deleteFilesOnStop, SerializerManager  serializerManager){
        this.conf = conf;
        this.deleteFilesOnStop = deleteFilesOnStop;
        this.serializerManager = serializerManager;
    }

    /** 每次调用都构造新的 DataNodeFileManager，返回对象的生命周期由接收方管理。 */
    public DataNodeFileManager diskBlockManager() throws IOException {
        return new DataNodeFileManager(conf, deleteFilesOnStop);
    }


    /**
     * 把本次操作得到的数据封装为新的 DiskRowWriter 返回给调用方。
     * A short circuited method to get a block writer that can write data directly to disk.
     * The Block will be appended to the File specified by filename. Callers should handle error
     * cases.
     */
    public DiskRowWriter getDiskWriter(
            ConnectionId blockId,
            File file,
            SerializerInstance serializerInstance,
            int bufferSize) throws IOException {
        boolean syncWrites = conf.getBoolean("mycat.merge.sync", false);
        return new DiskRowWriter(file, serializerInstance, bufferSize,new FileOutputStream(file),
                syncWrites,blockId);
    }
}
