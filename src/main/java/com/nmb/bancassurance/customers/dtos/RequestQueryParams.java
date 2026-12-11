package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.RelationToOwner;
import com.nmb.bancassurance.customers.enumeration.RelationType;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.beans.BeanUtils;

import java.util.Optional;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RequestQueryParams extends PaginatedData.Request {
    private String type;
    private String addedPeriod;
    private String relation;
    private String relationshipType;
    private boolean nhif;
    private String product;

    public static RequestQueryParams fromRequest(HttpServletRequest httpServletRequest){
        RequestQueryParams requestQueryParams = new RequestQueryParams();
        PaginatedData.Request request = PaginatedData.Request.fromServlet(httpServletRequest);

        requestQueryParams.setQ(request.getQ());
        requestQueryParams.setPage(request.getPage());
        requestQueryParams.setSize(request.getSize());
        requestQueryParams.setStatus(request.getStatus());
        requestQueryParams.setEndDate(request.getEndDate());
        requestQueryParams.setStartDate(request.getStartDate());

        requestQueryParams.setType(httpServletRequest.getParameter("type"));
        requestQueryParams.setAddedPeriod(httpServletRequest.getParameter("addedPeriod"));
        requestQueryParams.setProduct(httpServletRequest.getParameter("product"));
        requestQueryParams.setRelation(getRelationToOwner(httpServletRequest.getParameter("relation")));
        requestQueryParams.setNhif(httpServletRequest.getParameter("nhif") != null && httpServletRequest.getParameter("nhif").equalsIgnoreCase("true"));
        requestQueryParams.setRelationshipType(getRelationshipType(httpServletRequest.getParameter("relationshipType")));

        BeanUtils.copyProperties(request, requestQueryParams);

        return requestQueryParams;
    }

    private static String getRelationToOwner(String relation) {
        RelationToOwner parsedRelation = RelationToOwner.fromString(relation);

        return parsedRelation == null ? "" : parsedRelation.name();
    }

    private static String getRelationshipType(String relationshipType) {
        RelationType parsedType = RelationType.fromString(relationshipType);
        return parsedType == null ? "" : relationshipType;
    }
}