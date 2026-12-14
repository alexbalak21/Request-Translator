package org.julbo;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ExportRequest {
    private static final String CODFIC = "ALISTED";
    private static final String ZONE = "INTITLIG";

    public static void exportToCsv(String ident1, String ident2, Path csvOutputPath) {
        boolean hasIdent2 = ident2 != null && !ident2.trim().isEmpty();

        String query = "SELECT CODFIC_0, ZONE_0, LANGUE_0, LANORI_0, IDENT1_0, IDENT2_0, TEXTE_0 " +
                "FROM EXPLOIT.ATEXTRA " +
                "WHERE CODFIC_0 = ? AND ZONE_0 = ? AND IDENT1_0 = ? " +
                (hasIdent2 ? "AND IDENT2_0 = ? " : "") +
                "ORDER BY CAST(IDENT2_0 AS INT), LANGUE_0";

        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, CODFIC);
            stmt.setString(2, ZONE);
            stmt.setString(3, ident1.trim().toUpperCase());
            if (hasIdent2) {
                stmt.setString(4, ident2.trim());
            }

            try (ResultSet rs = stmt.executeQuery();
                 BufferedWriter writer = Files.newBufferedWriter(csvOutputPath, StandardCharsets.UTF_8)) {

                writer.write('\ufeff'); // BOM UTF-8 pour Excel
                writer.write("\"CODFIC_0\",\"ZONE_0\",\"LANGUE_0\",\"LANORI_0\",\"IDENT1_0\",\"IDENT2_0\",\"TEXTE_0\"");
                writer.newLine();

                int count = 0;
                while (rs.next()) {
                    String row = String.join(",",
                            escapeCsv(rs.getString("CODFIC_0")),
                            escapeCsv(rs.getString("ZONE_0")),
                            escapeCsv(rs.getString("LANGUE_0")),
                            escapeCsv(rs.getString("LANORI_0")),
                            escapeCsv(rs.getString("IDENT1_0")),
                            "\"" + rs.getString("IDENT2_0").trim() + "\"",
                            escapeCsv(rs.getString("TEXTE_0"))
                    );
                    writer.write(row);
                    writer.newLine();
                    count++;
                }
                System.out.println("Export terminé : " + count + " lignes enregistrées dans " + csvOutputPath.toAbsolutePath());
            }
        } catch (SQLException | IOException e) {
            e.printStackTrace();
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        String trimmed = value.trim();
        if (trimmed.contains(",") || trimmed.contains("\"") || trimmed.contains("\n")) {
            return "\"" + trimmed.replace("\"", "\"\"") + "\"";
        }
        return trimmed;
    }
}
