package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu45GS02;
import dk.camelot64.cpufamily6502.cpus.Cpu65C02;
import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestByteAssignResourceSetFactory {

    @Test
    public void mos6502_hasNoZorB() {
        ResourceSet set = ResourceSetFactory.from(Cpu6502Official.INSTANCE);
        assertFalse(set.contains(ResourceNode.Z));
        assertFalse(set.contains(ResourceNode.B));
    }

    @Test
    public void c65c02_hasNoZorB() {
        ResourceSet set = ResourceSetFactory.from(Cpu65C02.INSTANCE);
        assertFalse(set.contains(ResourceNode.Z));
        assertFalse(set.contains(ResourceNode.B));
    }

    @Test
    public void c65ce02_hasZandB() {
        ResourceSet set = ResourceSetFactory.from(Cpu65CE02.INSTANCE);
        assertTrue(set.contains(ResourceNode.Z));
        assertTrue(set.contains(ResourceNode.B));
    }

    @Test
    public void gs02_hasZ() {
        ResourceSet set = ResourceSetFactory.from(Cpu45GS02.INSTANCE);
        assertTrue(set.contains(ResourceNode.Z));
    }
}

