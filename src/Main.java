package config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

/** Читает конфигурацию из стандартного ввода и выводит YAML. */
public final class Main {
    private static final int ERROR_STATUS = 1;

    private Main() {
    }

    /** Запускает трансляцию одного документа в кодировке UTF-8. */
    public static void main(String[] args) {
        try {
            String yaml = Yaml.render(new Evaluator().visit(parse()));
            System.out.writeBytes((yaml + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (ConfigException error) {
            fail(error.getMessage());
        } catch (IOException error) {
            fail("Не удалось прочитать входные данные: " + error.getMessage());
        } catch (StackOverflowError error) {
            fail("Превышена допустимая глубина вложенности.");
        }
    }

    private static ConfigParser.ProgramContext parse() throws IOException {
        var errors = new SyntaxErrors();
        var lexer = new ConfigLexer(CharStreams.fromStream(System.in, StandardCharsets.UTF_8));
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        var parser = new ConfigParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errors);
        return parser.program();
    }

    private static void fail(String message) {
        System.err.println(message);
        System.exit(ERROR_STATUS);
    }

    private static final class SyntaxErrors extends BaseErrorListener {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object symbol, int line, int column,
                                String message, RecognitionException error) {
            throw new ConfigException(line, column, "синтаксическая ошибка: " + message);
        }
    }
}
