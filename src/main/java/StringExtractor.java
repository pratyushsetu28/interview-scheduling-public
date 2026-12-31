import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringExtractor {
    public static void main(String[] args) {
        String filename = "input.txt";
        InputStream inputStream = StringExtractor.class.getResourceAsStream("/" + filename);

        if (inputStream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                StringBuilder inputBuilder = new StringBuilder();

                while ((line = reader.readLine()) != null) {
                    inputBuilder.append(line);
                }

                String input = inputBuilder.toString();
                Pattern pattern = Pattern.compile("\\[([^\\]]+)]");
                Matcher matcher = pattern.matcher(input);

                while (matcher.find()) {
                    String extractedString = matcher.group(1);
                    System.out.println(extractedString);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            System.out.println("File not found: " + filename);
        }
    }
}
