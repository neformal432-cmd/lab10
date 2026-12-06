package lab8_8;

import java.io.*;
import java.util.*;

public class Repairs {
    static final String filename = "Repairs.dat";
    static final String filenameBak = "Repairs.~dat";
    static final String idxname = "Repairs.idx";
    static final String idxnameBak = "Repairs.~idx";

    private static String encoding = "utf8";
    private static PrintStream out = System.out;

    public static void main(String[] args) {
        try {
            if (args.length >= 1) {
                String cmd = args[0].trim();

                if (cmd.equals("-?") || cmd.equals("-h")) {
                    printHelp();
                } else if (cmd.equals("-a")) {
                    appendFile(args, false);
                } else if (cmd.equals("-az")) {
                    appendFile(args, true);
                } else if (cmd.equals("-p")) {
                    printFile();
                } else if (cmd.equals("-ps")) {
                    if (printFile(args, false) == false) {
                        System.exit(1);
                    }
                } else if (cmd.equals("-psr")) {
                    if (printFile(args, true) == false) {
                        System.exit(1);
                    }
                } else if (cmd.equals("-d")) {
                    if (args.length != 1) {
                        System.err.println("Invalid number of arguments");
                        System.exit(1);
                    }
                    deleteFile();
                } else if (cmd.equals("-dk")) {
                    if (deleteFile(args) == false) {
                        System.exit(1);
                    }
                } else if (cmd.equals("-f")) {
                    if (findByKey(args) == false) {
                        System.exit(1);
                    }
                } else if (cmd.equals("-fr")) {
                    if (findByKey(args, true) == false) {
                        System.exit(1);
                    }
                } else if (cmd.equals("-fl")) {
                    if (findByKey(args, false) == false) {
                        System.exit(1);
                    }
                } else {
                    System.err.println("Option is not realised: " + cmd);
                    System.exit(1);
                }
            } else {
                System.err.println("Repairs: Nothing to do! Enter -? for options");
            }
        } catch (Exception e) {
            System.err.println("Run/time error: " + e);
            System.exit(1);
        }

        System.err.println("Repairs finished... ");
        System.exit(0);
    }

    private static void printHelp() {
        System.out.println(
                "Syntax:\n" +
                        "\t-a  [file [encoding]] - append data\n" +
                        "\t-az [file [encoding]] - append compressed data\n" +
                        "\t-d                    - clear all data\n" +
                        "\t-dk  {f|v|d} key      - delete records by key\n" +
                        "\t-p                    - print data unsorted\n" +
                        "\t-ps  {f|v|d}          - print data sorted by firma/work/date\n" +
                        "\t-psr {f|v|d}          - print data reverse sorted by firma/work/date\n" +
                        "\t-f   {f|v|d} key      - find record by key\n" +
                        "\t-fr  {f|v|d} key      - find records > key\n" +
                        "\t-fl  {f|v|d} key      - find records < key\n" +
                        "\t-?, -h                - command line syntax\n" +
                        "   (*) if not specified, encoding for file is utf8\n"
        );
    }

    private static Repair readRepair(Scanner fin) throws IOException {
        return Repair.nextRead(fin, out) ? Repair.read(fin, out) : null;
    }

    private static void deleteBackup() {
        new File(filenameBak).delete();
        new File(idxnameBak).delete();
    }

    static void deleteFile() {
        deleteBackup();
        new File(filename).delete();
        new File(idxname).delete();
    }

    private static void backup() {
        deleteBackup();

        File f = new File(filename);
        if (f.exists()) {
            f.renameTo(new File(filenameBak));
        }

        File i = new File(idxname);
        if (i.exists()) {
            i.renameTo(new File(idxnameBak));
        }
    }

    static boolean deleteFile(String[] args)
            throws IOException, ClassNotFoundException {
        if (args.length != 3) {
            System.err.println("Invalid number of arguments");
            return false;
        }

        Long[] poss = null;

        try (Index idx = Index.load(idxname)) {
            IndexBase pidx = indexByArg(args[1], idx);
            if (pidx == null) {
                return false;
            }

            if (pidx.contains(args[2]) == false) {
                System.err.println("Key not found: " + args[2]);
                return false;
            }

            poss = pidx.get(args[2]);
        }

        backup();

        if (new File(filenameBak).exists() == false) {
            return true;
        }

        Arrays.sort(poss);

        try (Index idx = Index.load(idxname);
             RandomAccessFile fileBak = new RandomAccessFile(filenameBak, "r");
             RandomAccessFile file = new RandomAccessFile(filename, "rw")) {

            boolean[] wasZipped = new boolean[]{false};
            long pos;

            while ((pos = fileBak.getFilePointer()) < fileBak.length()) {
                Repair r = (Repair) Buffer.readObject(fileBak, pos, wasZipped);

                if (Arrays.binarySearch(poss, pos) < 0) {
                    long ptr = Buffer.writeObject(file, r, wasZipped[0]);
                    idx.put(r, ptr);
                }
            }
        }

        return true;
    }

    static void appendFile(String[] args, Boolean zipped)
            throws FileNotFoundException, IOException, ClassNotFoundException {
        if (args.length >= 2) {
            FileInputStream stdin = new FileInputStream(args[1]);
            System.setIn(stdin);

            if (args.length == 3) {
                encoding = args[2];
            }

            out = new PrintStream(new ByteArrayOutputStream());
        }

        appendFile(zipped);
    }

    static void appendFile(Boolean zipped)
            throws FileNotFoundException, IOException, ClassNotFoundException {
        Scanner fin = new Scanner(System.in, encoding);
        out.println("Enter repair bill data:");

        try (Index idx = Index.load(idxname);
             RandomAccessFile raf = new RandomAccessFile(filename, "rw")) {

            for (; ; ) {
                Repair r = readRepair(fin);
                if (r == null) {
                    break;
                }

                long pos = Buffer.writeObject(raf, r, zipped);
                idx.put(r, pos);
            }
        }
    }

    private static void printRecord(RandomAccessFile raf, long pos)
            throws ClassNotFoundException, IOException {
        boolean[] wasZipped = new boolean[]{false};
        Repair r = (Repair) Buffer.readObject(raf, pos, wasZipped);

        if (wasZipped[0] == true) {
            System.out.print(" compressed");
        }

        System.out.println(" record at position " + pos + ":\n" + r);
        System.out.println();
    }

    private static void printRecord(RandomAccessFile raf, String key, IndexBase pidx)
            throws ClassNotFoundException, IOException {
        Long[] poss = pidx.get(key);

        for (long pos : poss) {
            System.out.print("*** Key: " + key + " points to");
            printRecord(raf, pos);
        }
    }

    static void printFile()
            throws FileNotFoundException, IOException, ClassNotFoundException {
        long pos;
        int rec = 0;

        try (RandomAccessFile raf = new RandomAccessFile(filename, "rw")) {
            while ((pos = raf.getFilePointer()) < raf.length()) {
                System.out.print("#" + (++rec));
                printRecord(raf, pos);
            }

            System.out.flush();
        }
    }

    private static IndexBase indexByArg(String arg, Index idx) {
        IndexBase pidx = null;

        if (arg.equals("f")) {
            pidx = idx.firms;
        } else if (arg.equals("v")) {
            pidx = idx.works;
        } else if (arg.equals("d")) {
            pidx = idx.dates;
        } else {
            System.err.println("Invalid index specified: " + arg);
        }

        return pidx;
    }

    static boolean printFile(String[] args, boolean reverse)
            throws ClassNotFoundException, IOException {
        if (args.length != 2) {
            System.err.println("Invalid number of arguments");
            return false;
        }

        try (Index idx = Index.load(idxname);
             RandomAccessFile raf = new RandomAccessFile(filename, "rw")) {

            IndexBase pidx = indexByArg(args[1], idx);
            if (pidx == null) {
                return false;
            }

            String[] keys =
                    pidx.getKeys(reverse ? new KeyCompReverse() : new KeyComp());

            for (String key : keys) {
                printRecord(raf, key, pidx);
            }
        }

        return true;
    }

    static boolean findByKey(String[] args)
            throws ClassNotFoundException, IOException {
        if (args.length != 3) {
            System.err.println("Invalid number of arguments");
            return false;
        }

        try (Index idx = Index.load(idxname);
             RandomAccessFile raf = new RandomAccessFile(filename, "rw")) {

            IndexBase pidx = indexByArg(args[1], idx);
            if (pidx == null) {
                return false;
            }

            if (pidx.contains(args[2]) == false) {
                System.err.println("Key not found: " + args[2]);
                return false;
            }

            printRecord(raf, args[2], pidx);
        }

        return true;
    }

    static boolean findByKey(String[] args, boolean greater)
            throws ClassNotFoundException, IOException {
        if (args.length != 3) {
            System.err.println("Invalid number of arguments");
            return false;
        }

        try (Index idx = Index.load(idxname);
             RandomAccessFile raf = new RandomAccessFile(filename, "rw")) {

            IndexBase pidx = indexByArg(args[1], idx);
            if (pidx == null) {
                return false;
            }

            String[] keys = pidx.getKeys(new KeyComp());

            for (String key : keys) {
                int cmp = key.compareTo(args[2]);

                if (greater) {
                    if (cmp > 0) {
                        printRecord(raf, key, pidx);
                    }
                } else {
                    if (cmp < 0) {
                        printRecord(raf, key, pidx);
                    } else {
                        break;
                    }
                }
            }
        }

        return true;
    }
}