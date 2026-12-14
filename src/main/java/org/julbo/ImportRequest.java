package org.julbo;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ImportRequest {
    private static final String CODFIC = "ALISTED";
    private static final String ZONE = "INTITLIG";
    private static final String DEFAULT_LANORI = "FRA";
    private static final int MAX_TEXTE_LENGTH = 80;

    public static void importFromCsv(String ident1, Path csvInputPath) {
        // 1. Création automatique d'une sauvegarde horodatée avant toute modification
        try {
            Path backupDir = Path.of("backups");
            Files.createDirectories(backupDir);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path backupPath = backupDir.resolve(ident1.toLowerCase() + "_backup_" + timestamp + ".csv");

            System.out.println("Création de la sauvegarde avant import...");
            ExportRequest.exportToCsv(ident1, null, backupPath);
        } catch (IOException e) {
            System.err.println("Échec de la création du dossier de sauvegarde. Import annulé par sécurité.");
            e.printStackTrace();
            return;
        }

        // 2. Exécution de l'import / mise à jour
        String mergeSql = """
            MERGE INTO EXPLOIT.ATEXTRA AS target
            USING (VALUES (?, ?, ?, ?, ?, ?, ?)) AS source (CODFIC_0, ZONE_0, LANGUE_0, LANORI_0, IDENT1_0, IDENT2_0, TEXTE_0)
            ON (target.CODFIC_0 = source.CODFIC_0
                AND target.ZONE_0 = source.ZONE_0
                AND target.LANGUE_0 = source.LANGUE_0
                AND target.IDENT1_0 = source.IDENT1_0
                AND target.IDENT2_0 = source.IDENT2_0)
            WHEN MATCHED AND target.TEXTE_0 <> source.TEXTE_0 THEN
                UPDATE SET
                    TEXTE_0 = source.TEXTE_0,
                    UPDDAT_0 = CAST(GETDATE() AS DATE),
                    UPDUSR_0 = 'ADMIN',
                    UPDDATTIM_0 = GETUTCDATE()
            WHEN NOT MATCHED THEN
                INSERT (CODFIC_0, ZONE_0, LANGUE_0, LANORI_0, IDENT1_0, IDENT2_0, TEXTE_0,
                        EXPNUM_0, CREDAT_0, UPDDAT_0, CREUSR_0, UPDUSR_0, AUUID_0, CREDATTIM_0, UPDDATTIM_0)
                VALUES (source.CODFIC_0, source.ZONE_0, source.LANGUE_0, source.LANORI_0, source.IDENT1_0, source.IDENT2_0, source.TEXTE_0,
                        0, CAST(GETDATE() AS DATE), CAST(GETDATE() AS DATE), 'ADMIN', 'ADMIN', NEWID(), GETUTCDATE(), GETUTCDATE());
            """;

        try (Connection conn = DatabaseConnect.getConnection();
             BufferedReader reader = Files.newBufferedReader(csvInputPath, StandardCharsets.UTF_8);
             PreparedStatement stmt = conn.prepareStatement(mergeSql)) {

            conn.setAutoCommit(false);

            String line;
            boolean isHeader = true;
            int batchCount = 0;

            while ((line = reader.readLine()) != null) {
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;

                List<String> cols = parseCsvLine(line);
                if (cols.size() < 7) continue;

                String langue = cols.get(2).trim().toUpperCase();
                String lanori = cols.get(3).trim().isEmpty() ? DEFAULT_LANORI : cols.get(3).trim().toUpperCase();
                String rowIdent1 = cols.get(4).trim().toUpperCase();
                String ident2 = cols.get(5).trim();
                String texte = cols.get(6).trim();

                if (ident2.isEmpty() || texte.isEmpty()) continue;

                if (texte.length() > MAX_TEXTE_LENGTH) {
                    texte = texte.substring(0, MAX_TEXTE_LENGTH);
                }

                stmt.setString(1, CODFIC);
                stmt.setString(2, ZONE);
                stmt.setString(3, langue);
                stmt.setString(4, lanori);
                stmt.setString(5, rowIdent1);
                stmt.setString(6, ident2);
                stmt.setString(7, texte);
                stmt.addBatch();
                batchCount++;
            }

            stmt.executeBatch();
            conn.commit();
            System.out.println("Import terminé : " + batchCount + " lignes traitées dans EXPLOIT.ATEXTRA.");

        } catch (SQLException | IOException e) {
            e.printStackTrace();
        }
    }

    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }
}
