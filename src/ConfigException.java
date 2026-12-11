package config;

import org.antlr.v4.runtime.Token;

/** Ошибка конфигурации с координатами во входном тексте. */
final class ConfigException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    ConfigException(int line, int column, String message) {
        super("Строка " + line + ", столбец " + (column + 1) + ": " + message);
    }

    ConfigException(Token token, String message) {
        this(token.getLine(), token.getCharPositionInLine(), message);
    }
}
