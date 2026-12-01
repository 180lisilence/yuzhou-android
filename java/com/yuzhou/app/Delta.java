package com.yuzhou.app;

import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * 纯 Java 块级增量升级（不依赖 native bspatch）。
 *
 * patch 格式：
 *   "YZD1" + [int8 type]
 *     type='C' → int32 oldOffset + int32 length，从旧包拷贝
 *     type='A' → int32 length + length 字节，新增数据
 * 读取到流结束即为补丁结束。
 */
public class Delta {

    public static final String MAGIC = "YZD1";

    public static void apply(File base, File patch, File out) throws Exception {
        byte[] old = readAll(new FileInputStream(base));
        InputStream raw = new FileInputStream(patch);
        DataInputStream in = new DataInputStream(raw);
        byte[] magic = new byte[4];
        in.readFully(magic);
        if (magic[0] != 'Y' || magic[1] != 'Z' || magic[2] != 'D' || magic[3] != '1') {
            throw new RuntimeException("不是语舟增量包");
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream(old.length + 4096);
        while (true) {
            int type;
            try {
                type = in.readUnsignedByte();
            } catch (java.io.EOFException eof) {
                break;
            }
            if (type == 'C') {
                int off = in.readInt();
                int len = in.readInt();
                if (off < 0 || len < 0 || off + len > old.length) {
                    throw new RuntimeException("增量包引用了旧包的非法区间");
                }
                bos.write(old, off, len);
            } else if (type == 'A') {
                int len = in.readInt();
                byte[] buf = new byte[len];
                in.readFully(buf);
                bos.write(buf);
            } else {
                throw new RuntimeException("增量包格式错误");
            }
        }
        in.close();
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(bos.toByteArray());
        fos.flush();
        fos.close();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }
}
