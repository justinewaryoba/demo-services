package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.customers.models.Region;
import com.nmb.bancassurance.customers.models.Ward;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DssLocationResponse {
    private String dataCode;
    private String dataDesc;

    public static DssLocationResponse fromRegion(Region region) {
        return new DssLocationResponse(String.valueOf(region.getId()), region.getName());
    }

    public static DssLocationResponse fromDistrict(District district) {
        return new DssLocationResponse(String.valueOf(district.getId()), district.getName());
    }

    public static DssLocationResponse fromWard(Ward ward) {
        return new DssLocationResponse(String.valueOf(ward.getId()), ward.getName());
    }
}
