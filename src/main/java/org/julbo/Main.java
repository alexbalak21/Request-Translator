package org.julbo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Gestion des traductions Sage X3 (ALISTED / INTITLIG) ===");
        System.out.println("1 - Exporter vers CSV");
        System.out.println("2 - Importer depuis CSV vers la base (avec sauvegarde auto)");
        System.out.print("Votre choix : ");
        String choice = scanner.nextLine().trim();

        System.out.print("Saisir IDENT1 (ex: YRAL) : ");
        String ident1 = scanner.nextLine().trim().toUpperCase();
        Path csvPath = Path.of(ident1.toLowerCase() + "_translations.csv");

        if ("1".equals(choice)) {
            System.out.print("Saisir IDENT2 (facultatif, Entrée pour tout exporter) : ");
            String ident2 = scanner.nextLine().trim();
            ExportRequest.exportToCsv(ident1, ident2, csvPath);
        } else if ("2".equals(choice)) {
            if (!Files.exists(csvPath)) {
                System.err.println("Erreur : fichier introuvable -> " + csvPath.toAbsolutePath());
                return;
            }
            ImportRequest.importFromCsv(ident1, csvPath);
        } else {
            System.out.println("Choix invalide.");
        }
    }
}
