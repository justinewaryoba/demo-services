package com.nmb.bancassurance.customers.enumeration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JurisdictionTest {

    @Test
    void fromRegion_returnsZanzibar_forTheFiveZanzibarRegions() {
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("Mjini Magharibi"));
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("Kusini Unguja"));
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("Kaskazini Unguja"));
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("Kusini Pemba"));
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("Kaskazini Pemba"));
    }

    @Test
    void fromRegion_isCaseAndWhitespaceInsensitive() {
        assertEquals(Jurisdiction.ZANZIBAR, Jurisdiction.fromRegion("  kusini pemba  "));
        assertEquals(Jurisdiction.TANZANIA_MAINLAND, Jurisdiction.fromRegion("DAR ES SALAAM"));
    }

    @Test
    void fromRegion_returnsMainland_forMainlandRegions() {
        assertEquals(Jurisdiction.TANZANIA_MAINLAND, Jurisdiction.fromRegion("Dar es Salaam"));
        assertEquals(Jurisdiction.TANZANIA_MAINLAND, Jurisdiction.fromRegion("Mwanza"));
        assertEquals(Jurisdiction.TANZANIA_MAINLAND, Jurisdiction.fromRegion("Tanga"));
    }

    @Test
    void fromRegion_returnsNull_whenRegionIsMissing() {
        assertNull(Jurisdiction.fromRegion(null));
        assertNull(Jurisdiction.fromRegion("   "));
    }
}
