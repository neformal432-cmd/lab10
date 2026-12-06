package lab8_8;

import java.io.*;
import java.time.*;
import java.util.*;

public class Repair implements Serializable {
    private static final long serialVersionUID = 1L;

    String firma;
    String vidRabot;
    String edIzm;
    double stoimostZaEdinitsu;
    String dataIspolneniya;
    int obem;

    public Repair() {
    }

    public Repair(String firma, String vidRabot, String edIzm,
                  double stoimostZaEdinitsu, String dataIspolneniya, int obem) {
        this.firma = firma;
        this.vidRabot = vidRabot;
        this.edIzm = edIzm;
        this.stoimostZaEdinitsu = stoimostZaEdinitsu;
        this.dataIspolneniya = dataIspolneniya;
        this.obem = obem;
    }

    static boolean nextRead(Scanner fin, PrintStream out) {
        return fin.hasNextLine();
    }

    static Repair read(Scanner fin, PrintStream out) throws IOException {
        String firma = readLine(fin, out, "Firma:");
        if (firma == null) {
            return null;
        }

        String vidRabot = readLine(fin, out, "Work type:");
        if (vidRabot == null) {
            return null;
        }

        String edIzm = readLine(fin, out, "Unit:");
        if (edIzm == null) {
            return null;
        }

        double cost = Double.NaN;
        while (Double.isNaN(cost)) {
            String line = readLine(fin, out, "Cost per unit:");
            if (line == null) {
                return null;
            }

            try {
                cost = Double.parseDouble(line);
                if (Double.isNaN(cost) || Double.isInfinite(cost)) {
                    out.println("Invalid number.");
                    cost = Double.NaN;
                } else if (cost < 0.0) {
                    out.println("Cost cannot be negative.");
                    cost = Double.NaN;
                }
            } catch (NumberFormatException e) {
                out.println("Invalid number.");
            }
        }

        String date = null;
        while (date == null) {
            String line = readLine(fin, out, "Date (yyyy-MM-dd):");
            if (line == null) {
                return null;
            }

            try {
                date = LocalDate.parse(line).toString();
            } catch (DateTimeException e) {
                out.println("Invalid date.");
            }
        }

        int volume = Integer.MIN_VALUE;
        while (volume == Integer.MIN_VALUE) {
            String line = readLine(fin, out, "Volume:");
            if (line == null) {
                return null;
            }

            try {
                volume = Integer.parseInt(line);
                if (volume < 0) {
                    out.println("Volume cannot be negative.");
                    volume = Integer.MIN_VALUE;
                }
            } catch (NumberFormatException e) {
                out.println("Invalid integer.");
            }
        }

        return new Repair(firma, vidRabot, edIzm, cost, date, volume);
    }

    private static String readLine(Scanner fin, PrintStream out, String prompt) throws IOException {
        while (true) {
            out.println(prompt);
            if (!fin.hasNextLine()) {
                return null;
            }

            String s = fin.nextLine().trim();
            if (!s.isEmpty()) {
                return s;
            }

            out.println("Field cannot be empty.");
        }
    }

    public String toString() {
        return "Firma: " + firma +
                "\nWork type: " + vidRabot +
                "\nUnit: " + edIzm +
                "\nCost per unit: " + stoimostZaEdinitsu +
                "\nDate: " + dataIspolneniya +
                "\nVolume: " + obem;
    }
}