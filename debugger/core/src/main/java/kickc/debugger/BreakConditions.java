package kickc.debugger;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Immutable rules. A monitor belongs to one run and retains change history across pauses. */
public record BreakConditions(List<String> expressions) {
   public BreakConditions {
      expressions = List.copyOf(expressions);
      for(String expression : expressions) new Parser(expression, null).parse();
   }

   @FunctionalInterface
   public interface Monitor {
      /** Sample before each instruction, including the first one. */
      String check(DebugState state);
   }

   public Monitor monitor(Variables symbols) {
      if(expressions.isEmpty()) return state -> null;
      Rule[] rules = expressions.stream().map(text -> new Parser(text, symbols).parse()).toArray(Rule[]::new);
      return new Monitor() {
         final boolean[] active = new boolean[rules.length];

         @Override public String check(DebugState state) {
            String reason = null;
            // Keep every rule's history current, even if an earlier rule already matched.
            for(int i = 0; i < rules.length; i++) {
               Match match = rules[i].test(state);
               if(reason == null && (match == Match.EVENT || match == Match.TRUE && !active[i]))
                  reason = "Break condition — " + expressions.get(i);
               active[i] = match != Match.FALSE;
            }
            return reason;
         }
      };
   }

   /** A watch's value without its current storage location. null while it is out of scope. */
   public static String value(Variables variables, String expression, DebugState state) {
      try {
         Variables.Reading reading = variables.watch(expression.strip()).read(state);
         return reading == null ? null : reading.display(state);
      } catch(IllegalArgumentException ex) {
         return null;
      }
   }

   // State predicates stop on the rising edge. Events can fire on consecutive instructions.
   private enum Match {
      FALSE, TRUE, EVENT;

      Match and(Match other) {
         return this == FALSE || other == FALSE ? FALSE : or(other);
      }

      Match or(Match other) {
         return this == EVENT || other == EVENT ? EVENT : this == TRUE || other == TRUE ? TRUE : FALSE;
      }
   }

   @FunctionalInterface
   private interface Rule {
      Match test(DebugState state);
   }

   /** Resume polls the same instruction again. A new call must advance the machine clock first. */
   private static Rule call(int entry) {
      return new Rule() {
         long last = -1;

         @Override public Match test(DebugState state) {
            if(state.pc() != entry || state.cycles() == last) return Match.FALSE;
            last = state.cycles();
            return Match.EVENT;
         }
      };
   }

   private static Variables.Reading sample(Variables.Watch watch, DebugState state) {
      try {
         return watch.read(state);
      } catch(IllegalArgumentException ex) {
         // A pointer can temporarily point outside the range needed by the selected index.
         return null;
      }
   }

   private static Rule changed(Variables.Watch watch) {
      return new Rule() {
         boolean initialized;
         long previous;
         String previousText;

         @Override public Match test(DebugState state) {
            var reading = sample(watch, state);
            if(reading == null) return Match.FALSE;
            boolean different;
            if(reading.numeric()) {
               long current = reading.number();
               different = initialized && (previousText != null || current != previous);
               previousText = null;
               previous = current;
            } else {
               String current = reading.display(state);
               different = initialized && !current.equals(previousText);
               previousText = current;
            }
            initialized = true;
            return different ? Match.EVENT : Match.FALSE;
         }
      };
   }

   private static Rule comparison(Variables.Watch watch, String operator, long constant) {
      return state -> {
         var reading = sample(watch, state);
         if(reading == null || !reading.numeric()) return Match.FALSE;
         long n = reading.number();
         boolean ok = switch(operator) {
            case "==" -> n == constant;
            case "!=" -> n != constant;
            case "<" -> n < constant;
            case "<=" -> n <= constant;
            case ">" -> n > constant;
            case ">=" -> n >= constant;
            default -> throw new IllegalStateException(operator);
         };
         return ok ? Match.TRUE : Match.FALSE;
      };
   }

   /** Compile the small condition language without evaluating general C or Java expressions. */
   private static final class Parser {
      private static final Pattern NAME = Pattern.compile("[a-zA-Z_][\\w.]*");
      private static final String INTEGER = "(?:\\$|0[xX])[a-fA-F0-9]+|[0-9]+";
      private static final Pattern WATCH = Pattern.compile("(?:%[a-zA-Z]+[0-9]*|" + NAME + "|" + INTEGER + ")(?:\\s*\\[\\s*\\d+\\s*])?");
      private static final Pattern NUMBER = Pattern.compile("[+-]?(?:" + INTEGER + ")");
      private static final Pattern OP = Pattern.compile("==|!=|<=|>=|<|>");
      private static final Pattern FUNCTION = Pattern.compile("(?i)(call|changed)\\s*\\(");
      private static final Pattern AND = Pattern.compile("&&|(?i:and)\\b");
      private static final Pattern OR = Pattern.compile("\\|\\||(?i:or)\\b");
      private static final Pattern OPEN = Pattern.compile("\\(");
      private static final Pattern CLOSE = Pattern.compile("\\)");
      private static final Rule UNUSED = state -> Match.FALSE;

      private final String text;
      private final Variables symbols;
      private int pos;

      Parser(String text, Variables symbols) {
         this.text = text;
         this.symbols = symbols;
      }

      Rule parse() {
         if(text.length() > 512) throw error("Condition too long");
         Rule rule = or();
         if(pos != text.length()) throw error("Expected && or ||");
         return rule;
      }

      private Rule or() {
         Rule result = and();
         while(take(OR) != null) {
            Rule left = result;
            Rule right = and();
            // Always sample both sides, even if the left side alone determines the result.
            result = s -> left.test(s).or(right.test(s));
         }
         return result;
      }

      private Rule and() {
         Rule result = term();
         while(take(AND) != null) {
            Rule left = result;
            Rule right = term();
            result = s -> left.test(s).and(right.test(s));
         }
         return result;
      }

      private Rule term() {
         if(take(OPEN) != null) {
            Rule group = or();
            require(CLOSE, "')'");
            return group;
         }
         String function = take(FUNCTION);
         if(function != null) {
            boolean call = function.regionMatches(true, 0, "call", 0, 4);
            String name = require(call ? NAME : WATCH, call ? "procedure name" : "watch");
            require(CLOSE, "')'");
            if(symbols == null) return UNUSED;
            if(!call) return changed(watch(name));
            int entry = symbols.symbol(name);
            if(entry < 0) throw error("Unknown procedure " + name);
            // Stop at the first instruction, only once per call, including BASIC SYS entry.
            return call(entry);
         }
         String name = require(WATCH, "watch, call(name) or changed(name)");
         String op = require(OP, "comparison operator");
         String literal = require(NUMBER, "decimal or hexadecimal integer");
         long value;
         try {
            value = literal.matches("[+-]?[0-9]+") ? Long.parseLong(literal) : Long.decode(literal.replace('$', '#'));
         } catch(NumberFormatException ex) {
            throw error("Invalid number " + literal);
         }
         if(symbols == null) return UNUSED;
         Variables.Watch watch = watch(name);
         if(!watch.numeric) throw error("Select a numeric element of " + name);
         return comparison(watch, op, value);
      }

      private Variables.Watch watch(String name) {
         try {
            return symbols.watch(name);
         } catch(IllegalArgumentException ex) {
            throw error(ex.getMessage() + " “" + name + "”");
         }
      }

      private String require(Pattern pattern, String description) {
         String token = take(pattern);
         if(token == null) throw error("Expected " + description);
         return token;
      }

      private String take(Pattern pattern) {
         while(pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
         Matcher match = pattern.matcher(text).region(pos, text.length());
         if(!match.lookingAt()) return null;
         pos = match.end();
         return match.group();
      }

      private IllegalArgumentException error(String description) {
         return new IllegalArgumentException(description + " at column " + (pos + 1) + " in “" + text + "”");
      }
   }
}
