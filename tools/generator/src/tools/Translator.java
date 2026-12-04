package tools;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * Translates a problem description (the Markdown body of README.md) to Ukrainian with Claude.
 * Credentials: {@code ant auth login}, or ANTHROPIC_API_KEY.
 */
final class Translator {

    private static final String MODEL = "claude-opus-5-5";

    private static final String SYSTEM = """
            You translate LeetCode problem descriptions from English to Ukrainian for a Ukrainian \
            programmer. The input is Markdown: a title line, then the description.

            Reply with the translation only, in the same Markdown layout:
            - First line: "# " and the translated problem title.
            - Translate prose into natural, precise Ukrainian, using the usual Ukrainian terms for \
            algorithms and data structures (масив, зв'язний список, бінарне дерево, підрядок, ...).
            - Headings: "### Example N:" becomes "### Приклад N:", "### Constraints:" becomes \
            "### Обмеження:", "Follow-up" becomes "Додатково", "Note" becomes "Примітка".
            - Keep unchanged: inline code in backticks, formulas, numbers, variable and function \
            names, class and method names, image links, and the Markdown structure (lists, tables, \
            blockquotes, line breaks).
            - In ```text code blocks keep every line exactly as it is (data, Input/Output labels), \
            except the prose after "Explanation:", which you translate.
            - Add nothing: no notes, no comments, no explanation of the solution.""";

    private Translator() {
    }

    /** Ukrainian Markdown: "# <title>" on the first line, then the translated description. */
    static String toUkrainian(String title, String descriptionMarkdown) throws IOException {
        AnthropicClient client = AnthropicOkHttpClient.fromEnv();
        MessageCreateParams params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(16000L)
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .fallbacksDefault()
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .system(SYSTEM)
                .addUserMessage("# " + title + "\n\n" + descriptionMarkdown)
                .build();
        BetaMessage response = client.beta().messages().create(params);
        if (response.stopReason().filter(BetaStopReason.REFUSAL::equals).isPresent()) {
            throw new IOException("Claude declined to translate this problem.");
        }
        if (response.stopReason().filter(BetaStopReason.MAX_TOKENS::equals).isPresent()) {
            throw new IOException("The translation was cut off (max_tokens).");
        }
        String text = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(t -> t.text())
                .collect(Collectors.joining())
                .strip();
        if (!text.startsWith("# ")) {
            throw new IOException("Unexpected translation format: " + text.lines().findFirst().orElse(""));
        }
        return text + "\n";
    }
}
