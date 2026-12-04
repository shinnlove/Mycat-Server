/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.mycat.memory.unsafe.utils.sort;

import com.google.common.io.ByteStreams;
import com.google.common.io.Closeables;
import io.mycat.memory.unsafe.Platform;
import io.mycat.memory.unsafe.storage.ConnectionId;
import io.mycat.memory.unsafe.storage.SerializerManager;


import java.io.*;

/**
 * 从 BytesToBytesMap.next 可以跟到这里的 loadNext 调用。
 * Reads spill files written by {@link UnsafeSorterSpillWriter} (see that class for a description
 * of the file format).
 */
public final class UnsafeSorterSpillReader extends UnsafeSorterIterator implements Closeable {

  private InputStream in;
  private DataInputStream din;

  // Variables that change with every record read:
  private int recordLength;
  private long keyPrefix;
  private int numRecords;
  private int numRecordsRemaining;

  private byte[] arr = new byte[1024 * 1024];
  private Object baseObject = arr;
  private final long baseOffset = Platform.BYTE_ARRAY_OFFSET;

  /** 在 UnsafeSorterSpillWriter.getReader 中可查到这里的实参和返回后的处理。 */
  public UnsafeSorterSpillReader(
      SerializerManager serializerManager,
      File file,
      ConnectionId blockId) throws IOException {
    assert (file.length() > 0);
    final BufferedInputStream bs = new BufferedInputStream(new FileInputStream(file));
    try {
      this.in = serializerManager.wrapForCompression(blockId,bs);
      this.din = new DataInputStream(this.in);
      numRecords = numRecordsRemaining = din.readInt();
    } catch (IOException e) {
      Closeables.close(bs, /* swallowIOException = */ true);
      throw e;
    }
  }

  @Override
  public int getNumRecords() {
    return numRecords;
  }

  /** 判断条件为 {@code (numRecordsRemaining > 0)}。 */
  @Override
  public boolean hasNext() {
    return (numRecordsRemaining > 0);
  }

  /** 后续调用可在 UnsafeSorterSpillReader.close 中继续追踪。 */
  @Override
  public void loadNext() throws IOException {
    recordLength = din.readInt();
    keyPrefix = din.readLong();
    if (recordLength > arr.length) {
      arr = new byte[recordLength];
      baseObject = arr;
    }
    ByteStreams.readFully(in, arr, 0, recordLength);
    numRecordsRemaining--;
    if (numRecordsRemaining == 0) {
      close();
    }
  }

  /** 在 BytesToBytesMap.next 中读取 baseObject，可从该调用定位这一状态的使用时机。 */
  @Override
  public Object getBaseObject() {
    return baseObject;
  }

  /** 在 BytesToBytesMap.next 中读取 baseOffset，可从该调用定位这一状态的使用时机。 */
  @Override
  public long getBaseOffset() {
    return baseOffset;
  }

  /** 在 BytesToBytesMap.next 中读取 recordLength，可从该调用定位这一状态的使用时机。 */
  @Override
  public int getRecordLength() {
    return recordLength;
  }

  @Override
  public long getKeyPrefix() {
    return keyPrefix;
  }

  /** 调用现场见 BytesToBytesMap.next，可从那里追踪本次操作所处的流程。 */
  @Override
  public void close() throws IOException {
   if (in != null) {
     try {
       in.close();
     } finally {
       in = null;
       din = null;
     }
   }
  }
}
