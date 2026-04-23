package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable set of {@link ResourceNode} values available on the active CPU.
 */
public final class ResourceSet {

    private final EnumSet<ResourceNode> values;

    private ResourceSet(EnumSet<ResourceNode> values) {
        this.values = EnumSet.copyOf(values);
    }

    public static ResourceSet copyOf(EnumSet<ResourceNode> values) {
        return new ResourceSet(values);
    }

    public static ResourceSet of(ResourceNode... values) {
        EnumSet<ResourceNode> set = EnumSet.noneOf(ResourceNode.class);
        Collections.addAll(set, values);
        return new ResourceSet(set);
    }

    public boolean contains(ResourceNode value) {
        return values.contains(value);
    }

    public Set<ResourceNode> asSet() {
        return Collections.unmodifiableSet(values);
    }

    public int size() {
        return values.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ResourceSet)) return false;
        return values.equals(((ResourceSet) o).values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values);
    }

    @Override
    public String toString() {
        return values.toString();
    }
}

