package kickc.fragment.synthesis;

import kickc.fragment.AsmFragmentTemplate;
import kickc.fragment.microop.ScratchLayout;
import kickc.model.TargetCpu;

import java.util.Arrays;
import java.util.regex.Pattern;

/** Handwritten ABI frames and overrides may declare their scratch widths on
 * the first line. For example, {@code // @scratch 2 1} gives the pointer
 * {@code {s1}} two consecutive bytes and the temporary {@code {s2}} one. */
public final class FragmentAssembly {
    private static final String HEADER = "// @scratch";
    private static final Pattern SLOT = Pattern.compile("(\\(\\h*)?\\{s(\\d+)}(?:\\h*\\+\\h*(\\d+))?");

    private FragmentAssembly() {}

    /** Include the declaration when printing a template for use as an override. */
    public static String source(AsmFragmentTemplate template) {
        var layout = template.getScratchLayout();
        if (layout.isEmpty()) return template.getBody();
        var text = new StringBuilder(HEADER);
        for (var slot : layout.slots()) text.append(' ').append(slot.byteSize());
        return text.append('\n').append(template.getBody()).toString();
    }

    public static AsmFragmentTemplate template(String signature, String body, TargetCpu cpu) {
        int[] widths = {};
        if (body.stripLeading().startsWith(HEADER)) {
            body = body.stripLeading();
            int newline = body.indexOf('\n');
            if (newline < 0 || !Character.isWhitespace(body.charAt(HEADER.length())))
                throw new IllegalArgumentException("Invalid scratch header in " + signature);
            widths = Arrays.stream(body.substring(HEADER.length(), newline).strip().split("\\s+"))
                    .mapToInt(Integer::parseInt).toArray();
            if (Arrays.stream(widths).anyMatch(width -> width < 1) || Arrays.stream(widths).asLongStream().sum() > 256)
                throw new IllegalArgumentException("Invalid scratch size in " + signature);
            body = body.substring(newline + 1);
        }
        if (widths.length == 0 && !body.contains("{s"))
            return AsmFragmentSolutionLowerer.template(signature, body, cpu);

        boolean[] used = new boolean[widths.length];
        for (String line : body.lines().toList()) {
            int comment = line.indexOf("//");
            var slots = SLOT.matcher(comment < 0 ? line : line.substring(0, comment));
            while (slots.find()) {
                int index = Integer.parseInt(slots.group(2)) - 1;
                int offset = slots.group(3) == null ? 0 : Integer.parseInt(slots.group(3));
                int bytes = slots.group(1) == null ? 1 : 2;
                if (index < 0 || index >= widths.length || offset > widths[index] - bytes)
                    throw new IllegalArgumentException("Invalid scratch operand " + slots.group() + " in " + signature);
                used[index] = true;
            }
        }
        for (int i = 0; i < used.length; i++) {
            if (!used[i]) throw new IllegalArgumentException("Unused scratch slot s" + (i + 1) + " in " + signature);
        }
        return AsmFragmentSolutionLowerer.template(signature, body, cpu, ScratchLayout.symbolic(widths));
    }
}
