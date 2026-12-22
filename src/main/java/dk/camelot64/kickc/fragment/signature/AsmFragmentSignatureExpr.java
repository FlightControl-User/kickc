package dk.camelot64.kickc.fragment.signature;

import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeStruct;
import dk.camelot64.kickc.model.values.ConstantInteger;

/**
 * An expression that is a part of an ASM fragment signature.
 */
public interface AsmFragmentSignatureExpr {

    /**
     * Get the signature expression name. Eg. <code>pbum2_derefidx_vbuyy</code>
     * Signature names are usable as file names.
     *
     * @return The signature name
     */
    String getName();

    /** Accept a visitor. */
    <T> T accept(Visitor<T> visitor);

    /**
     * Recursively peel any {@link Par} wrapper(s) from an expression, returning the innermost
     * non-Par node. Returns {@code expr} unchanged when it is not a {@link Par}.
     *
     * <p>This helper is the standard way for {@code instanceof}-based consumers of the signature
     * AST to remain transparent to explicit parenthesisation. Visitor-based consumers that
     * extend {@link BaseVisitor} get the same transparent unwrap for free via
     * {@link BaseVisitor#visitPar(Par)}.
     */
    static AsmFragmentSignatureExpr unwrapPar(AsmFragmentSignatureExpr expr) {
        while (expr instanceof Par par) {
            expr = par.getInner();
        }
        return expr;
    }

    /** Visitor for all expression node shapes. */
    interface Visitor<T> {
        T visitBinary(Binary expr);

        T visitDerefIdx(DerefIdx expr);

        T visitDerefSimple(DerefSimple expr);

        T visitMakelong4(Makelong4 expr);

        T visitMemcpy(Memcpy expr);

        T visitMemset(Memset expr);

        T visitNumber(Number expr);

        T visitPar(Par expr);

        T visitStackIdx(StackIdx expr);

        T visitStackPull(StackPull expr);

        T visitStackPullPadding(StackPullPadding expr);

        T visitStackPush(StackPush expr);

        T visitStackPushPadding(StackPushPadding expr);

        T visitUnary(Unary expr);

        T visitVariable(Variable expr);
    }

    /** Default visitor implementation returning defaultVisit() for every node. */
    abstract class BaseVisitor<T> implements Visitor<T> {
        protected T defaultVisit(AsmFragmentSignatureExpr expr) {
            return null;
        }

        @Override
        public T visitBinary(Binary expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitDerefIdx(DerefIdx expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitDerefSimple(DerefSimple expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitMakelong4(Makelong4 expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitMemcpy(Memcpy expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitMemset(Memset expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitNumber(Number expr) {
            return defaultVisit(expr);
        }

        /**
         * Default behaviour for {@link Par} nodes: transparently delegate to the inner expression.
         *
         * <p>Visitor-based consumers thus see the same node they would have seen if the source
         * had been written without parentheses. Consumers that want to act on explicit
         * parenthesisation (e.g. to dispatch a sub-fragment A* solve) must override this method.
         */
        @Override
        public T visitPar(Par expr) {
            return expr.getInner().accept(this);
        }

        @Override
        public T visitStackIdx(StackIdx expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitStackPull(StackPull expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitStackPullPadding(StackPullPadding expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitStackPush(StackPush expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitStackPushPadding(StackPushPadding expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitUnary(Unary expr) {
            return defaultVisit(expr);
        }

        @Override
        public T visitVariable(Variable expr) {
            return defaultVisit(expr);
        }
    }

    /**
     * A binary expression that is part of an ASM fragment signature.
     */
    class Binary implements AsmFragmentSignatureExpr {

        private final OperatorBinary operator;
        private final AsmFragmentSignatureExpr left;
        private final AsmFragmentSignatureExpr right;

        public Binary(OperatorBinary operator, AsmFragmentSignatureExpr left, AsmFragmentSignatureExpr right) {
            this.operator = operator;
            this.left = left;
            this.right = right;
        }

        public OperatorBinary getOperator() {
            return operator;
        }

        public AsmFragmentSignatureExpr getLeft() {
            return left;
        }

        public AsmFragmentSignatureExpr getRight() {
            return right;
        }

        @Override
        public String getName() {
            return left.getName() + operator.getAsmOperator() + right.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitBinary(this);
        }
    }

    /**
     * A indexed pointer dereference <code>pointer[index]</code> expression that is part of an ASM fragment signature.
     */
    class DerefIdx implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr pointer;
        private final AsmFragmentSignatureExpr index;

        public DerefIdx(AsmFragmentSignatureExpr pointer, AsmFragmentSignatureExpr index) {
            this.pointer = pointer;
            this.index = index;
        }

        public AsmFragmentSignatureExpr getPointer() {
            return pointer;
        }

        public AsmFragmentSignatureExpr getIndex() {
            return index;
        }

        @Override
        public String getName() {
            // Render via the unwrapped child so that an explicit Par wrapper does not produce
            // double parentheses (the auto-paren logic below already adds them when needed).
            final AsmFragmentSignatureExpr ptr = unwrapPar(pointer);
            final AsmFragmentSignatureExpr idx = unwrapPar(index);
            final boolean pointerHasDeref = hasDeref(ptr);
            final boolean indexHasDeref = hasDeref(idx);

            return (pointerHasDeref ? "(" : "") + ptr.getName() + (pointerHasDeref ? ")" : "")
                    + "_derefidx_"
                    + (indexHasDeref ? "(" : "") + idx.getName() + (indexHasDeref ? ")" : "");
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitDerefIdx(this);
        }
    }

    /**
     * A pointer dereference <code>*pointer</code> expression that is part of an ASM fragment signature.
     */
    class DerefSimple implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr pointer;

        public DerefSimple(AsmFragmentSignatureExpr pointer) {
            this.pointer = pointer;
        }

        public AsmFragmentSignatureExpr getPointer() {
            return pointer;
        }

        @Override
        public String getName() {
            // Render via the unwrapped child so that an explicit Par wrapper does not produce
            // double parentheses (the auto-paren logic below already adds them when needed).
            final AsmFragmentSignatureExpr ptr = unwrapPar(pointer);
            if (hasDeref(ptr)) {
                return "_deref_(" + ptr.getName() + ")";
            }
            return "_deref_" + ptr.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitDerefSimple(this);
        }
    }

    /**
     * Make4long creates a 32bit integer from 4 bytes.
     */
    class Makelong4 implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr byte0;
        private final AsmFragmentSignatureExpr byte1;
        private final AsmFragmentSignatureExpr byte2;
        private final AsmFragmentSignatureExpr byte3;

        public Makelong4(
                AsmFragmentSignatureExpr byte0,
                AsmFragmentSignatureExpr byte1,
                AsmFragmentSignatureExpr byte2,
                AsmFragmentSignatureExpr byte3) {
            this.byte0 = byte0;
            this.byte1 = byte1;
            this.byte2 = byte2;
            this.byte3 = byte3;
        }

        public AsmFragmentSignatureExpr getByte0() {
            return byte0;
        }

        public AsmFragmentSignatureExpr getByte1() {
            return byte1;
        }

        public AsmFragmentSignatureExpr getByte2() {
            return byte2;
        }

        public AsmFragmentSignatureExpr getByte3() {
            return byte3;
        }

        @Override
        public String getName() {
            return "_makelong4_("
                    + byte0.getName() + ")_("
                    + byte1.getName() + ")_("
                    + byte2.getName() + ")_("
                    + byte3.getName() + ")";
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitMakelong4(this);
        }
    }

    /**
     * Memcpy copies a number of bytes in memory.
     */
    class Memcpy implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr source;
        private final AsmFragmentSignatureExpr size;

        public Memcpy(AsmFragmentSignatureExpr source, AsmFragmentSignatureExpr size) {
            this.source = source;
            this.size = size;
        }

        public AsmFragmentSignatureExpr getSource() {
            return source;
        }

        public AsmFragmentSignatureExpr getSize() {
            return size;
        }

        @Override
        public String getName() {
            return source.getName() + "_memcpy_" + size.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitMemcpy(this);
        }
    }

    /**
     * Memset zero-fills a number of bytes in memory.
     */
    class Memset implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr size;

        public Memset(AsmFragmentSignatureExpr size) {
            this.size = size;
        }

        public AsmFragmentSignatureExpr getSize() {
            return size;
        }

        @Override
        public String getName() {
            return "_memset_" + size.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitMemset(this);
        }
    }

    /**
     * A very small constant number (eg. 0, 1, 2, ...).
     * Used for optimizing fragments for very small constant numbers.
     */
    class Number implements AsmFragmentSignatureExpr {

        private final ConstantInteger number;

        public Number(ConstantInteger number) {
            this.number = number;
        }

        public ConstantInteger getNumber() {
            return number;
        }

        @Override
        public String getName() {
            return number.getInteger().toString();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitNumber(this);
        }
    }

    /**
     * An explicit parenthesisation marker around a sub-expression, corresponding to the
     * {@code '(' expr ')' #par} alternative in the fragment-signature grammar.
     *
     * <p>The {@code Par} node preserves the information that the user wrote parentheses in the
     * source signature. This marker enables the fragment-graph layer to identify sub-expressions
     * that should be compiled as isolated A* problems, with their results composed via a scratch
     * slot (see the AST-hierarchy / sub-fragment composition design).
     *
     * <p>For all consumers that do not opt in to sub-fragment dispatch, the node is transparent:
     * <ul>
     *   <li>{@link #getName()} preserves the parentheses in the rendered signature name,</li>
     *   <li>{@link BaseVisitor#visitPar(Par)} delegates to the inner expression,</li>
     *   <li>{@link #unwrapPar(AsmFragmentSignatureExpr)} peels the wrapper for
     *       {@code instanceof}-based consumers.</li>
     * </ul>
     */
    class Par implements AsmFragmentSignatureExpr {

        private final AsmFragmentSignatureExpr inner;

        public Par(AsmFragmentSignatureExpr inner) {
            this.inner = inner;
        }

        public AsmFragmentSignatureExpr getInner() {
            return inner;
        }

        @Override
        public String getName() {
            return "(" + inner.getName() + ")";
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitPar(this);
        }
    }

    /** Stack index access. */
    class StackIdx implements AsmFragmentSignatureExpr {

        private final SymbolType type;
        /** If the type is a struct this holds the struct byte size; otherwise null. */
        private final AsmFragmentSignatureExpr structTypeSize;
        /** The byte offset on the stack where the value is placed. */
        private final AsmFragmentSignatureExpr offset;

        public StackIdx(SymbolType type, AsmFragmentSignatureExpr structTypeSize, AsmFragmentSignatureExpr offset) {
            this.type = type;
            this.structTypeSize = structTypeSize;
            this.offset = offset;
        }

        public SymbolType getType() {
            return type;
        }

        public AsmFragmentSignatureExpr getStructTypeSize() {
            return structTypeSize;
        }

        public AsmFragmentSignatureExpr getOffset() {
            return offset;
        }

        @Override
        public String getName() {
            String typeShortName;
            if (type instanceof SymbolTypeStruct) {
                typeShortName = "struct";
            } else {
                typeShortName = Operators.getCastUnary(type).getAsmOperator().replace("_", "");
            }
            String structTypeSizeName = "";
            if (this.structTypeSize != null) {
                structTypeSizeName = "_" + this.structTypeSize.getName();
            }
            return "_stackidx" + typeShortName + structTypeSizeName + "_" + offset.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitStackIdx(this);
        }
    }

    class StackPull implements AsmFragmentSignatureExpr {

        /** The type of value to pull from the stack. */
        private final SymbolType type;
        /** If the type is a struct this holds the struct byte size; otherwise null. */
        private final AsmFragmentSignatureExpr structTypeSize;

        public StackPull(SymbolType type, AsmFragmentSignatureExpr structTypeSize) {
            this.type = type;
            this.structTypeSize = structTypeSize;
        }

        public SymbolType getType() {
            return type;
        }

        public AsmFragmentSignatureExpr getStructTypeSize() {
            return structTypeSize;
        }

        @Override
        public String getName() {
            String typeShortName;
            if (type instanceof SymbolTypeStruct) {
                typeShortName = "struct";
            } else {
                typeShortName = Operators.getCastUnary(type).getAsmOperator().replace("_", "");
            }
            String structTypeSizeName = "";
            if (this.structTypeSize != null) {
                structTypeSizeName = this.structTypeSize.getName() + "_";
            }
            return "_stackpull" + typeShortName + "_" + structTypeSizeName;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitStackPull(this);
        }
    }

    class StackPullPadding implements AsmFragmentSignatureExpr {

        /** The number of padding bytes to pull. */
        private final ConstantInteger bytes;

        public StackPullPadding(ConstantInteger bytes) {
            this.bytes = bytes;
        }

        public ConstantInteger getBytes() {
            return bytes;
        }

        @Override
        public String getName() {
            return "_stackpullpadding_" + bytes;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitStackPullPadding(this);
        }
    }

    class StackPush implements AsmFragmentSignatureExpr {

        /** The type of value to push onto the stack. */
        private final SymbolType type;
        /** If the type is a struct this holds the struct byte size; otherwise null. */
        private final AsmFragmentSignatureExpr structTypeSize;

        public StackPush(SymbolType type, AsmFragmentSignatureExpr structTypeSize) {
            this.type = type;
            this.structTypeSize = structTypeSize;
        }

        public SymbolType getType() {
            return type;
        }

        public AsmFragmentSignatureExpr getStructTypeSize() {
            return structTypeSize;
        }

        @Override
        public String getName() {
            String typeShortName;
            if (type instanceof SymbolTypeStruct) {
                typeShortName = "struct";
            } else {
                typeShortName = Operators.getCastUnary(type).getAsmOperator().replace("_", "");
            }
            String structTypeSizeName = "";
            if (this.structTypeSize != null) {
                structTypeSizeName = this.structTypeSize.getName() + "_";
            }
            return "_stackpush" + typeShortName + "_" + structTypeSizeName;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitStackPush(this);
        }
    }

    class StackPushPadding implements AsmFragmentSignatureExpr {

        /** The number of padding bytes to push. */
        private final ConstantInteger bytes;

        public StackPushPadding(ConstantInteger bytes) {
            this.bytes = bytes;
        }

        public ConstantInteger getBytes() {
            return bytes;
        }

        @Override
        public String getName() {
            return "_stackpushpadding_" + bytes;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitStackPushPadding(this);
        }
    }

    /**
     * A unary expression that is part of an ASM fragment signature.
     */
    class Unary implements AsmFragmentSignatureExpr {

        private final OperatorUnary operator;
        private final AsmFragmentSignatureExpr operand;

        public Unary(OperatorUnary operator, AsmFragmentSignatureExpr operand) {
            this.operator = operator;
            this.operand = operand;
        }

        public OperatorUnary getOperator() {
            return operator;
        }

        public AsmFragmentSignatureExpr getOperand() {
            return operand;
        }

        @Override
        public String getName() {
            return operator.getAsmOperator() + operand.getName();
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitUnary(this);
        }
    }

    /**
     * An ASM fragment variable that is part of an ASM fragment signature.
     * The ASM fragment variable models the type and binding of a single parameter that is part of an ASM fragment.
     * <p>
     * For instance in the fragment <code>pbuz1=pbuz1+pbuc1[vbuxx]</code> the value <code>pbuz1</code> has the type
     * <code>uint8_t * __zp pbuz1;</code>
     */
    class Variable implements AsmFragmentSignatureExpr {

        /** The name of the fragment value. Eg. <code>pbuz1</code>. */
        private final String name;
        /** The type of the fragment value. Eg. <code>uint8_t * __zp</code>. */
        private final SymbolType type;

        public Variable(String name, SymbolType type) {
            this.name = name;
            this.type = type;
        }

        @Override
        public String getName() {
            return name;
        }

        public SymbolType getType() {
            return type;
        }

        @Override
        public <T> T accept(Visitor<T> visitor) {
            return visitor.visitVariable(this);
        }
    }

    /**
     * Detect if an expression has a deref.
     *
     * @param pointer The expression
     * @return true if the expression has a deref
     */
    static boolean hasDeref(AsmFragmentSignatureExpr pointer) {
        if (pointer == null) {
            return false;
        }
        return pointer.accept(HAS_DEREF_VISITOR);
    }

    Visitor<Boolean> HAS_DEREF_VISITOR = new BaseVisitor<>() {
        @Override
        protected Boolean defaultVisit(AsmFragmentSignatureExpr expr) {
            return false;
        }

        @Override
        public Boolean visitDerefIdx(DerefIdx expr) {
            return true;
        }

        @Override
        public Boolean visitDerefSimple(DerefSimple expr) {
            return true;
        }

        @Override
        public Boolean visitUnary(Unary expr) {
            return hasDeref(expr.getOperand());
        }

        @Override
        public Boolean visitBinary(Binary expr) {
            return hasDeref(expr.getLeft()) || hasDeref(expr.getRight());
        }
    };
}


