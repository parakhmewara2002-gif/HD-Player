/*
 * Copyright 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.hdplayer.core.player.avi;

import static java.lang.annotation.ElementType.TYPE_USE;

import androidx.annotation.IntDef;
import androidx.media3.common.C;
import androidx.media3.common.util.Assertions;
import androidx.media3.common.util.Util;
import androidx.media3.extractor.ExtractorInput;
import androidx.media3.extractor.SeekMap;
import androidx.media3.extractor.SeekPoint;
import androidx.media3.extractor.TrackOutput;
import com.hdplayer.core.player.PlaybackDiagnostics;
import androidx.media3.common.util.ParsableByteArray;
import java.io.EOFException;
import java.io.IOException;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;

/** Reads chunks holding sample data. */
/* package */ final class ChunkReader {

  /** Parser states. */
  @Documented
  @Retention(RetentionPolicy.SOURCE)
  @Target(TYPE_USE)
  @IntDef({
    CHUNK_TYPE_VIDEO_COMPRESSED,
    CHUNK_TYPE_VIDEO_UNCOMPRESSED,
    CHUNK_TYPE_AUDIO,
  })
  private @interface ChunkType {}

  private static final int INITIAL_INDEX_SIZE = 512;
  private static final int CHUNK_TYPE_VIDEO_COMPRESSED = ('d' << 16) | ('c' << 24);
  private static final int CHUNK_TYPE_VIDEO_UNCOMPRESSED = ('d' << 16) | ('b' << 24);
  private static final int CHUNK_TYPE_AUDIO = ('w' << 16) | ('b' << 24);

  protected final TrackOutput trackOutput;

  /** The chunk id fourCC (example: `01wb`), as defined in the index and the movi. */
  private final int chunkId;

  /** Secondary chunk id. Bad muxers sometimes use an uncompressed video id (db) for key frames */
  private final int alternativeChunkId;

  private final long durationUs;
  private final int streamHeaderChunkCount;

  private int currentChunkSize;
  private int diagLogged;

  // HD Player additions -------------------------------------------------------------------------
  /** All chunks are sync samples (MJPEG video, audio). Many cameras never set the idx1 key flag. */
  private boolean allKeyFrames;

  /** 0 = none, 1 = mu-law, 2 = A-law. G.711 is converted to 16-bit PCM right here. */
  private int g711Law;

  private int convertedChunkBytes;
  private final byte[] g711Scratch = new byte[4096];
  private final byte[] pcmScratch = new byte[8192];

  private static final short[] MULAW_TABLE = new short[256];
  private static final short[] ALAW_TABLE = new short[256];

  static {
    for (int i = 0; i < 256; i++) {
      // ITU-T G.711 mu-law
      int u = ~i & 0xFF;
      int t = ((u & 0x0F) << 3) + 0x84;
      t <<= (u & 0x70) >> 4;
      MULAW_TABLE[i] = (short) ((u & 0x80) != 0 ? (0x84 - t) : (t - 0x84));
      // ITU-T G.711 A-law
      int a = i ^ 0x55;
      int at = (a & 0x0F) << 4;
      int seg = (a & 0x70) >> 4;
      if (seg == 0) {
        at += 8;
      } else if (seg == 1) {
        at += 0x108;
      } else {
        at += 0x108;
        at <<= seg - 1;
      }
      ALAW_TABLE[i] = (short) ((a & 0x80) != 0 ? at : -at);
    }
  }

  public void setAllKeyFrames(boolean allKeyFrames) {
    this.allKeyFrames = allKeyFrames;
  }

  public void setG711Law(int g711Law) {
    this.g711Law = g711Law;
  }
  private int bytesRemainingInCurrentChunk;

  /** Number of chunks as calculated by the index */
  private int currentChunkIndex;

  private int indexChunkCount;
  private int indexSize;
  private long firstIndexChunkOffset;
  private long[] keyFrameOffsets;
  private int[] keyFrameIndices;

  public ChunkReader(
      int id,
      @C.TrackType int trackType,
      long durationUs,
      int streamHeaderChunkCount,
      TrackOutput trackOutput) {
    Assertions.checkArgument(trackType == C.TRACK_TYPE_AUDIO || trackType == C.TRACK_TYPE_VIDEO);
    this.durationUs = durationUs;
    this.streamHeaderChunkCount = streamHeaderChunkCount;
    this.trackOutput = trackOutput;
    @ChunkType
    int chunkType =
        trackType == C.TRACK_TYPE_VIDEO ? CHUNK_TYPE_VIDEO_COMPRESSED : CHUNK_TYPE_AUDIO;
    chunkId = getChunkIdFourCc(id, chunkType);
    alternativeChunkId =
        trackType == C.TRACK_TYPE_VIDEO ? getChunkIdFourCc(id, CHUNK_TYPE_VIDEO_UNCOMPRESSED) : -1;
    firstIndexChunkOffset = C.INDEX_UNSET;
    keyFrameOffsets = new long[INITIAL_INDEX_SIZE];
    keyFrameIndices = new int[INITIAL_INDEX_SIZE];
  }

  public void appendIndexChunk(long offset, boolean isKeyFrame) {
    if (firstIndexChunkOffset == C.INDEX_UNSET) {
      firstIndexChunkOffset = offset;
    }
    if (isKeyFrame || allKeyFrames) {
      if (indexSize == keyFrameIndices.length) {
        keyFrameOffsets = Arrays.copyOf(keyFrameOffsets, keyFrameOffsets.length * 3 / 2);
        keyFrameIndices = Arrays.copyOf(keyFrameIndices, keyFrameIndices.length * 3 / 2);
      }
      keyFrameOffsets[indexSize] = offset;
      keyFrameIndices[indexSize] = indexChunkCount;
      indexSize++;
    }
    indexChunkCount++;
  }

  public void advanceCurrentChunk() {
    currentChunkIndex++;
  }

  public long getCurrentChunkTimestampUs() {
    return getChunkTimestampUs(currentChunkIndex);
  }

  public long getFrameDurationUs() {
    return getChunkTimestampUs(/* chunkIndex= */ 1);
  }

  public void compactIndex() {
    keyFrameOffsets = Arrays.copyOf(keyFrameOffsets, indexSize);
    keyFrameIndices = Arrays.copyOf(keyFrameIndices, indexSize);
  }

  public boolean handlesChunkId(int chunkId) {
    return this.chunkId == chunkId || alternativeChunkId == chunkId;
  }

  public boolean isCurrentFrameAKeyFrame() {
    return allKeyFrames || Arrays.binarySearch(keyFrameIndices, currentChunkIndex) >= 0;
  }

  public boolean isVideo() {
    return (chunkId & CHUNK_TYPE_VIDEO_COMPRESSED) == CHUNK_TYPE_VIDEO_COMPRESSED;
  }

  public boolean isAudio() {
    return (chunkId & CHUNK_TYPE_AUDIO) == CHUNK_TYPE_AUDIO;
  }

  /** Prepares for parsing a chunk with the given {@code size}. */
  public void onChunkStart(int size) {
    currentChunkSize = size;
    bytesRemainingInCurrentChunk = size;
    convertedChunkBytes = 0;
  }

  /**
   * Provides data associated to the current chunk and returns whether the full chunk has been
   * parsed.
   */
  public boolean onChunkData(ExtractorInput input) throws IOException {
    if (g711Law != 0) {
      int toRead = Math.min(bytesRemainingInCurrentChunk, g711Scratch.length);
      if (toRead > 0) {
        int read = input.read(g711Scratch, 0, toRead);
        if (read == C.RESULT_END_OF_INPUT) {
          throw new EOFException();
        }
        short[] table = g711Law == 1 ? MULAW_TABLE : ALAW_TABLE;
        for (int i = 0; i < read; i++) {
          short v = table[g711Scratch[i] & 0xFF];
          pcmScratch[2 * i] = (byte) (v & 0xFF);
          pcmScratch[2 * i + 1] = (byte) ((v >> 8) & 0xFF);
        }
        trackOutput.sampleData(new ParsableByteArray(pcmScratch, 2 * read), 2 * read);
        convertedChunkBytes += 2 * read;
        bytesRemainingInCurrentChunk -= read;
      }
    } else {
      bytesRemainingInCurrentChunk -=
          trackOutput.sampleData(input, bytesRemainingInCurrentChunk, false);
    }
    boolean done = bytesRemainingInCurrentChunk == 0;
    if (done) {
      if (currentChunkSize > 0) {
        if (diagLogged < 3) {
          diagLogged++;
          PlaybackDiagnostics.INSTANCE.record(
              "avi "
                  + (isAudio() ? "audio" : "video")
                  + " chunk#"
                  + currentChunkIndex
                  + " ts="
                  + getCurrentChunkTimestampUs()
                  + "us size="
                  + currentChunkSize
                  + " idxChunks="
                  + indexChunkCount
                  + " hdrLen="
                  + streamHeaderChunkCount
                  + " durUs="
                  + durationUs);
        }
        trackOutput.sampleMetadata(
            getCurrentChunkTimestampUs(),
            (isCurrentFrameAKeyFrame() ? C.BUFFER_FLAG_KEY_FRAME : 0),
            g711Law != 0 ? convertedChunkBytes : currentChunkSize,
            0,
            null);
      }
      advanceCurrentChunk();
    }
    return done;
  }

  public void seekToPosition(long position) {
    if (indexSize == 0) {
      currentChunkIndex = 0;
    } else {
      int index =
          Util.binarySearchFloor(
              keyFrameOffsets, position, /* inclusive= */ true, /* stayInBounds= */ true);
      currentChunkIndex = keyFrameIndices[index];
    }
  }

  public SeekMap.SeekPoints getSeekPoints(long timeUs) {
    if (indexSize == 0) {
      // Return the offset of the first chunk as there are no keyframes in the index.
      return new SeekMap.SeekPoints(
          new SeekPoint(/* timeUs= */ 0, /* position= */ firstIndexChunkOffset));
    }
    int targetFrameIndex = (int) (timeUs / getFrameDurationUs());
    int keyFrameIndex =
        Util.binarySearchFloor(
            keyFrameIndices, targetFrameIndex, /* inclusive= */ true, /* stayInBounds= */ true);
    if (keyFrameIndices[keyFrameIndex] == targetFrameIndex) {
      return new SeekMap.SeekPoints(getSeekPoint(keyFrameIndex));
    }
    // The target frame is not a key frame, we look for the two closest ones.
    SeekPoint precedingKeyFrameSeekPoint = getSeekPoint(keyFrameIndex);
    if (keyFrameIndex + 1 < keyFrameOffsets.length) {
      return new SeekMap.SeekPoints(precedingKeyFrameSeekPoint, getSeekPoint(keyFrameIndex + 1));
    } else {
      return new SeekMap.SeekPoints(precedingKeyFrameSeekPoint);
    }
  }

  private long getChunkTimestampUs(int chunkIndex) {
    int chunkCount = streamHeaderChunkCount;
    // HD Player fix: for audio streams with a non-zero dwSampleSize (PCM, mu-law, A-law, ...) the header
    // dwLength counts samples, not chunks. Using it spreads every audio chunk over the first few
    // milliseconds, so the renderer drops all audio as "late". Prefer the real chunk count from idx1.
    if (isAudio() && indexChunkCount > 0 && indexChunkCount < streamHeaderChunkCount) {
      chunkCount = indexChunkCount;
    }
    return durationUs * chunkIndex / Math.max(chunkCount, 1);
  }

  private SeekPoint getSeekPoint(int keyFrameIndex) {
    return new SeekPoint(
        keyFrameIndices[keyFrameIndex] * getFrameDurationUs(), keyFrameOffsets[keyFrameIndex]);
  }

  private static int getChunkIdFourCc(int streamId, @ChunkType int chunkType) {
    int tens = streamId / 10;
    int ones = streamId % 10;
    return (('0' + ones) << 8) | ('0' + tens) | chunkType;
  }
}
