package com.banglang.compiler.codegen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight optional Three-Address Code (TAC) interpreter for educational demonstration.
 */
public class TacInterpreter {

    private static final int MAX_STEPS = 10_000;

    public List<String> execute(List<String> instructions) {
        List<String> output = new ArrayList<>();
        Map<String, Object> env = new HashMap<>();
        Map<String, Integer> labels = new HashMap<>();

        for (int i = 0; i < instructions.size(); i++) {
            String line = instructions.get(i).trim();
            if (line.endsWith(":")) {
                labels.put(line.substring(0, line.length() - 1), i);
            }
        }

        int pc = 0;
        int steps = 0;
        while (pc < instructions.size() && steps < MAX_STEPS) {
            steps++;
            String line = instructions.get(pc).trim();

            if (line.isEmpty() || line.endsWith(":")) {
                pc++;
                continue;
            }

            if (line.startsWith("print ")) {
                String expr = line.substring(6).trim();
                Object val = resolveValue(expr, env);
                output.add(formatValue(val));
                pc++;
                continue;
            }

            if (line.startsWith("goto ")) {
                String label = line.substring(5).trim();
                pc = labels.getOrDefault(label, instructions.size());
                continue;
            }

            if (line.startsWith("ifFalse ")) {
                String[] parts = line.split("\\s+");
                Object condVal = resolveValue(parts[1], env);
                boolean truth = condVal instanceof Boolean b && b;
                if (!truth) {
                    pc = labels.getOrDefault(parts[3], instructions.size());
                } else {
                    pc++;
                }
                continue;
            }

            int eqIdx = line.indexOf('=');
            if (eqIdx > 0) {
                String target = line.substring(0, eqIdx).trim();
                String rhs = line.substring(eqIdx + 1).trim();
                env.put(target, evaluateRhs(rhs, env));
            }
            pc++;
        }

        if (steps >= MAX_STEPS) {
            output.add("[Execution halted: maximum step limit reached]");
        }
        return output;
    }

    private Object evaluateRhs(String rhs, Map<String, Object> env) {
        if (rhs.startsWith("!") && !rhs.contains(" ")) {
            Object v = resolveValue(rhs.substring(1), env);
            return !(v instanceof Boolean b && b);
        }
        if (rhs.startsWith("-") && !rhs.contains(" ")) {
            Object v = resolveValue(rhs.substring(1), env);
            if (v instanceof Integer i) return -i;
            if (v instanceof Double d) return -d;
        }

        String[] parts = splitOutsideQuotes(rhs);
        if (parts.length == 1) {
            return resolveValue(parts[0], env);
        }
        if (parts.length == 3) {
            Object left = resolveValue(parts[0], env);
            String op = parts[1];
            Object right = resolveValue(parts[2], env);
            return applyBinary(left, op, right);
        }
        return rhs;
    }

    private Object applyBinary(Object left, String op, Object right) {
        if ("==".equals(op)) {
            if (left instanceof Number l && right instanceof Number r) {
                return Double.compare(l.doubleValue(), r.doubleValue()) == 0;
            }
            return left != null && left.equals(right);
        }
        if ("!=".equals(op)) {
            if (left instanceof Number l && right instanceof Number r) {
                return Double.compare(l.doubleValue(), r.doubleValue()) != 0;
            }
            return left == null || !left.equals(right);
        }

        if ("+".equals(op) && left instanceof String ls && right instanceof String rs) {
            return ls + rs; // string concatenation
        }

        if (left instanceof Number l && right instanceof Number r) {
            boolean isFloat = (left instanceof Double) || (right instanceof Double);
            // Box explicitly: a bare `cond ? double : int` would promote the int branch to double.
            return switch (op) {
                case "+" -> isFloat ? (Object) (l.doubleValue() + r.doubleValue()) : (Object) (l.intValue() + r.intValue());
                case "-" -> isFloat ? (Object) (l.doubleValue() - r.doubleValue()) : (Object) (l.intValue() - r.intValue());
                case "*" -> isFloat ? (Object) (l.doubleValue() * r.doubleValue()) : (Object) (l.intValue() * r.intValue());
                case "/" -> {
                    if (r.doubleValue() == 0.0) throw new ArithmeticException("Division by zero");
                    yield isFloat ? (Object) (l.doubleValue() / r.doubleValue()) : (Object) (l.intValue() / r.intValue());
                }
                case "%" -> l.intValue() % r.intValue();
                case ">" -> l.doubleValue() > r.doubleValue();
                case "<" -> l.doubleValue() < r.doubleValue();
                case ">=" -> l.doubleValue() >= r.doubleValue();
                case "<=" -> l.doubleValue() <= r.doubleValue();
                default -> throw new IllegalArgumentException("Unknown operator: " + op);
            };
        }
        return 0;
    }

    private Object resolveValue(String token, Map<String, Object> env) {
        if ("true".equals(token)) return Boolean.TRUE;
        if ("false".equals(token)) return Boolean.FALSE;
        if (token.length() >= 2 && token.startsWith("\"") && token.endsWith("\"")) {
            return token.substring(1, token.length() - 1); // string literal
        }
        if (env.containsKey(token)) return env.get(token);
        try {
            if (token.contains(".")) {
                return Double.parseDouble(token);
            }
            return Integer.parseInt(token);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /** Splits on whitespace, but keeps double-quoted string literals (which may contain spaces) intact. */
    private String[] splitOutsideQuotes(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (char c : text.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
            } else if (Character.isWhitespace(c) && !inQuotes) {
                if (current.length() > 0) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            parts.add(current.toString());
        }
        return parts.toArray(new String[0]);
    }

    private String formatValue(Object val) {
        if (val == null) return "null";
        if (val instanceof Double d && d == Math.floor(d) && !Double.isInfinite(d)) {
            return String.valueOf(d);
        }
        return val.toString();
    }
}
