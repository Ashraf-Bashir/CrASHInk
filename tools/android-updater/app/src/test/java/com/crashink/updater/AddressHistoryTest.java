package com.crashink.updater;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public final class AddressHistoryTest {
    @Test public void validatesAndNormalizesManualAddresses() {
        assertEquals("192.168.1.51", AddressHistory.normalize(" 192.168.001.051 "));
        for (String invalid : new String[]{"", "192.168.1", "256.1.1.1", "1..2.3", "-1.2.3.4", "1.2.3.4.5", "http://1.2.3.4"})
            assertNull(invalid, AddressHistory.normalize(invalid));
    }
    @Test public void loadsExistingHistoryWithoutDuplicatesOrInvalidValues() {
        assertEquals(List.of("192.168.1.51", "10.0.0.2"),
                AddressHistory.load("192.168.1.51,invalid,10.0.0.2,192.168.001.051"));
    }
    @Test public void suggestionsIncludeAllOnEmptyAndFilterWhileTyping() {
        List<String> saved = List.of("192.168.1.51", "192.168.1.70", "10.0.0.51");
        assertEquals(saved, AddressHistory.matching(saved, ""));
        assertEquals(saved.subList(0, 2), AddressHistory.matching(saved, "192.168"));
        assertEquals(List.of("192.168.1.51", "10.0.0.51"), AddressHistory.matching(saved, "51"));
        assertTrue(AddressHistory.matching(saved, "172").isEmpty());
    }
    @Test public void successfulAddressesMoveToFrontAndKeepEight() {
        ArrayList<String> saved = new ArrayList<>();
        for (int i = 1; i <= 10; i++) AddressHistory.remember(saved, "10.0.0." + i);
        assertEquals(8, saved.size());
        assertEquals("10.0.0.10", saved.get(0));
        AddressHistory.remember(saved, "010.000.000.005");
        assertEquals("10.0.0.5", saved.get(0));
        assertEquals(8, saved.size());
        AddressHistory.remember(saved, "invalid");
        assertEquals(8, saved.size());
    }
}
