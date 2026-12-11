package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.dtos.NationalityDto;
import com.nmb.bancassurance.customers.models.Nationality;
import com.nmb.bancassurance.customers.repository.NationalityRepository;
import com.nmb.bancassurance.customers.services.NationalityService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class NationalityServiceImpl extends BaseServiceImplementor implements NationalityService {
    private final NationalityRepository nationalityRepository;

    public NationalityServiceImpl(BaseServiceComponent baseServiceComponent, NationalityRepository nationalityRepository) {
        super(baseServiceComponent);
        this.nationalityRepository = nationalityRepository;
    }

    @Override
    public APIResponder.Paginated<NationalityDto> fetchAll(HttpServletRequest servletRequest) {
        return paginatedAPIResponse(()->{
            PaginatedData.Request request = PaginatedData.Request.fromServlet(servletRequest);
            boolean isCountries = Boolean.parseBoolean(servletRequest.getParameter("isCountries"));

            String query = request.getQ() != null ? request.getQ() : "";
            Page<Nationality> nationalities = nationalityRepository.findAll(query, request.toPageable());
            if(isCountries) Objects.requireNonNull(nationalities).forEach(nationality -> nationality.setName(nationality.getCountry()));

            return APIResponder.ok("Nationalities fetched successfully", request.toPaginatedData(nationalities));
        });
    }
}
