package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;

public final class Molang {
    public static final int PARTICLE_AGE = 0;
    public static final int PARTICLE_LIFETIME = 1;
    public static final int PARTICLE_RANDOM_1 = 2;
    public static final int EMITTER_AGE = 6;
    public static final int EMITTER_LIFETIME = 7;
    public static final int EMITTER_RANDOM_1 = 8;
    public static final int EMITTER_REACH = 12;
    public static final int SLOTS = 13;
    private static final double ENTITY_SIZE = 2.0D;
    private static final double DEGREES = Math.PI / 180.0D;
    private static final Expr ZERO = scope -> 0.0D;
    private static final Map<String, Expr> CACHE = new ConcurrentHashMap<>();

    private Molang() {
    }

    @FunctionalInterface
    public interface Expr {
        double eval(double[] scope);
    }

    public static Expr of(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return ZERO;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            double value = element.getAsDouble();
            return scope -> value;
        }
        return of(element.getAsString());
    }

    public static Expr of(String source) {
        if (source == null || source.isBlank()) {
            return ZERO;
        }
        return CACHE.computeIfAbsent(source, Molang::compile);
    }

    public static double eval(Expr expr, double[] scope) {
        double value = expr.eval(scope);
        return Double.isFinite(value) ? value : 0.0D;
    }

    private static Expr compile(String source) {
        String text = source.toLowerCase(Locale.ROOT).trim();
        if (text.contains(";")) {
            int at = text.indexOf("return ");
            text = at >= 0 ? text.substring(at + "return ".length()) : text;
            int end = text.indexOf(';');
            text = end >= 0 ? text.substring(0, end) : text;
        }
        try {
            Parser parser = new Parser(tokens(text));
            Expr expr = parser.ternary();
            if (parser.done()) {
                return expr;
            }
        } catch (RuntimeException ignored) {
        }
        Antarchy.LOGGER.warn("Molang not understood, using 0: {}", source);
        return ZERO;
    }

    private static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (Character.isDigit(c) || c == '.' && i + 1 < text.length() && Character.isDigit(text.charAt(i + 1))) {
                int start = i;
                while (i < text.length() && (Character.isDigit(text.charAt(i)) || text.charAt(i) == '.')) {
                    i++;
                }
                out.add(text.substring(start, i));
            } else if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < text.length() && (Character.isLetterOrDigit(text.charAt(i)) || text.charAt(i) == '_' || text.charAt(i) == '.')) {
                    i++;
                }
                out.add(text.substring(start, i));
            } else if (i + 1 < text.length() && text.substring(i, i + 2).matches("<=|>=|==|!=|&&|\\|\\|")) {
                out.add(text.substring(i, i + 2));
                i += 2;
            } else {
                out.add(String.valueOf(c));
                i++;
            }
        }
        return out;
    }

    private static final class Parser {
        private final List<String> tokens;
        private int at;

        private Parser(List<String> tokens) {
            this.tokens = tokens;
        }

        private boolean done() {
            return this.at >= this.tokens.size();
        }

        private String peek() {
            return this.done() ? "" : this.tokens.get(this.at);
        }

        private boolean take(String token) {
            if (this.peek().equals(token)) {
                this.at++;
                return true;
            }
            return false;
        }

        private void expect(String token) {
            if (!this.take(token)) {
                throw new IllegalStateException("expected " + token);
            }
        }

        private Expr ternary() {
            Expr test = this.or();
            if (this.take("?")) {
                Expr yes = this.ternary();
                this.expect(":");
                Expr no = this.ternary();
                return scope -> test.eval(scope) != 0.0D ? yes.eval(scope) : no.eval(scope);
            }
            return test;
        }

        private Expr or() {
            Expr left = this.and();
            while (this.take("||")) {
                Expr a = left;
                Expr b = this.and();
                left = scope -> a.eval(scope) != 0.0D || b.eval(scope) != 0.0D ? 1.0D : 0.0D;
            }
            return left;
        }

        private Expr and() {
            Expr left = this.compare();
            while (this.take("&&")) {
                Expr a = left;
                Expr b = this.compare();
                left = scope -> a.eval(scope) != 0.0D && b.eval(scope) != 0.0D ? 1.0D : 0.0D;
            }
            return left;
        }

        private Expr compare() {
            Expr a = this.sum();
            String op = this.peek();
            if (op.equals("<") || op.equals(">") || op.equals("<=") || op.equals(">=") || op.equals("==") || op.equals("!=")) {
                this.at++;
                Expr b = this.sum();
                return switch (op) {
                    case "<" -> scope -> a.eval(scope) < b.eval(scope) ? 1.0D : 0.0D;
                    case ">" -> scope -> a.eval(scope) > b.eval(scope) ? 1.0D : 0.0D;
                    case "<=" -> scope -> a.eval(scope) <= b.eval(scope) ? 1.0D : 0.0D;
                    case ">=" -> scope -> a.eval(scope) >= b.eval(scope) ? 1.0D : 0.0D;
                    case "==" -> scope -> a.eval(scope) == b.eval(scope) ? 1.0D : 0.0D;
                    default -> scope -> a.eval(scope) != b.eval(scope) ? 1.0D : 0.0D;
                };
            }
            return a;
        }

        private Expr sum() {
            Expr left = this.product();
            while (true) {
                Expr a = left;
                if (this.take("+")) {
                    Expr b = this.product();
                    left = scope -> a.eval(scope) + b.eval(scope);
                } else if (this.take("-")) {
                    Expr b = this.product();
                    left = scope -> a.eval(scope) - b.eval(scope);
                } else {
                    return left;
                }
            }
        }

        private Expr product() {
            Expr left = this.unary();
            while (true) {
                Expr a = left;
                if (this.take("*")) {
                    Expr b = this.unary();
                    left = scope -> a.eval(scope) * b.eval(scope);
                } else if (this.take("/")) {
                    Expr b = this.unary();
                    left = scope -> a.eval(scope) / b.eval(scope);
                } else {
                    return left;
                }
            }
        }

        private Expr unary() {
            if (this.take("-")) {
                Expr a = this.unary();
                return scope -> -a.eval(scope);
            }
            if (this.take("+")) {
                return this.unary();
            }
            if (this.take("!")) {
                Expr a = this.unary();
                return scope -> a.eval(scope) == 0.0D ? 1.0D : 0.0D;
            }
            return this.primary();
        }

        private Expr primary() {
            String token = this.peek();
            this.at++;
            if (token.equals("(")) {
                Expr inner = this.ternary();
                this.expect(")");
                return inner;
            }
            if (!token.isEmpty() && (Character.isDigit(token.charAt(0)) || token.charAt(0) == '.')) {
                double value = Double.parseDouble(token);
                return scope -> value;
            }
            if (this.take("(")) {
                List<Expr> args = new ArrayList<>();
                if (!this.take(")")) {
                    do {
                        args.add(this.ternary());
                    } while (this.take(","));
                    this.expect(")");
                }
                return function(token, args);
            }
            return name(token);
        }
    }

    private static Expr name(String token) {
        if (token.equals("math.pi")) {
            return scope -> Math.PI;
        }
        int dot = token.indexOf('.');
        String space = dot < 0 ? "" : token.substring(0, dot);
        String name = dot < 0 ? token : token.substring(dot + 1);
        if (space.equals("query") || space.equals("q")) {
            return name.equals("entity_size") ? scope -> ENTITY_SIZE : ZERO;
        }
        int slot = switch (name) {
            case "particle_age" -> PARTICLE_AGE;
            case "particle_lifetime" -> PARTICLE_LIFETIME;
            case "particle_random_1" -> PARTICLE_RANDOM_1;
            case "particle_random_2" -> PARTICLE_RANDOM_1 + 1;
            case "particle_random_3" -> PARTICLE_RANDOM_1 + 2;
            case "particle_random_4" -> PARTICLE_RANDOM_1 + 3;
            case "emitter_age" -> EMITTER_AGE;
            case "emitter_lifetime" -> EMITTER_LIFETIME;
            case "emitter_random_1" -> EMITTER_RANDOM_1;
            case "emitter_random_2" -> EMITTER_RANDOM_1 + 1;
            case "emitter_random_3" -> EMITTER_RANDOM_1 + 2;
            case "emitter_random_4" -> EMITTER_RANDOM_1 + 3;
            case "emitter_reach" -> EMITTER_REACH;
            default -> -1;
        };
        return slot < 0 ? ZERO : scope -> scope[slot];
    }

    private static Expr function(String token, List<Expr> args) {
        String name = token.startsWith("math.") ? token.substring("math.".length()) : token;
        Expr a = args.isEmpty() ? ZERO : args.get(0);
        Expr b = args.size() < 2 ? ZERO : args.get(1);
        Expr c = args.size() < 3 ? ZERO : args.get(2);
        return switch (name) {
            case "cos" -> scope -> Math.cos(a.eval(scope) * DEGREES);
            case "sin" -> scope -> Math.sin(a.eval(scope) * DEGREES);
            case "clamp" -> scope -> {
                double v = a.eval(scope);
                double lo = b.eval(scope);
                double hi = c.eval(scope);
                return Math.min(Math.max(v, Math.min(lo, hi)), Math.max(lo, hi));
            };
            case "abs" -> scope -> Math.abs(a.eval(scope));
            case "sqrt" -> scope -> Math.sqrt(a.eval(scope));
            case "max" -> scope -> Math.max(a.eval(scope), b.eval(scope));
            case "min" -> scope -> Math.min(a.eval(scope), b.eval(scope));
            case "pow" -> scope -> Math.pow(a.eval(scope), b.eval(scope));
            case "floor" -> scope -> Math.floor(a.eval(scope));
            case "ceil" -> scope -> Math.ceil(a.eval(scope));
            case "round" -> scope -> Math.round(a.eval(scope));
            case "trunc" -> scope -> (double) (long) a.eval(scope);
            case "exp" -> scope -> Math.exp(a.eval(scope));
            case "ln" -> scope -> Math.log(a.eval(scope));
            case "mod" -> scope -> a.eval(scope) % b.eval(scope);
            case "lerp" -> scope -> Mth.lerp(c.eval(scope), a.eval(scope), b.eval(scope));
            case "random" -> scope -> {
                double lo = a.eval(scope);
                return lo + ThreadLocalRandom.current().nextDouble() * (b.eval(scope) - lo);
            };
            case "random_integer" -> scope -> {
                double lo = a.eval(scope);
                return Math.round(lo + ThreadLocalRandom.current().nextDouble() * (b.eval(scope) - lo));
            };
            case "die_roll" -> scope -> {
                int n = (int) a.eval(scope);
                double lo = b.eval(scope);
                double hi = c.eval(scope);
                double sum = 0.0D;
                for (int i = 0; i < n; i++) {
                    sum += lo + ThreadLocalRandom.current().nextDouble() * (hi - lo);
                }
                return sum;
            };
            case "atan" -> scope -> Math.atan(a.eval(scope)) / DEGREES;
            case "atan2" -> scope -> Math.atan2(a.eval(scope), b.eval(scope)) / DEGREES;
            case "asin" -> scope -> Math.asin(a.eval(scope)) / DEGREES;
            case "acos" -> scope -> Math.acos(a.eval(scope)) / DEGREES;
            case "hermite_blend" -> scope -> {
                double t = a.eval(scope);
                return 3.0D * t * t - 2.0D * t * t * t;
            };
            case "ease_in_out_sine" -> scope -> {
                double from = a.eval(scope);
                return from + (b.eval(scope) - from) * (1.0D - Math.cos(Math.PI * c.eval(scope))) / 2.0D;
            };
            default -> ZERO;
        };
    }
}
