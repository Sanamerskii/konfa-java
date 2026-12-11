package config;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;

/** Вычисляет значения дерева разбора в порядке следования во входном тексте. */
final class Evaluator extends ConfigBaseVisitor<Object> {
    private static final int BINARY_RADIX = 2;
    private static final int BINARY_PREFIX_LENGTH = 2;
    private static final int SINGLE_VALUE = 1;
    private static final int EQUAL = 0;
    private static final BigInteger MIN_CODE_POINT = BigInteger.valueOf(Character.MIN_CODE_POINT);
    private static final BigInteger MAX_CODE_POINT = BigInteger.valueOf(Character.MAX_CODE_POINT);

    private final Map<String, Object> constants = new HashMap<>();

    @Override
    public Object visitProgram(ConfigParser.ProgramContext node) {
        List<Object> values = new ArrayList<>();
        for (var statement : node.statement()) {
            Object value = visit(statement.value());
            var identifier = statement.identifier();
            if (identifier == null) {
                values.add(value);
            } else {
                declare(identifier.getStart(), value);
            }
        }
        if (values.isEmpty()) {
            return null;
        }
        return values.size() == SINGLE_VALUE ? values.get(0) : values;
    }

    private void declare(Token name, Object value) {
        if (constants.putIfAbsent(name.getText(), value) != null) {
            throw new ConfigException(name, "повторное объявление константы " + name.getText());
        }
    }

    @Override
    public Object visitBinaryValue(ConfigParser.BinaryValueContext node) {
        return binary(node.BINARY().getText());
    }

    @Override
    public Object visitStringValue(ConfigParser.StringValueContext node) {
        String text = node.STRING().getText();
        return text.substring(1, text.length() - 1).translateEscapes();
    }

    @Override
    public Object visitArrayValue(ConfigParser.ArrayValueContext node) {
        return node.array().value().stream().map(this::visit).toList();
    }

    @Override
    public Object visitInterpolation(ConfigParser.InterpolationContext node) {
        return visit(node.expression());
    }

    @Override
    public Object visitBinaryOperand(ConfigParser.BinaryOperandContext node) {
        return binary(node.BINARY().getText());
    }

    @Override
    public Object visitDecimalOperand(ConfigParser.DecimalOperandContext node) {
        return new BigInteger(node.DECIMAL().getText());
    }

    @Override
    public Object visitConstantOperand(ConfigParser.ConstantOperandContext node) {
        String name = node.identifier().getText();
        Object value = constants.get(name);
        if (value == null) {
            throw new ConfigException(node.getStart(), "неизвестная константа " + name);
        }
        return value;
    }

    @Override
    public Object visitCharacterOperand(ConfigParser.CharacterOperandContext node) {
        Token function = node.getStart();
        BigInteger number = requireNumber(visit(node.expression()), function);
        if (number.compareTo(MIN_CODE_POINT) < EQUAL || number.compareTo(MAX_CODE_POINT) > EQUAL) {
            throw new ConfigException(function, "chr ожидает код символа Unicode");
        }
        int codePoint = number.intValueExact();
        if (codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE) {
            throw new ConfigException(function, "chr ожидает код символа Unicode");
        }
        return Character.toString(codePoint);
    }

    @Override
    public Object visitGroupedOperand(ConfigParser.GroupedOperandContext node) {
        return visit(node.expression());
    }

    @Override
    public Object visitExpression(ConfigParser.ExpressionContext node) {
        return evaluate(node.first, node.operators, node.rest);
    }

    @Override
    public Object visitProduct(ConfigParser.ProductContext node) {
        return evaluate(node.first, node.operators, node.rest);
    }

    private Object evaluate(ParseTree first, List<Token> operators, List<? extends ParseTree> rest) {
        Object value = visit(first);
        for (int index = 0; index < operators.size(); index++) {
            Token operator = operators.get(index);
            BigInteger left = requireNumber(value, operator);
            BigInteger right = requireNumber(visit(rest.get(index)), operator);
            value = apply(operator, left, right);
        }
        return value;
    }

    private static BigInteger binary(String text) {
        return new BigInteger(text.substring(BINARY_PREFIX_LENGTH), BINARY_RADIX);
    }

    private static BigInteger requireNumber(Object value, Token position) {
        if (value instanceof BigInteger number) {
            return number;
        }
        throw new ConfigException(position, "операция требует целого числа");
    }

    private static BigInteger apply(Token operator, BigInteger left, BigInteger right) {
        return switch (operator.getType()) {
            case ConfigParser.PLUS -> left.add(right);
            case ConfigParser.MINUS -> left.subtract(right);
            case ConfigParser.STAR -> left.multiply(right);
            case ConfigParser.SLASH -> divide(operator, left, right);
            default -> throw new IllegalStateException("Неизвестная операция " + operator.getText());
        };
    }

    private static BigInteger divide(Token operator, BigInteger left, BigInteger right) {
        if (right.equals(BigInteger.ZERO)) {
            throw new ConfigException(operator, "деление на ноль");
        }
        return left.divide(right);
    }
}
