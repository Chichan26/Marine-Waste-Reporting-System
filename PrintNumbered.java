import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

// Standalone CLI utility that prints a file with line numbers
public final class PrintNumbered {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java PrintNumbered.java <source-file>");
            System.exit(1);
        }
        try {
            print(Path.of(args[0]));
        } catch (IOException e) {
            System.err.println("Could not read source: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void print(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            int number = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.printf("%4d | %s%n", number++, line);
            }
        }
    }
}
