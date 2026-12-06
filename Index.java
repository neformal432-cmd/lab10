package lab8_8;

import java.io.*;
import java.util.*;
import java.util.zip.*;

class KeyComp implements Comparator<String> {
    public int compare(String o1, String o2) {
        return o1.compareTo(o2);
    }
}

class KeyCompReverse implements Comparator<String> {
    public int compare(String o1, String o2) {
        return o2.compareTo(o1);
    }
}

interface IndexBase {
    String[] getKeys(Comparator<String> comp);
    void put(String key, long value);
    boolean contains(String key);
    Long[] get(String key);
}

class IndexOne2N implements Serializable, IndexBase {
    private static final long serialVersionUID = 1L;
    private TreeMap<String, Vector<Long>> map;

    public IndexOne2N() {
        map = new TreeMap<String, Vector<Long>>();
    }

    public String[] getKeys(Comparator<String> comp) {
        String[] result = map.keySet().toArray(new String[0]);
        Arrays.sort(result, comp);
        return result;
    }

    public void put(String key, long value) {
        Vector<Long> arr = map.get(key);
        if (arr == null) {
            arr = new Vector<Long>();
        }
        arr.add(value);
        map.put(key, arr);
    }

    public boolean contains(String key) {
        return map.containsKey(key);
    }

    public Long[] get(String key) {
        Vector<Long> arr = map.get(key);
        if (arr == null) {
            return new Long[0];
        }
        return arr.toArray(new Long[0]);
    }
}

class Buffer {
    static final String zipEntryName = "record";

    static long writeObject(RandomAccessFile raf, Serializable obj, boolean zip) throws IOException {
        long pos = raf.length();
        raf.seek(pos);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
            oos.flush();
        }

        byte[] payload = baos.toByteArray();
        if (zip) {
            payload = compress(payload);
        }

        raf.writeBoolean(zip);
        raf.writeInt(payload.length);
        raf.write(payload);

        return pos;
    }

    static Object readObject(RandomAccessFile raf, long pos, boolean[] wasZipped)
            throws IOException, ClassNotFoundException {
        raf.seek(pos);

        boolean zip = raf.readBoolean();
        wasZipped[0] = zip;

        int len = raf.readInt();
        byte[] payload = new byte[len];
        raf.readFully(payload);

        if (zip) {
            payload = decompress(payload);
        }

        ByteArrayInputStream bis = new ByteArrayInputStream(payload);
        try (ObjectInputStream ois = new ObjectInputStream(bis)) {
            return ois.readObject();
        }
    }

    private static byte[] compress(byte[] data) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos)) {
            zos.putNextEntry(new ZipEntry(zipEntryName));
            zos.write(data);
            zos.closeEntry();
        }
        return bos.toByteArray();
    }

    private static byte[] decompress(byte[] data) throws IOException {
        ByteArrayInputStream bis = new ByteArrayInputStream(data);
        try (ZipInputStream zis = new ZipInputStream(bis)) {
            ZipEntry ze = zis.getNextEntry();
            if (ze == null || ze.getName().equals(zipEntryName) == false) {
                throw new IOException("Invalid compressed record");
            }

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = zis.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        }
    }
}

public class Index implements Serializable, Closeable {
    private static final long serialVersionUID = 1L;

    IndexOne2N firms;
    IndexOne2N works;
    IndexOne2N dates;

    private transient String filename = null;

    public Index() {
        firms = new IndexOne2N();
        works = new IndexOne2N();
        dates = new IndexOne2N();
    }

    public void put(Repair r, long value) {
        firms.put(r.firma, value);
        works.put(r.vidRabot, value);
        dates.put(r.dataIspolneniya, value);
    }

    public static Index load(String name) throws IOException, ClassNotFoundException {
        Index obj = null;
        try {
            FileInputStream file = new FileInputStream(name);
            try (ZipInputStream zis = new ZipInputStream(file)) {
                ZipEntry zen = zis.getNextEntry();
                if (zen == null || zen.getName().equals(Buffer.zipEntryName) == false) {
                    throw new IOException("Invalid block format");
                }
                try (ObjectInputStream ois = new ObjectInputStream(zis)) {
                    obj = (Index) ois.readObject();
                }
            }
        } catch (FileNotFoundException e) {
            obj = new Index();
        }

        if (obj != null) {
            obj.save(name);
        }

        return obj;
    }

    public void save(String name) {
        filename = name;
    }

    public void saveAs(String name) throws IOException {
        FileOutputStream file = new FileOutputStream(name);
        try (ZipOutputStream zos = new ZipOutputStream(file)) {
            zos.putNextEntry(new ZipEntry(Buffer.zipEntryName));
            zos.setLevel(ZipOutputStream.DEFLATED);
            try (ObjectOutputStream oos = new ObjectOutputStream(zos)) {
                oos.writeObject(this);
                oos.flush();
                zos.closeEntry();
                zos.flush();
            }
        }
    }

    public void close() throws IOException {
        if (filename != null) {
            saveAs(filename);
        }
    }
}