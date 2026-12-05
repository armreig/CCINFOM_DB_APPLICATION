package util;

import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import javax.swing.*;
import javax.swing.table.TableModel;

public class CsvExportUtil {

    public static void exportTableToCsv(Component parent, JTable table, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Table to CSV");
        chooser.setSelectedFile(new File(defaultFileName + ".csv"));

        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }

            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                TableModel model = table.getModel();

                // Write column headers
                for (int c = 0; c < model.getColumnCount(); c++) {
                    pw.print(escapeCsv(model.getColumnName(c)));
                    if (c < model.getColumnCount() - 1) pw.print(",");
                }
                pw.println();

                // Write rows
                for (int r = 0; r < model.getRowCount(); r++) {
                    for (int c = 0; c < model.getColumnCount(); c++) {
                        Object val = model.getValueAt(r, c);
                        pw.print(escapeCsv(val == null ? "" : val.toString()));
                        if (c < model.getColumnCount() - 1) pw.print(",");
                    }
                    pw.println();
                }

                JOptionPane.showMessageDialog(parent,
                    "Exported " + model.getRowCount() + " rows to:\n" + file.getAbsolutePath(),
                    "CSV Export Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(parent,
                    "Failed to export CSV: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}