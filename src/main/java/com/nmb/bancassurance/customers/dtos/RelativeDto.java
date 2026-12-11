package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RelativeDto {
    private long id;
    private String dob;
    private String idType;
    private String gender;
    private String address;
    private String idNumber;
    private String lastName;
    private String fullName;
    private String firstName;
    private String createdAt;
    private String middleName;
    private String phoneNumber;
    private String relationToOwner;
    private String dependentNumber;
    private RelationshipDto relationship;

    public Gender getGender() {
        return Gender.fromString(gender);
    }

    public IdType getIdType() {
        return IdType.fromString(idType);
    }
}
